package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import vn.unipass.service.EntitlementService;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.idempotency.IdempotencyRequest;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.ticket.PassengerTicketResponse;
import vn.unipass.dto.response.ticket.PayTicketOrderResponse;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.dto.response.ticket.TicketPriceQuote;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.entity.Payment;
import vn.unipass.entity.TicketOrder;
import vn.unipass.entity.TicketOrderLine;
import vn.unipass.entity.TicketPrice;
import vn.unipass.entity.TicketProduct;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.AllocationStatus;
import vn.unipass.enums.IdempotencyScope;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.OrderChannel;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.TicketOrderStatus;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.TicketOrderMapper;
import vn.unipass.repository.EntitlementEvidenceRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.PassengerTicketRepository;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.TicketNumberJdbcRepository;
import vn.unipass.repository.TicketOrderLineRepository;
import vn.unipass.repository.TicketOrderRepository;
import vn.unipass.repository.TicketPriceRepository;
import vn.unipass.repository.TicketProductRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.AccountOwnership;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.IdempotencyService;
import vn.unipass.service.LedgerService;
import vn.unipass.service.PassengerAccountService;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.calculator.NotificationRenderer;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TicketOrderService;
import vn.unipass.service.WalletPinService;
import vn.unipass.service.TicketPriceService;
import vn.unipass.service.calculator.IdempotencyKeys;
import vn.unipass.service.calculator.TicketNumbers;
import vn.unipass.service.calculator.TicketOrderCalculator;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class TicketOrderServiceImpl implements TicketOrderService {

    // Order and ticket numbers carry the Vietnam month, like prices and fare rules (UNI-30 D10).
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String TIME_PASS = "TIME_PASS";

    TransitAccountRepository transitAccountRepository;
    PassengerRepository passengerRepository;
    PassengerIdentityRepository passengerIdentityRepository;
    PassengerEntitlementRepository passengerEntitlementRepository;
    EntitlementEvidenceRepository entitlementEvidenceRepository;
    TicketProductRepository ticketProductRepository;
    TicketPriceRepository ticketPriceRepository;
    TicketOrderRepository ticketOrderRepository;
    TicketOrderLineRepository ticketOrderLineRepository;
    PassengerTicketRepository passengerTicketRepository;
    PaymentRepository paymentRepository;
    TicketNumberJdbcRepository numberCounters;
    TicketPriceService ticketPriceService;
    IdempotencyService idempotencyService;
    WalletPinService walletPinService;
    LedgerService ledgerService;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    PassengerAccountService passengerAccountService;
    SystemLogService systemLogService;
    TicketOrderMapper ticketOrderMapper;
    Clock clock;
    NotificationPublisher notificationPublisher;
    ObjectProvider<EntitlementService> entitlementServices;

    /** A requested line after its price has been fixed. */
    private record PricedLine(TicketProduct product, TicketPriceQuote quote, int quantity, long lineAmountVnd) {}

    // Places an order at today's price for the rider's own active account. Source: srs-06 UP-SALE-01, 02, 03, 05; 06 §4.2, §4.3, §6.
    @Override
    public IdempotentResult<TicketOrderResponse> createOrder(CreateTicketOrderRequest request, String idempotencyKey) {
        UUID userId = currentUserService.currentUserId();
        log.info("[TicketOrderService.createOrder] user={}, account={}, lines={}", userId, request.getTransitAccountId(), request.getLines().size());
        TransitAccount account = requireOwnedActiveAccount(userId, request.getTransitAccountId());
        refuseWhenFreeEntitled(userId, account);
        refuseMonthlyPassWhenReviewPending(userId, account, request);
        requireVerifiedIdentityAndFace(userId);

        List<TicketOrderCalculator.Line> lines = request.getLines().stream()
                .map(line -> new TicketOrderCalculator.Line(line.getProductCode(), line.getQuantity()))
                .toList();
        IdempotencyRequest idempotency = new IdempotencyRequest(IdempotencyScope.TICKET_ORDER, userId, idempotencyKey,
                TicketOrderCalculator.createFingerprint(account.getTransitAccountId(), lines), HttpStatus.CREATED.value());
        return idempotencyService.execute(idempotency, TicketOrderResponse.class, () -> placeOrder(userId, account, request, idempotencyKey));
    }

    // A day, week or month pass needs a verified citizen ID and a face on file; a face only counts from an approved identity or an approved
    // priority application, never a pending one. A single ride does not use this order. Source: UNI-97 SPECS §4.15 Q99 to Q101 (TRAMOC rule).
    private void requireVerifiedIdentityAndFace(UUID userId) {
        Passenger passenger = passengerRepository.findByUserAccountId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        PassengerIdentity identity = passengerIdentityRepository
                .findFirstByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId())
                .orElse(null);
        boolean verified = passenger.getVerificationLevel() == PassengerVerificationLevel.EKYC_ID
                || passenger.getVerificationLevel() == PassengerVerificationLevel.COUNTER_VERIFIED
                || (identity != null && identity.getReviewStatus() == IdentityReviewStatus.APPROVED);
        boolean face = hasFaceOnFile(passenger.getPassengerId(), identity);
        if (!verified || !face) {
            log.warn("[TicketOrderService.createOrder] user {} has no verified identity and face for a period pass", userId);
            throw new AppException(ErrorCode.PERIOD_PASS_IDENTITY_REQUIRED);
        }
    }

    // A face is on file when the approved citizen ID has its photo, or an approved and still valid priority application has a face photo. Source: UNI-97 SPECS §4.15 Q101, Q108.
    private boolean hasFaceOnFile(UUID passengerId, PassengerIdentity identity) {
        LocalDate today = LocalDate.now(clock.withZone(VIETNAM));
        if (identity != null && identity.getReviewStatus() == IdentityReviewStatus.APPROVED
                && identity.getPhotoStorageKey() != null && !identity.getPhotoStorageKey().isBlank()) {
            return true;
        }
        return passengerEntitlementRepository.findByPassengerIdOrderByCreatedAtDesc(passengerId).stream()
                .filter(row -> "APPROVED".equals(row.getApprovalStatus()))
                .filter(row -> row.getValidTo() == null || !row.getValidTo().isBefore(today))
                .anyMatch(row -> entitlementEvidenceRepository
                        .findByPassengerEntitlementIdOrderByEvidenceIdAsc(row.getPassengerEntitlementId())
                        .stream()
                        .anyMatch(file -> "FACE_PHOTO".equals(file.getDocumentType())));
    }

    // A rider with a FREE entitlement in force needs no ticket, so no order is placed (UNI-97, UNI-90 Q16/Q17 follow-up).
    private void refuseWhenFreeEntitled(UUID userId, TransitAccount account) {
        LocalDate today = LocalDate.now(clock.withZone(VIETNAM));
        EntitlementService entitlement = entitlementServices.getIfAvailable(DenyAllEntitlementService::new);
        if (entitlement.hasValidFreeEntitlement(account.getPassengerId(), today)) {
            log.warn("[TicketOrderService.createOrder] user {} holds an active FREE entitlement, order refused", userId);
            systemLogService.log("TicketOrderService", "createOrder", "WARN", "Order refused, user " + userId + " holds an active FREE entitlement");
            throw new AppException(ErrorCode.ACTIVE_FREE_ENTITLEMENT_EXISTS);
        }
    }

    // A rider with a concession application waiting for staff cannot buy a month pass of any price class; an order holding one is refused
    // whole, day and week passes stay open. Source: .vibe/UNI-90/SPECS.md section 4e, E2, E6, E7.
    private void refuseMonthlyPassWhenReviewPending(UUID userId, TransitAccount account, CreateTicketOrderRequest request) {
        boolean hasMonthlyLine = request.getLines().stream()
                .map(line -> ticketProductRepository.findByProductCode(line.getProductCode()))
                .anyMatch(product -> product.isPresent() && "MONTH".equals(product.get().getDurationUnit()));
        refuseWhenReviewPending(userId, account.getPassengerId(), hasMonthlyLine, "createOrder");
    }

    // The same refusal at payment: an order placed before the rider filed an application is not paid while it is pending (UNI-90 SPECS 4e E9).
    private void refuseMonthlyOrderWhenReviewPending(UUID userId, TicketOrder order) {
        List<Integer> productIds = ticketOrderLineRepository.findByTicketOrderIdOrderByLineNo(order.getTicketOrderId()).stream()
                .map(TicketOrderLine::getTicketProductId).distinct().toList();
        boolean hasMonthlyLine = ticketProductRepository.findAllById(productIds).stream()
                .anyMatch(product -> "MONTH".equals(product.getDurationUnit()));
        UUID passengerId = transitAccountRepository.findById(order.getBuyerTransitAccountId()).map(TransitAccount::getPassengerId).orElse(null);
        refuseWhenReviewPending(userId, passengerId, hasMonthlyLine, "payOrder");
    }

    // Throws 409 ENTITLEMENT_REVIEW_PENDING when the order holds a month pass and the passenger has an application waiting for staff.
    private void refuseWhenReviewPending(UUID userId, UUID passengerId, boolean hasMonthlyLine, String method) {
        if (!hasMonthlyLine || passengerId == null) {
            return;
        }
        EntitlementService entitlement = entitlementServices.getIfAvailable(DenyAllEntitlementService::new);
        if (entitlement.hasPendingApplication(passengerId)) {
            log.warn("[TicketOrderService.{}] user {} has a concession application pending, month pass order refused", method, userId);
            systemLogService.log("TicketOrderService", method, "WARN", "Order refused, user " + userId + " has a pending concession application and a month pass in the order");
            throw new AppException(ErrorCode.ENTITLEMENT_REVIEW_PENDING);
        }
    }

    // Pays an order from the wallet and issues its tickets. Source: srs-06 UP-SALE-05; 06 §3, §4.2, §4.4, §4.5; UNI-30 Q1, Q8.
    @Override
    public IdempotentResult<PayTicketOrderResponse> payOrder(UUID ticketOrderId, PayTicketOrderRequest request, String idempotencyKey) {
        UUID userId = currentUserService.currentUserId();
        log.info("[TicketOrderService.payOrder] user={}, order={}, method={}", userId, ticketOrderId, request.getMethod());
        TicketOrder order = ticketOrderRepository.findById(ticketOrderId).orElseThrow(() -> {
            log.warn("[TicketOrderService.payOrder] order {} not found", ticketOrderId);
            return new AppException(ErrorCode.TICKET_ORDER_NOT_FOUND);
        });
        if (!accountOwnership.isOwner(userId, order.getBuyerTransitAccountId())) {
            log.warn("[TicketOrderService.payOrder] user {} does not own the account of order {}", userId, ticketOrderId);
            systemLogService.log("TicketOrderService", "payOrder", "WARN", "Payment refused, user " + userId + " is not the buyer of order " + ticketOrderId);
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        if (request.getMethod() != PaymentMethod.WALLET) {
            log.warn("[TicketOrderService.payOrder] method {} is not supported", request.getMethod());
            throw new AppException(ErrorCode.PAYMENT_METHOD_NOT_SUPPORTED);
        }
        refuseMonthlyOrderWhenReviewPending(userId, order);

        // The wallet PIN confirms the payment (UNI-90 Q15). A free order (0 VND, FREE_POOR) has no payment step (Q16).
        if (order.getTotalAmountVnd() != null && order.getTotalAmountVnd() > 0) {
            if (request.getPin() == null || request.getPin().isBlank()) {
                throw new AppException(ErrorCode.WALLET_PIN_INCORRECT);
            }
            walletPinService.verifyPin(order.getBuyerTransitAccountId(), request.getPin());
        }

        IdempotencyRequest idempotency = new IdempotencyRequest(IdempotencyScope.PAYMENT, userId, idempotencyKey,
                TicketOrderCalculator.payFingerprint(ticketOrderId, request.getMethod()), HttpStatus.OK.value());
        return idempotencyService.execute(idempotency, PayTicketOrderResponse.class, () -> settleOrder(userId, ticketOrderId));
    }

    // The account must exist (404), belong to the caller (403) and be ACTIVE (422), in that order, as the wallet does (UNI-26).
    private TransitAccount requireOwnedActiveAccount(UUID userId, UUID transitAccountId) {
        TransitAccount account = transitAccountRepository.findById(transitAccountId).orElseThrow(() -> {
            log.warn("[TicketOrderService.createOrder] account {} not found", transitAccountId);
            return new AppException(ErrorCode.WALLET_NOT_FOUND);
        });
        if (!accountOwnership.isOwner(userId, transitAccountId)) {
            log.warn("[TicketOrderService.createOrder] user {} does not own account {}", userId, transitAccountId);
            systemLogService.log("TicketOrderService", "createOrder", "WARN", "Order refused, user " + userId + " does not own account " + transitAccountId);
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            log.warn("[TicketOrderService.createOrder] account {} is {}", transitAccountId, account.getStatus());
            throw new AppException(ErrorCode.WALLET_NOT_ACTIVE);
        }
        return account;
    }

    // Fixes the price of every line and writes the order and its lines in AWAITING_PAYMENT. Source: srs-06 UP-SALE-02; 06 §4.2, §4.3.
    private TicketOrderResponse placeOrder(UUID userId, TransitAccount account, CreateTicketOrderRequest request, String clientKey) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        YearMonth month = YearMonth.now(clock.withZone(VIETNAM));

        List<PricedLine> priced = new ArrayList<>();
        for (TicketOrderLineRequest line : request.getLines()) {
            priced.add(priceLine(account, line));
        }
        long subtotal = TicketOrderCalculator.subtotal(priced.stream().map(PricedLine::lineAmountVnd).toList());
        long total = TicketOrderCalculator.total(subtotal, 0L);

        // The order column holds the SHA-256 of the stored key: unique per user, and it fits the 80-character column (UNI-30 Q3 a).
        String orderKey = IdempotencyKeys.requestHash(IdempotencyKeys.storedKey(IdempotencyScope.TICKET_ORDER, userId, clientKey));
        TicketOrder order = ticketOrderRepository.saveAndFlush(TicketOrder.builder()
                .ticketOrderId(UUID.randomUUID())
                .orderNo(TicketNumbers.orderNo(month, numberCounters.nextOrderSequence()))
                .channel(OrderChannel.WEB)
                .buyerTransitAccountId(account.getTransitAccountId())
                .holderPassengerId(account.getPassengerId())
                .status(TicketOrderStatus.AWAITING_PAYMENT)
                .currencyCode("VND")
                .subtotalVnd(subtotal)
                .discountVnd(0L)
                .totalAmountVnd(total)
                .paidAmountVnd(0L)
                .placedAt(now)
                .idempotencyKey(orderKey)
                .createdBy(userId)
                .updatedBy(userId)
                .build());

        List<TicketOrderLine> lines = new ArrayList<>();
        short lineNo = 1;
        for (PricedLine line : priced) {
            lines.add(ticketOrderLineRepository.saveAndFlush(TicketOrderLine.builder()
                    .ticketOrderId(order.getTicketOrderId())
                    .lineNo(lineNo++)
                    .ticketProductId(line.product().getTicketProductId())
                    .ticketPriceId(line.quote().getTicketPriceId())
                    .riderClassApplied(line.quote().getRiderClass())
                    .quantity((short) line.quantity())
                    .unitPriceVnd(line.quote().getPriceVnd())
                    .lineAmountVnd(line.lineAmountVnd())
                    .createdBy(userId)
                    .updatedBy(userId)
                    .build()));
        }
        log.info("[TicketOrderService.createOrder] order {} placed, total {} VND, {} line(s)", order.getOrderNo(), total, lines.size());
        systemLogService.log("TicketOrderService", "createOrder", "INFO",
                "Order " + order.getOrderNo() + " placed for account " + account.getTransitAccountId() + ", total " + total + " VND");
        return ticketOrderMapper.toOrderResponse(order, lines, productCodes(lines));
    }

    // The sellable product and its price for the rider today. Only an active TIME_PASS that needs no route is sold (UNI-30 D8).
    private PricedLine priceLine(TransitAccount account, TicketOrderLineRequest line) {
        TicketProduct product = ticketProductRepository.findByProductCode(line.getProductCode())
                .filter(found -> Boolean.TRUE.equals(found.getIsActive()))
                .orElseThrow(() -> {
                    log.warn("[TicketOrderService.createOrder] product {} not found", line.getProductCode());
                    return new AppException(ErrorCode.TICKET_PRODUCT_NOT_FOUND);
                });
        if (!TIME_PASS.equals(product.getProductGroup()) || Boolean.TRUE.equals(product.getRequiresScopeRoute())) {
            log.warn("[TicketOrderService.createOrder] product {} is not sold in this phase", line.getProductCode());
            throw new AppException(ErrorCode.TICKET_PRODUCT_NOT_SELLABLE);
        }
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice(product.getProductCode(), account.getPassengerId(), null, null);
        return new PricedLine(product, quote, line.getQuantity(), TicketOrderCalculator.lineAmount(line.getQuantity(), quote.getPriceVnd()));
    }

    // Takes the money, marks the order PAID, issues the tickets and marks it ISSUED, in the caller's transaction (UNI-30 D1, Q8).
    private PayTicketOrderResponse settleOrder(UUID userId, UUID ticketOrderId) {
        TicketOrder order = ticketOrderRepository.findByIdForUpdate(ticketOrderId)
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_ORDER_NOT_FOUND));
        if (order.getStatus() != TicketOrderStatus.AWAITING_PAYMENT) {
            log.warn("[TicketOrderService.payOrder] order {} is {}, not payable", ticketOrderId, order.getStatus());
            systemLogService.log("TicketOrderService", "payOrder", "WARN", "Payment refused, order " + order.getOrderNo() + " is " + order.getStatus());
            throw new AppException(ErrorCode.TICKET_ORDER_NOT_PAYABLE);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        YearMonth month = YearMonth.now(clock.withZone(VIETNAM));
        long total = order.getTotalAmountVnd();

        Payment payment = paymentRepository.saveAndFlush(Payment.builder()
                .paymentId(UUID.randomUUID())
                .ticketOrderId(order.getTicketOrderId())
                .transitAccountId(order.getBuyerTransitAccountId())
                .purpose(PaymentPurpose.TICKET_PURCHASE)
                .method(PaymentMethod.WALLET)
                .direction(PaymentDirection.IN)
                .status(PaymentStatus.SUCCEEDED)
                .amountVnd(total)
                .paidAt(now)
                .createdBy(userId)
                .updatedBy(userId)
                .build());
        LedgerEntryRecord entry = ledgerService.post(order.getBuyerTransitAccountId(), LedgerEntryType.TICKET_PURCHASE, LedgerDirection.DR,
                total, LedgerSource.ofTicketOrder(order.getTicketOrderId()));
        payment.setLedgerEntryId(entry.ledgerEntryId());
        payment.setLedgerBusinessDate(entry.businessDate());

        order.setStatus(TicketOrderStatus.PAID);
        order.setPaidAmountVnd(total);
        order.setPaidAt(now);
        order.setUpdatedBy(userId);
        ticketOrderRepository.saveAndFlush(order);

        List<TicketOrderLine> lines = ticketOrderLineRepository.findByTicketOrderIdOrderByLineNo(ticketOrderId);
        Map<Integer, TicketProduct> products = ticketProductRepository
                .findAllById(lines.stream().map(TicketOrderLine::getTicketProductId).distinct().toList()).stream()
                .collect(Collectors.toMap(TicketProduct::getTicketProductId, Function.identity()));
        List<PassengerTicket> tickets = new ArrayList<>();
        for (TicketOrderLine line : lines) {
            tickets.addAll(issueTickets(order, line, products.get(line.getTicketProductId()), month, now, userId));
        }
        passengerTicketRepository.saveAllAndFlush(tickets);

        order.setStatus(TicketOrderStatus.ISSUED);
        order.setIssuedAt(now);
        ticketOrderRepository.saveAndFlush(order);

        // Tells the buyer the purchase went through: items, amount, tickets issued and the balance left (UNI-81, request of 2026-11-11).
        String items = lines.stream().map(line -> line.getQuantity() + " × " + NotificationFormats.productName(products.get(line.getTicketProductId()).getProductCode()))
                .collect(Collectors.joining(", "));
        transitAccountRepository.findById(order.getBuyerTransitAccountId()).map(TransitAccount::getPassengerId).ifPresent(passengerId ->
                notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.TICKET_PURCHASED, passengerId,
                        Map.of("orderNo", order.getOrderNo(), "paidAt", NotificationFormats.dateTime(now), "items", items,
                                "ticketCount", String.valueOf(tickets.size())),
                        Map.of("amount", total, "balance", entry.balanceAfterVnd()),
                        Map.of("ticketOrderId", order.getTicketOrderId().toString()))));
        log.info("[TicketOrderService.payOrder] order {} paid {} VND, {} ticket(s) issued", order.getOrderNo(), total, tickets.size());
        systemLogService.log("TicketOrderService", "payOrder", "INFO",
                "Order " + order.getOrderNo() + " paid " + total + " VND from the wallet, " + tickets.size() + " ticket(s) issued, ledgerEntryId="
                        + entry.ledgerEntryId());
        Map<Integer, String> codes = products.values().stream().collect(Collectors.toMap(TicketProduct::getTicketProductId, TicketProduct::getProductCode));
        return PayTicketOrderResponse.builder()
                .order(ticketOrderMapper.toOrderResponse(order, lines, codes))
                .payment(ticketOrderMapper.toPaymentResponse(payment))
                .tickets(tickets.stream().map(ticket -> ticketOrderMapper.toTicketResponse(ticket, codes)).toList())
                .balanceAfterVnd(entry.balanceAfterVnd())
                .build();
    }

    // One ticket for each unit of the line. The id is made here, before the row is written (06 §3); a time pass starts ISSUED (UP-SALE-09 activates it).
    private List<PassengerTicket> issueTickets(TicketOrder order, TicketOrderLine line, TicketProduct product, YearMonth month,
            OffsetDateTime now, UUID userId) {
        TicketPrice price = ticketPriceRepository.findById(line.getTicketPriceId())
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_PRICE_NOT_FOUND));
        List<PassengerTicket> tickets = new ArrayList<>();
        for (int i = 0; i < line.getQuantity(); i++) {
            tickets.add(PassengerTicket.builder()
                    .passengerTicketId(UUID.randomUUID())
                    .ticketNo(TicketNumbers.ticketNo(month, numberCounters.nextTicketSequence()))
                    .ticketOrderLineId(line.getTicketOrderLineId())
                    .ticketProductId(line.getTicketProductId())
                    .transitAccountId(order.getBuyerTransitAccountId())
                    .passengerId(order.getHolderPassengerId())
                    .riderClassApplied(line.getRiderClassApplied())
                    .pricePaidVnd(line.getUnitPriceVnd())
                    .status(PassengerTicketStatus.ISSUED)
                    .purchasedAt(now)
                    .allocationStatus(TicketOrderCalculator.initialAllocationStatus(product.getAllocationMethod()))
                    .legalDocumentId(price.getLegalDocumentId())
                    .createdBy(userId)
                    .updatedBy(userId)
                    .build());
        }
        return tickets;
    }

    // Product code by product id for the lines of one order.
    private Map<Integer, String> productCodes(List<TicketOrderLine> lines) {
        return ticketProductRepository.findAllById(lines.stream().map(TicketOrderLine::getTicketProductId).distinct().toList()).stream()
                .collect(Collectors.toMap(TicketProduct::getTicketProductId, TicketProduct::getProductCode));
    }

    // Cancels the caller's own ISSUED ticket and refunds the price paid (PricePaidVnd). Source: UNI-75 Q1, Q2, Q3.
    @Override
    public IdempotentResult<PassengerTicketResponse> cancelTicket(UUID passengerTicketId, String idempotencyKey) {
        UUID userId = currentUserService.currentUserId();
        log.info("[TicketOrderService.cancelTicket] user={}, ticket={}", userId, passengerTicketId);
        IdempotencyRequest idempotency = new IdempotencyRequest(IdempotencyScope.REFUND, userId, idempotencyKey,
                TicketOrderCalculator.cancelFingerprint(passengerTicketId), HttpStatus.OK.value());
        return idempotencyService.execute(idempotency, PassengerTicketResponse.class, () -> doCancelTicket(userId, passengerTicketId));
    }

    private PassengerTicketResponse doCancelTicket(UUID userId, UUID passengerTicketId) {
        UUID transitAccountId = passengerAccountService.findMine().getTransitAccountId();
        PassengerTicket ticket = passengerTicketRepository.findById(passengerTicketId)
                .filter(found -> transitAccountId.equals(found.getTransitAccountId()))
                .orElseThrow(() -> {
                    log.warn("[TicketOrderService.cancelTicket] ticket {} not found for account {}", passengerTicketId, transitAccountId);
                    return new AppException(ErrorCode.PASSENGER_TICKET_NOT_FOUND);
                });
        if (ticket.getStatus() != PassengerTicketStatus.ISSUED) {
            log.warn("[TicketOrderService.cancelTicket] ticket {} is {}, not cancellable", passengerTicketId, ticket.getStatus());
            throw new AppException(ErrorCode.TICKET_NOT_CANCELLABLE);
        }
        if (ticket.getAllocationStatus() != AllocationStatus.NOT_REQUIRED
                && ticket.getAllocationStatus() != AllocationStatus.PENDING) {
            log.warn("[TicketOrderService.cancelTicket] ticket {} allocation is {}, locked", passengerTicketId, ticket.getAllocationStatus());
            throw new AppException(ErrorCode.TICKET_ALLOCATION_LOCKED);
        }

        long amount = ticket.getPricePaidVnd();
        OffsetDateTime now = OffsetDateTime.now(clock);
        Long ledgerEntryId = null;
        Long balanceAfter = null;
        if (amount > 0) {
            // A paid ticket always has a line (06 §4.4: TicketOrderLineId is NULL only for a free ticket, which has amount 0).
            UUID ticketOrderId = ticketOrderLineRepository.findById(ticket.getTicketOrderLineId())
                    .map(TicketOrderLine::getTicketOrderId)
                    .orElseThrow(() -> new IllegalStateException("Paid ticket " + passengerTicketId + " has no order line"));
            Payment payment = Payment.builder()
                    .paymentId(UUID.randomUUID())
                    .ticketOrderId(ticketOrderId)
                    .transitAccountId(transitAccountId)
                    .purpose(PaymentPurpose.REFUND)
                    .method(PaymentMethod.WALLET)
                    .direction(PaymentDirection.OUT)
                    .status(PaymentStatus.SUCCEEDED)
                    .amountVnd(amount)
                    .paidAt(now)
                    .createdBy(userId)
                    .updatedBy(userId)
                    .build();
            LedgerEntryRecord entry = ledgerService.post(transitAccountId, LedgerEntryType.REFUND, LedgerDirection.CR, amount,
                    LedgerSource.ofTicketOrder(ticketOrderId));
            payment.setLedgerEntryId(entry.ledgerEntryId());
            payment.setLedgerBusinessDate(entry.businessDate());
            paymentRepository.saveAndFlush(payment);
            ledgerEntryId = entry.ledgerEntryId();
            balanceAfter = entry.balanceAfterVnd();
        }

        ticket.setStatus(PassengerTicketStatus.CANCELLED);
        ticket.setUpdatedBy(userId);
        passengerTicketRepository.saveAndFlush(ticket);

        // Tells the ticket owner the ticket is cancelled and what came back to the wallet (UNI-81, request of 2026-11-11).
        String refundLine = amount > 0
                ? " Đã hoàn " + NotificationRenderer.formatMoney(amount) + " vào ví. Số dư hiện tại: " + NotificationRenderer.formatMoney(balanceAfter) + "."
                : " Vé miễn phí nên không có khoản hoàn.";
        String cancelledProduct = ticketProductRepository.findById(ticket.getTicketProductId()).map(TicketProduct::getProductCode).orElse("vé");
        transitAccountRepository.findById(transitAccountId).map(TransitAccount::getPassengerId).ifPresent(passengerId ->
                notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.TICKET_CANCELLED, passengerId,
                        Map.of("ticketNo", ticket.getTicketNo(), "productName", cancelledProduct,
                                "purchasedAt", NotificationFormats.dateTime(ticket.getPurchasedAt()),
                                "cancelledAt", NotificationFormats.dateTime(now), "refundLine", refundLine),
                        Map.of(), Map.of("passengerTicketId", passengerTicketId.toString()))));
        log.info("[TicketOrderService.cancelTicket] ticket {} cancelled, refunded {} VND, ledgerEntryId={}", passengerTicketId, amount, ledgerEntryId);
        systemLogService.log("TicketOrderService", "cancelTicket", "INFO",
                "Ticket " + passengerTicketId + " cancelled for account " + transitAccountId + ", refunded " + amount + " VND");
        Map<Integer, String> codes = ticketProductRepository.findById(ticket.getTicketProductId())
                .map(product -> Map.of(product.getTicketProductId(), product.getProductCode()))
                .orElse(Map.of());
        return ticketOrderMapper.toTicketResponse(ticket, codes);
    }

    private static final int MAX_MY_TICKETS_PAGE_SIZE = 100;

    // The rider's own purchased tickets, newest first, for the "my tickets" screen (UNI-72 Q1).
    @Override
    @Transactional(readOnly = true)
    public PageResponse<PassengerTicketResponse> listMyTickets(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_MY_TICKETS_PAGE_SIZE);
        UUID transitAccountId = passengerAccountService.findMine().getTransitAccountId();
        log.info("[TicketOrderService.listMyTickets] account={}, page={}, size={}", transitAccountId, safePage, safeSize);

        Page<PassengerTicket> tickets = passengerTicketRepository
                .findByTransitAccountIdOrderByPurchasedAtDesc(transitAccountId, PageRequest.of(safePage, safeSize));
        Map<Integer, String> codes = ticketProductRepository
                .findAllById(tickets.getContent().stream().map(PassengerTicket::getTicketProductId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(TicketProduct::getTicketProductId, TicketProduct::getProductCode));

        List<PassengerTicketResponse> items = tickets.getContent().stream()
                .map(ticket -> ticketOrderMapper.toTicketResponse(ticket, codes))
                .toList();
        systemLogService.log("TicketOrderService", "listMyTickets", "INFO",
                "Listed " + items.size() + " of " + tickets.getTotalElements() + " tickets for account: " + transitAccountId);
        return PageResponse.<PassengerTicketResponse>builder()
                .page(safePage)
                .size(safeSize)
                .totalElements(tickets.getTotalElements())
                .totalPages(tickets.getTotalPages())
                .items(items)
                .build();
    }
}
