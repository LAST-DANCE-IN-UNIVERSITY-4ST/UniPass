package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.dto.response.refund.ConcessionRefundReceiptResponse;
import vn.unipass.entity.ConcessionRefundLine;
import vn.unipass.entity.ConcessionRefundReceipt;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.LegalDocument;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.entity.Payment;
import vn.unipass.entity.TicketOrderLine;
import vn.unipass.entity.TicketPrice;
import vn.unipass.entity.TicketProduct;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.RiderClass;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.ConcessionRefundReceiptMapper;
import vn.unipass.mapper.ConcessionRefundReceiptMapper.TicketInfo;
import vn.unipass.repository.ConcessionRefundLineRepository;
import vn.unipass.repository.ConcessionRefundReceiptRepository;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.repository.LegalDocumentRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.PassengerTicketRepository;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.TicketNumberJdbcRepository;
import vn.unipass.repository.TicketOrderLineRepository;
import vn.unipass.repository.TicketPriceRepository;
import vn.unipass.repository.TicketProductRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.ConcessionRefundService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.LedgerService;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.ConcessionRefundCalculator;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.calculator.TicketNumbers;

/**
 * Refunds the price difference of month passes bought before a concession was approved. Runs inside the approval's
 * transaction. Source: .vibe/UNI-90/SPECS.md sections 4b and 4c; docs/database/06-ticket-sales.md change log of 17/11/2026.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConcessionRefundServiceImpl implements ConcessionRefundService {

    private static final String SERVICE = "ConcessionRefundService";
    private static final String TIME_PASS = "TIME_PASS";
    private static final String MONTH = "MONTH";
    private static final String CLASS_FREE = "FREE";
    private static final List<PassengerTicketStatus> REFUNDABLE = List.of(PassengerTicketStatus.ISSUED, PassengerTicketStatus.ACTIVE);

    PassengerTicketRepository passengerTicketRepository;
    TicketProductRepository ticketProductRepository;
    TicketPriceRepository ticketPriceRepository;
    TicketOrderLineRepository ticketOrderLineRepository;
    TransitAccountRepository transitAccountRepository;
    PaymentRepository paymentRepository;
    LedgerService ledgerService;
    ConcessionRefundReceiptRepository receiptRepository;
    ConcessionRefundLineRepository lineRepository;
    EntitlementTypeRepository entitlementTypeRepository;
    LegalDocumentRepository legalDocumentRepository;
    PassengerRepository passengerRepository;
    PassengerEntitlementRepository passengerEntitlementRepository;
    TicketNumberJdbcRepository numberCounters;
    NotificationPublisher notificationPublisher;
    CurrentUserService currentUserService;
    ConcessionRefundReceiptMapper mapper;
    SystemLogService systemLogService;
    Clock clock;

    /** A refund of one eligible pass before it is written: the pass, its prices and the amounts of the formula. */
    private record Plan(PassengerTicket ticket, TicketProduct product, long standardVnd, long concessionVnd, long differenceVnd,
            int validityDays, int refundDays, LocalDate effectiveFrom, long refundVnd) {}

    // Refunds every eligible month pass of the approved entitlement. Source: UNI-90 SPECS 4b R1 to R5, 4c.
    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public Optional<UUID> refundOnApproval(PassengerEntitlement entitlement, EntitlementType type, UUID reviewerUserAccountId) {
        log.info("[ConcessionRefundService.refundOnApproval] entitlement={}, class={}", entitlement.getPassengerEntitlementId(),
                type.getEntitlementClass());
        UUID entitlementId = entitlement.getPassengerEntitlementId();
        if (receiptRepository.existsByPassengerEntitlementId(entitlementId)) {
            log.warn("[ConcessionRefundService.refundOnApproval] entitlement {} was already refunded", entitlementId);
            return Optional.empty();
        }
        Optional<TransitAccount> found = transitAccountRepository.findByPassengerId(entitlement.getPassengerId());
        if (found.isEmpty()) {
            return Optional.empty();
        }
        TransitAccount account = found.get();
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            log.warn("[ConcessionRefundService.refundOnApproval] account {} is {}, nothing refunded", account.getTransitAccountId(), account.getStatus());
            systemLogService.log(SERVICE, "refundOnApproval", "WARN", "Refund skipped, account " + account.getTransitAccountId() + " is " + account.getStatus());
            return Optional.empty();
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        LocalDate approvalDate = LedgerBusinessDate.of(clock.instant());
        List<Plan> plans = new ArrayList<>();
        for (PassengerTicket ticket : refundCandidates(account.getTransitAccountId(), type, entitlement.getCreatedAt(), now)) {
            planRefund(ticket, type, approvalDate).ifPresent(plans::add);
        }
        if (plans.isEmpty()) {
            log.info("[ConcessionRefundService.refundOnApproval] no eligible pass for entitlement {}", entitlementId);
            return Optional.empty();
        }

        UUID receiptId = UUID.randomUUID();
        ConcessionRefundReceipt receipt = ConcessionRefundReceipt.builder()
                .concessionRefundReceiptId(receiptId)
                .receiptNo(TicketNumbers.refundReceiptNo(YearMonth.from(approvalDate), numberCounters.nextRefundReceiptSequence()))
                .passengerId(entitlement.getPassengerId())
                .transitAccountId(account.getTransitAccountId())
                .passengerEntitlementId(entitlementId)
                .totalRefundVnd(plans.stream().mapToLong(Plan::refundVnd).sum())
                .balanceAfterVnd(0L)
                .approvedAt(now)
                .createdBy(reviewerUserAccountId)
                .updatedBy(reviewerUserAccountId)
                .build();
        receiptRepository.saveAndFlush(receipt);

        long balanceAfter = 0L;
        short lineNo = 1;
        for (Plan plan : plans) {
            LedgerEntryRecord entry = payRefund(account, plan, now, reviewerUserAccountId, receiptId, entitlementId, lineNo++);
            balanceAfter = entry.balanceAfterVnd();
        }
        receipt.setBalanceAfterVnd(balanceAfter);
        receipt.setUpdatedBy(reviewerUserAccountId);
        receiptRepository.saveAndFlush(receipt);

        publishNotice(receipt, type, plans.size(), approvalDate);
        log.info("[ConcessionRefundService.refundOnApproval] receipt {} refunded {} VND for {} pass(es)", receipt.getReceiptNo(),
                receipt.getTotalRefundVnd(), plans.size());
        systemLogService.log(SERVICE, "refundOnApproval", "INFO", "Receipt " + receipt.getReceiptNo() + " refunded "
                + receipt.getTotalRefundVnd() + " VND to account " + account.getTransitAccountId() + " for entitlement " + entitlementId);
        return Optional.of(receiptId);
    }

    // A priority approval refunds only a standard month pass bought after the application was filed (UNI-90 R3).
    // A free approval also refunds a priority month pass bought earlier, such as a student pass bought before the free application.
    private List<PassengerTicket> refundCandidates(UUID accountId, EntitlementType type, OffsetDateTime applicationFiledAt, OffsetDateTime approvedAt) {
        boolean free = CLASS_FREE.equals(type.getEntitlementClass());
        OffsetDateTime from = free ? OffsetDateTime.parse("1970-01-01T00:00:00Z") : applicationFiledAt;
        List<PassengerTicket> found = new ArrayList<>(passengerTicketRepository.findRefundCandidates(
                accountId, REFUNDABLE, RiderClass.STANDARD, from, approvedAt));
        if (free) {
            found.addAll(passengerTicketRepository.findRefundCandidates(
                    accountId, REFUNDABLE, RiderClass.PRIORITY, from, approvedAt));
            found.sort(Comparator.comparing(PassengerTicket::getPurchasedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        }
        return found;
    }

    // Decides whether one pass is refunded and by how much; empty when it is not a month pass, is past its last day or has no gap to refund.
    private Optional<Plan> planRefund(PassengerTicket ticket, EntitlementType type, LocalDate approvalDate) {
        TicketProduct product = ticketProductRepository.findById(ticket.getTicketProductId()).orElse(null);
        if (product == null || !TIME_PASS.equals(product.getProductGroup()) || !MONTH.equals(product.getDurationUnit())
                || product.getValidityDays() == null || product.getValidityDays() <= 0) {
            return Optional.empty();
        }
        int validityDays = product.getValidityDays();
        boolean issued = ticket.getStatus() == PassengerTicketStatus.ISSUED;
        int refundDays = validityDays;
        if (!issued) {
            if (ticket.getActivatedAt() == null) {
                return Optional.empty();
            }
            LocalDate activationDate = ticket.getActivatedAt().atZoneSameInstant(LedgerBusinessDate.VIETNAM).toLocalDate();
            refundDays = ConcessionRefundCalculator.daysFromApproval(activationDate, validityDays, approvalDate);
            if (refundDays == 0) {
                return Optional.empty();
            }
        }
        Optional<Long> concession = concessionPriceVnd(ticket, product, type);
        if (concession.isEmpty()) {
            log.warn("[ConcessionRefundService.planRefund] ticket {} has no {} price, skipped", ticket.getPassengerTicketId(), type.getEntitlementClass());
            return Optional.empty();
        }
        long baseline = priceNowBorne(ticket);
        long difference = ConcessionRefundCalculator.differenceVnd(baseline, concession.get());
        long refund = ConcessionRefundCalculator.refundVnd(difference, refundDays, validityDays, issued);
        if (refund <= 0) {
            return Optional.empty();
        }
        return Optional.of(new Plan(ticket, product, baseline, concession.get(), difference, validityDays, refundDays,
                issued ? null : approvalDate, refund));
    }

    // The price the rider bears now: what was paid, or the concession price of the latest refund when the pass was refunded before, so a
    // second approval refunds only the new difference and a lower or equal group refunds nothing. Source: UNI-90 review Q4.
    private long priceNowBorne(PassengerTicket ticket) {
        if (ticket.getRefundedVnd() == null || ticket.getRefundedVnd() <= 0) {
            return ticket.getPricePaidVnd();
        }
        return lineRepository.findFirstByPassengerTicketIdOrderByConcessionRefundLineIdDesc(ticket.getPassengerTicketId())
                .map(ConcessionRefundLine::getConcessionPriceVnd).orElse(ticket.getPricePaidVnd());
    }

    // The concession price: 0 for a free entitlement, else the PRIORITY price of the product on the purchase day. Source: UNI-90 SPECS 4c rule 1.
    private Optional<Long> concessionPriceVnd(PassengerTicket ticket, TicketProduct product, EntitlementType type) {
        if (CLASS_FREE.equals(type.getEntitlementClass())) {
            return Optional.of(0L);
        }
        if (!Boolean.TRUE.equals(product.getAllowsPriorityPrice())) {
            return Optional.empty();
        }
        LocalDate purchaseDate = ticket.getPurchasedAt().atZoneSameInstant(LedgerBusinessDate.VIETNAM).toLocalDate();
        return ticketPriceRepository.findActive(product.getTicketProductId(), RiderClass.PRIORITY.name(), purchaseDate)
                .map(TicketPrice::getPriceVnd);
    }

    // Credits the wallet like cancelTicket, writes the bill line and marks the pass refunded. Source: UNI-75 cancelTicket; UNI-90 SPECS 4c.
    private LedgerEntryRecord payRefund(TransitAccount account, Plan plan, OffsetDateTime now, UUID actor, UUID receiptId,
            UUID entitlementId, short lineNo) {
        PassengerTicket ticket = plan.ticket();
        UUID ticketOrderId = ticketOrderLineRepository.findById(ticket.getTicketOrderLineId())
                .map(TicketOrderLine::getTicketOrderId)
                .orElseThrow(() -> new IllegalStateException("Paid ticket " + ticket.getPassengerTicketId() + " has no order line"));
        Payment payment = Payment.builder()
                .paymentId(UUID.randomUUID())
                .ticketOrderId(ticketOrderId)
                .transitAccountId(account.getTransitAccountId())
                .purpose(PaymentPurpose.REFUND)
                .method(PaymentMethod.WALLET)
                .direction(PaymentDirection.OUT)
                .status(PaymentStatus.SUCCEEDED)
                .amountVnd(plan.refundVnd())
                .paidAt(now)
                .createdBy(actor)
                .updatedBy(actor)
                .build();
        LedgerEntryRecord entry = ledgerService.post(account.getTransitAccountId(), LedgerEntryType.REFUND,
                LedgerDirection.CR, plan.refundVnd(), LedgerSource.ofTicketOrder(ticketOrderId));
        payment.setLedgerEntryId(entry.ledgerEntryId());
        payment.setLedgerBusinessDate(entry.businessDate());
        paymentRepository.saveAndFlush(payment);

        ticket.setRefundedVnd(ticket.getRefundedVnd() + plan.refundVnd());
        ticket.setRefundEffectiveFrom(plan.effectiveFrom());
        ticket.setUpdatedBy(actor);
        passengerTicketRepository.saveAndFlush(ticket);

        lineRepository.saveAndFlush(ConcessionRefundLine.builder()
                .concessionRefundReceiptId(receiptId)
                .passengerEntitlementId(entitlementId)
                .passengerTicketId(ticket.getPassengerTicketId())
                .paymentId(payment.getPaymentId())
                .lineNo(lineNo)
                .standardPriceVnd(plan.standardVnd())
                .concessionPriceVnd(plan.concessionVnd())
                .differenceVnd(plan.differenceVnd())
                .validityDays((short) plan.validityDays())
                .refundDays((short) plan.refundDays())
                .effectiveFrom(plan.effectiveFrom() == null ? LedgerBusinessDate.of(now.toInstant()) : plan.effectiveFrom())
                .refundVnd(plan.refundVnd())
                .createdBy(actor)
                .updatedBy(actor)
                .build());
        return entry;
    }

    // Tells the passenger: an in-app notice that opens the bill, and an email. Source: UNI-90 SPECS 4b R8, R9.
    private void publishNotice(ConcessionRefundReceipt receipt, EntitlementType type, int ticketCount, LocalDate approvalDate) {
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.TICKET_CONCESSION_REFUND,
                receipt.getPassengerId(),
                Map.of("entitlementName", type.getEntitlementName(), "approvedAt", NotificationFormats.dateTime(receipt.getApprovedAt()),
                        "ticketCount", String.valueOf(ticketCount), "receiptNo", receipt.getReceiptNo()),
                Map.of("amount", receipt.getTotalRefundVnd(), "balance", receipt.getBalanceAfterVnd()),
                Map.of("refundReceiptId", receipt.getConcessionRefundReceiptId().toString())));
    }

    // The bill of the logged-in passenger. Source: UNI-90 SPECS 4b R9.
    @Override
    @Transactional(readOnly = true)
    public ConcessionRefundReceiptResponse getMyReceipt(UUID receiptId) {
        UUID userId = currentUserService.currentUserId();
        log.info("[ConcessionRefundService.getMyReceipt] user={}, receipt={}", userId, receiptId);
        Passenger passenger = passengerRepository.findByUserAccountId(userId).orElseThrow(() -> {
            log.warn("[ConcessionRefundService.getMyReceipt] user {} is not a passenger", userId);
            return new AppException(ErrorCode.REFUND_RECEIPT_NOT_FOUND);
        });
        ConcessionRefundReceipt receipt = receiptRepository
                .findByConcessionRefundReceiptIdAndPassengerId(receiptId, passenger.getPassengerId()).orElseThrow(() -> {
                    log.warn("[ConcessionRefundService.getMyReceipt] receipt {} not found for passenger {}", receiptId, passenger.getPassengerId());
                    return new AppException(ErrorCode.REFUND_RECEIPT_NOT_FOUND);
                });
        systemLogService.log(SERVICE, "getMyReceipt", "INFO", "Receipt " + receipt.getReceiptNo() + " read by passenger " + passenger.getPassengerId());
        return toResponse(receipt, passenger.getFullName());
    }

    // The bill for the mail renderer. Source: UNI-90 SPECS 4b R8.
    @Override
    @Transactional(readOnly = true, noRollbackFor = AppException.class)
    public ConcessionRefundReceiptResponse getReceiptForMail(UUID receiptId) {
        log.info("[ConcessionRefundService.getReceiptForMail] receipt={}", receiptId);
        ConcessionRefundReceipt receipt = receiptRepository.findById(receiptId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_RECEIPT_NOT_FOUND));
        String holder = passengerRepository.findById(receipt.getPassengerId()).map(Passenger::getFullName).orElse("");
        return toResponse(receipt, holder);
    }

    // Looks up the names the bill prints and maps it. Source: UNI-90 SPECS 4b R7.
    private ConcessionRefundReceiptResponse toResponse(ConcessionRefundReceipt receipt, String holderName) {
        List<ConcessionRefundLine> lines = lineRepository.findByConcessionRefundReceiptIdOrderByLineNo(receipt.getConcessionRefundReceiptId());
        PassengerEntitlement entitlement = passengerEntitlementRepository.findById(receipt.getPassengerEntitlementId())
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_RECEIPT_NOT_FOUND));
        EntitlementType type = entitlementTypeRepository.findById(entitlement.getEntitlementTypeId()).orElse(null);
        String legalBasis = type == null ? "" : legalDocumentRepository.findById(type.getLegalDocumentId()).map(this::legalBasisOf).orElse("");
        Map<UUID, PassengerTicket> tickets = passengerTicketRepository
                .findAllById(lines.stream().map(ConcessionRefundLine::getPassengerTicketId).toList()).stream()
                .collect(Collectors.toMap(PassengerTicket::getPassengerTicketId, Function.identity()));
        Map<Integer, String> codes = ticketProductRepository
                .findAllById(tickets.values().stream().map(PassengerTicket::getTicketProductId).distinct().toList()).stream()
                .collect(Collectors.toMap(TicketProduct::getTicketProductId, TicketProduct::getProductCode));
        Map<UUID, TicketInfo> info = new HashMap<>();
        tickets.forEach((id, ticket) -> info.put(id, new TicketInfo(ticket.getTicketNo(), codes.getOrDefault(ticket.getTicketProductId(), ""))));
        return mapper.toResponse(receipt, type == null ? "" : type.getEntitlementName(), holderName == null ? "" : holderName, legalBasis, lines, info);
    }

    // "Số hiệu, tiêu đề" of the legal document, or the title alone when it has no number.
    private String legalBasisOf(LegalDocument document) {
        return document.getDocumentNo() == null || document.getDocumentNo().isBlank()
                ? document.getTitle() : document.getDocumentNo() + " - " + document.getTitle();
    }
}
