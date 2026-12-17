package vn.unipass.service.impl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.unipass.dto.response.ticket.TicketActivationResult;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.entity.TicketProduct;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.TicketLifecycleMapper;
import vn.unipass.repository.PassengerTicketRepository;
import vn.unipass.repository.TicketProductRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TicketLifecycle;
import vn.unipass.service.calculator.TicketLifecycleCalculator;
import vn.unipass.service.calculator.TicketLifecycleCalculator.TicketCandidate;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TicketLifecycleServiceImpl implements TicketLifecycle {

    private static final List<PassengerTicketStatus> OPEN_STATUSES = List.of(PassengerTicketStatus.ISSUED,
            PassengerTicketStatus.ACTIVE);
    // A bean-to-bean call has no controller to translate a framework exception, so a RowVersion conflict (BaseEntity
    // @Version) is retried with a fresh read instead of leaking past this interface (review F2).
    private static final int MAX_ATTEMPTS = 3;

    PassengerTicketRepository passengerTicketRepository;
    TicketProductRepository ticketProductRepository;
    TicketLifecycleMapper ticketLifecycleMapper;
    SystemLogService systemLogService;
    PlatformTransactionManager transactionManager;
    TransitAccountRepository transitAccountRepository;
    NotificationPublisher notificationPublisher;

    // Only usable for ISSUED (not tapped yet) or ACTIVE still within its window; a past-due ACTIVE ticket is expired here (Q2 b, Q3).
    @Override
    public boolean isUsable(UUID transitAccountId, OffsetDateTime at) {
        log.info("[TicketLifecycle.isUsable] Checking account {} at {}", transitAccountId, at);
        return withRetry("isUsable", () -> isUsableOnce(transitAccountId, at));
    }

    // Same rule as isUsable without the EXPIRED write, for read-only callers (UP-AI-04; UNI-91 Q21).
    @Override
    public boolean hasUsablePassReadOnly(UUID transitAccountId, OffsetDateTime at) {
        log.info("[TicketLifecycle.hasUsablePassReadOnly] Checking account {} at {}", transitAccountId, at);
        return pickTicket(transitAccountId, at)
                .map(ticket -> TicketLifecycleCalculator.isUsable(ticket.getStatus(), ticket.getValidTo(), at))
                .orElse(false);
    }

    // Moves ISSUED to ACTIVE on the first valid tap; an already ACTIVE ticket is returned unchanged (UP-SALE-09, Q1, Q2 b).
    @Override
    public TicketActivationResult activateOnFirstTap(UUID transitAccountId, OffsetDateTime at) {
        log.info("[TicketLifecycle.activateOnFirstTap] account {} at {}", transitAccountId, at);
        return withRetry("activateOnFirstTap", () -> activateOnFirstTapOnce(transitAccountId, at));
    }

    private boolean isUsableOnce(UUID transitAccountId, OffsetDateTime at) {
        Optional<PassengerTicket> chosen = pickTicket(transitAccountId, at);
        if (chosen.isEmpty()) {
            log.info("[TicketLifecycle.isUsable] No ISSUED/ACTIVE time pass for account {}", transitAccountId);
            return false;
        }
        PassengerTicket ticket = chosen.get();
        expireIfPastDue(ticket, at);
        boolean usable = TicketLifecycleCalculator.isUsable(ticket.getStatus(), ticket.getValidTo(), at);
        if (!usable) {
            log.warn("[TicketLifecycle.isUsable] Ticket {} not usable at {} (status {})", ticket.getPassengerTicketId(), at,
                    ticket.getStatus());
        }
        return usable;
    }

    private TicketActivationResult activateOnFirstTapOnce(UUID transitAccountId, OffsetDateTime at) {
        PassengerTicket ticket = pickTicket(transitAccountId, at).orElseThrow(() -> {
            log.warn("[TicketLifecycle.activateOnFirstTap] No ISSUED/ACTIVE time pass for account {}", transitAccountId);
            systemLogService.log("TicketLifecycle", "activateOnFirstTap", "WARN",
                    "No usable time pass for account " + transitAccountId);
            return new AppException(ErrorCode.PASSENGER_TICKET_NOT_USABLE);
        });
        expireIfPastDue(ticket, at);
        if (ticket.getStatus() == PassengerTicketStatus.ACTIVE) {
            log.info("[TicketLifecycle.activateOnFirstTap] Ticket {} already ACTIVE, nothing written",
                    ticket.getPassengerTicketId());
            return ticketLifecycleMapper.toActivationResult(ticket);
        }
        if (ticket.getStatus() != PassengerTicketStatus.ISSUED) {
            log.warn("[TicketLifecycle.activateOnFirstTap] Ticket {} is {}, cannot activate", ticket.getPassengerTicketId(),
                    ticket.getStatus());
            throw new AppException(ErrorCode.PASSENGER_TICKET_NOT_USABLE);
        }

        TicketProduct product = ticketProductRepository.findById(ticket.getTicketProductId())
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_PRODUCT_NOT_FOUND));
        OffsetDateTime validTo = TicketLifecycleCalculator.computeValidTo(at, product.getValidityDays());
        ticket.setActivatedAt(at);
        ticket.setValidFrom(at);
        ticket.setValidTo(validTo);
        ticket.setStatus(PassengerTicketStatus.ACTIVE);
        ticket.setUpdatedBy(UserAccount.SYSTEM_ACCOUNT_ID);
        passengerTicketRepository.save(ticket);
        // Tells the ticket holder the pass is active; an account with no passenger has no one to tell (UNI-81 Q20 A).
        transitAccountRepository.findById(transitAccountId).map(account -> account.getPassengerId()).ifPresent(passengerId ->
                notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.TICKET_ACTIVATED, passengerId,
                        Map.of("productName", NotificationFormats.passName(product.getProductCode()), "activatedAt", NotificationFormats.dateTime(at),
                                "validTo", NotificationFormats.dateTime(validTo)),
                        Map.of(), Map.of("passengerTicketId", ticket.getPassengerTicketId().toString()))));
        systemLogService.log("TicketLifecycle", "activateOnFirstTap", "INFO",
                "Ticket " + ticket.getPassengerTicketId() + " activated at " + at + ", ValidTo " + validTo);
        log.info("[TicketLifecycle.activateOnFirstTap] Ticket {} activated, ValidTo {}", ticket.getPassengerTicketId(), validTo);
        return ticketLifecycleMapper.toActivationResult(ticket);
    }

    // Writes EXPIRED the moment an ACTIVE ticket is found past its ValidTo; no scheduled job (Q2 b).
    private void expireIfPastDue(PassengerTicket ticket, OffsetDateTime at) {
        if (ticket.getStatus() == PassengerTicketStatus.ACTIVE && TicketLifecycleCalculator.isPastValidTo(ticket.getValidTo(), at)) {
            ticket.setStatus(PassengerTicketStatus.EXPIRED);
            ticket.setUpdatedBy(UserAccount.SYSTEM_ACCOUNT_ID);
            passengerTicketRepository.save(ticket);
            log.info("[TicketLifecycle.expireIfPastDue] Ticket {} expired at {} (ValidTo {})", ticket.getPassengerTicketId(), at,
                    ticket.getValidTo());
            systemLogService.log("TicketLifecycle", "expireIfPastDue", "INFO",
                    "Ticket " + ticket.getPassengerTicketId() + " moved to EXPIRED at " + at);
        }
    }

    // The one ISSUED/ACTIVE ticket a call acts on at this instant, chosen by TicketLifecycleCalculator.pick (Q5, F1).
    private Optional<PassengerTicket> pickTicket(UUID transitAccountId, OffsetDateTime at) {
        List<PassengerTicket> tickets = passengerTicketRepository.findByTransitAccountIdAndStatusIn(transitAccountId, OPEN_STATUSES);
        Map<UUID, PassengerTicket> byId = tickets.stream().collect(Collectors.toMap(PassengerTicket::getPassengerTicketId, t -> t));
        List<TicketCandidate> candidates = tickets.stream()
                .map(t -> new TicketCandidate(t.getPassengerTicketId(), t.getStatus(), t.getValidTo(), t.getPurchasedAt()))
                .toList();
        return TicketLifecycleCalculator.pick(candidates, at).map(c -> byId.get(c.passengerTicketId()));
    }

    // Runs attempt in its own transaction, up to MAX_ATTEMPTS times, re-reading on every retry so a losing side of a
    // RowVersion conflict (BaseEntity @Version) simply sees the winner's already-written result (review F2).
    private <T> T withRetry(String method, Supplier<T> attempt) {
        TransactionTemplate transactions = new TransactionTemplate(transactionManager);
        for (int attemptNo = 1; attemptNo <= MAX_ATTEMPTS; attemptNo++) {
            try {
                return transactions.execute(status -> attempt.get());
            } catch (ObjectOptimisticLockingFailureException e) {
                log.warn("[TicketLifecycle.{}] Concurrent update on attempt {}/{}, retrying", method, attemptNo, MAX_ATTEMPTS);
                if (attemptNo == MAX_ATTEMPTS) {
                    systemLogService.log("TicketLifecycle", method, "WARN",
                            "Concurrent update conflict after " + MAX_ATTEMPTS + " attempts");
                    throw new AppException(ErrorCode.CONCURRENT_UPDATE_CONFLICT);
                }
            }
        }
        throw new AppException(ErrorCode.CONCURRENT_UPDATE_CONFLICT);
    }
}
