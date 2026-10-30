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
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.unipass.domain.idempotency.IdempotencyRequest;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.response.ticket.PassengerTicketResponse;
import vn.unipass.dto.response.ticket.PayTicketOrderResponse;
import vn.unipass.dto.response.ticket.PaymentResponse;
import vn.unipass.dto.response.ticket.TicketOrderLineResponse;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.dto.response.ticket.TicketPriceQuote;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.entity.Payment;
import vn.unipass.entity.TicketOrder;
import vn.unipass.entity.TicketOrderLine;
import vn.unipass.entity.TicketPrice;
import vn.unipass.entity.TicketProduct;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.IdempotencyScope;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.OrderChannel;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.TicketOrderStatus;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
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
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TicketOrderService;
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
    TicketProductRepository ticketProductRepository;
    TicketPriceRepository ticketPriceRepository;
    TicketOrderRepository ticketOrderRepository;
    TicketOrderLineRepository ticketOrderLineRepository;
    PassengerTicketRepository passengerTicketRepository;
    PaymentRepository paymentRepository;
    TicketNumberJdbcRepository numberCounters;
    TicketPriceService ticketPriceService;
    IdempotencyService idempotencyService;
    LedgerService ledgerService;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    Clock clock;

    /** A requested line after its price has been fixed. */
    private record PricedLine(TicketProduct product, TicketPriceQuote quote, int quantity, long lineAmountVnd) {}

    // Places an order at today's price for the rider's own active account. Source: srs-06 UP-SALE-01, 02, 03, 05; 06 §4.2, §4.3, §6.
    @Override
    public IdempotentResult<TicketOrderResponse> createOrder(CreateTicketOrderRequest request, String idempotencyKey) {
        UUID userId = currentUserService.currentUserId();
        log.info("[TicketOrderService.createOrder] user={}, account={}, lines={}", userId, request.getTransitAccountId(), request.getLines().size());
        TransitAccount account = requireOwnedActiveAccount(userId, request.getTransitAccountId());

        List<TicketOrderCalculator.Line> lines = request.getLines().stream()
                .map(line -> new TicketOrderCalculator.Line(line.getProductCode(), line.getQuantity()))
                .toList();
        IdempotencyRequest idempotency = new IdempotencyRequest(IdempotencyScope.TICKET_ORDER, userId, idempotencyKey,
                TicketOrderCalculator.createFingerprint(account.getTransitAccountId(), lines), HttpStatus.CREATED.value());
        return idempotencyService.execute(idempotency, TicketOrderResponse.class, () -> placeOrder(userId, account, request, idempotencyKey));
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
        return toOrderResponse(order, lines, productCodes(lines));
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

        log.info("[TicketOrderService.payOrder] order {} paid {} VND, {} ticket(s) issued", order.getOrderNo(), total, tickets.size());
        systemLogService.log("TicketOrderService", "payOrder", "INFO",
                "Order " + order.getOrderNo() + " paid " + total + " VND from the wallet, " + tickets.size() + " ticket(s) issued, ledgerEntryId="
                        + entry.ledgerEntryId());
        Map<Integer, String> codes = products.values().stream().collect(Collectors.toMap(TicketProduct::getTicketProductId, TicketProduct::getProductCode));
        return PayTicketOrderResponse.builder()
                .order(toOrderResponse(order, lines, codes))
                .payment(PaymentResponse.builder()
                        .paymentId(payment.getPaymentId())
                        .method(payment.getMethod())
                        .status(payment.getStatus())
                        .amountVnd(payment.getAmountVnd())
                        .paidAt(payment.getPaidAt())
                        .build())
                .tickets(tickets.stream().map(ticket -> toTicketResponse(ticket, codes)).toList())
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

    // Maps an order and its lines to the response.
    private TicketOrderResponse toOrderResponse(TicketOrder order, List<TicketOrderLine> lines, Map<Integer, String> codes) {
        return TicketOrderResponse.builder()
                .ticketOrderId(order.getTicketOrderId())
                .orderNo(order.getOrderNo())
                .status(order.getStatus())
                .channel(order.getChannel())
                .currencyCode(order.getCurrencyCode())
                .subtotalVnd(order.getSubtotalVnd())
                .discountVnd(order.getDiscountVnd())
                .totalAmountVnd(order.getTotalAmountVnd())
                .paidAmountVnd(order.getPaidAmountVnd())
                .placedAt(order.getPlacedAt())
                .paidAt(order.getPaidAt())
                .issuedAt(order.getIssuedAt())
                .lines(lines.stream().map(line -> TicketOrderLineResponse.builder()
                        .lineNo(line.getLineNo().intValue())
                        .productCode(codes.get(line.getTicketProductId()))
                        .riderClass(line.getRiderClassApplied())
                        .quantity(line.getQuantity().intValue())
                        .unitPriceVnd(line.getUnitPriceVnd())
                        .lineAmountVnd(line.getLineAmountVnd())
                        .build()).toList())
                .build();
    }

    // Maps an issued ticket to the response.
    private PassengerTicketResponse toTicketResponse(PassengerTicket ticket, Map<Integer, String> codes) {
        return PassengerTicketResponse.builder()
                .passengerTicketId(ticket.getPassengerTicketId())
                .ticketNo(ticket.getTicketNo())
                .productCode(codes.get(ticket.getTicketProductId()))
                .status(ticket.getStatus())
                .riderClass(ticket.getRiderClassApplied())
                .pricePaidVnd(ticket.getPricePaidVnd())
                .purchasedAt(ticket.getPurchasedAt())
                .build();
    }
}
