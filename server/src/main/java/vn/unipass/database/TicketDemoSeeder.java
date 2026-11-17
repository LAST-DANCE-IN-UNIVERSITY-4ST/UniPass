package vn.unipass.database;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.request.wallet.SetWalletPinRequest;
import vn.unipass.dto.request.wallet.TopUpRequest;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.UserType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TicketOrderService;
import vn.unipass.service.WalletPinService;
import vn.unipass.service.WalletService;

/**
 * Demo tickets for pax02 (UNI-72 Q1, Q3, Q4, Q6): one top-up of 3,000,000 VND, then 20 orders (14 MULTI_DAY, 4
 * MULTI_WEEK, 2 MULTI_MONTH), every one through the real {@link WalletService#topUp} / {@link
 * TicketOrderService#createOrder} / {@link TicketOrderService#payOrder} — no hand-written row, no hand-picked
 * timestamp (the real {@code Clock} stamps every row, so all 20 land within the seeder's run, Q4). Runs only when
 * {@code unipass.seed.ticket-demo.enabled=true} (SEED_TICKET_DEMO), never in a migration. Idempotent by
 * construction: every call below reuses the same deterministic Idempotency-Key on every run, so a rerun replays the
 * stored results through the normal idempotency mechanism instead of creating a second set of rows — no separate
 * "already seeded" check is needed. Depends on {@link WalletDemoSeeder} having created pax02 first; if it has not,
 * this seeder logs why and does nothing rather than guessing an order between two {@code CommandLineRunner} beans.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "unipass.seed.ticket-demo.enabled", havingValue = "true")
public class TicketDemoSeeder implements CommandLineRunner {

    private static final int PAX02 = 2;
    private static final long TOP_UP_VND = 3_000_000L;
    // Demo-only, predictable PIN so the seeded top-up can pass WalletPinService.verifyPin (UNI-75 Q8); a real
    // passenger sets their own PIN through the app, this is only so pax02's seeded data matches the real top-up path.
    private static final String DEMO_PIN = "135790";

    // productCode -> how many single-ticket orders to place (UNI-72 Q3).
    private static final List<ProductCount> ORDERS = List.of(
            new ProductCount("MULTI_DAY", 14),
            new ProductCount("MULTI_WEEK", 4),
            new ProductCount("MULTI_MONTH", 2));

    private final UserAccountRepository userAccountRepository;
    private final WalletService walletService;
    private final WalletPinService walletPinService;
    private final TicketOrderService ticketOrderService;
    private final SystemLogService systemLogService;

    // Optional: present only when SEED_WALLET_DEMO=true too. Spring Boot does not order unrelated CommandLineRunner
    // beans by declaration, so this seeder calls it directly (idempotent, safe to call again) instead of hoping
    // WalletDemoSeeder happens to run first — found while isolating this seeder's own test onto a fresh database.
    @Autowired(required = false)
    private WalletDemoSeeder walletDemoSeeder;

    private record ProductCount(String productCode, int count) {}

    @Override
    public void run(String... args) {
        if (walletDemoSeeder != null) {
            walletDemoSeeder.run();
        }
        UUID pax02AccountId = WalletDemoSeeder.accountId(PAX02);
        if (!userAccountRepository.existsById(pax02AccountId)) {
            log.warn("[TicketDemoSeeder.run] pax02 does not exist yet; enable SEED_WALLET_DEMO=true and restart first, "
                    + "not seeding tickets this run");
            return;
        }
        UUID transitAccountId = WalletDemoSeeder.transitAccountId(PAX02);
        log.info("[TicketDemoSeeder.run] Seeding demo tickets for pax02, account {}", transitAccountId);

        List<String> productCodes = new ArrayList<>();
        ORDERS.forEach(line -> { for (int i = 0; i < line.count(); i++) productCodes.add(line.productCode()); });

        asPax02(pax02AccountId, () -> {
            if (!creditPax02(transitAccountId)) {
                return;
            }
            for (int i = 0; i < productCodes.size(); i++) {
                placeAndPayOneTicket(transitAccountId, productCodes.get(i), i);
            }
            log.info("[TicketDemoSeeder.run] Done: top-up {} VND + {} ticket orders for pax02", TOP_UP_VND,
                    productCodes.size());
            systemLogService.log("TicketDemoSeeder", "run", "INFO",
                    "Seeded top-up " + TOP_UP_VND + " VND and " + productCodes.size() + " ticket orders for pax02");
        });
    }

    // Runs action with pax02 as the logged-in principal, the same shape WalletController/TicketOrderController see
    // on a real request, then clears it — this CommandLineRunner has no HTTP request to carry a session.
    private void asPax02(UUID userAccountId, Runnable action) {
        var principal = new AuthenticatedUser(userAccountId, UserType.PASSENGER);
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        try {
            action.run();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    // Same amount, same key, every run: a rerun replays the first result instead of adding the money twice (UNI-72 Q8).
    // Sets the demo PIN first (idempotent: setting the same PIN again just keeps it) so the top-up passes
    // WalletPinService.verifyPin the same way a real passenger's would (UNI-75 Q8, Q9).
    // Returns false when direct top-up is switched off (UNI-79 Q22). The public top-up then refuses, and that refusal
    // must not abort the whole process: a CommandLineRunner exception stops the server. Demo tickets stay unseeded
    // until PAYMENT_DIRECT_TOPUP_ENABLED=true.
    private boolean creditPax02(UUID transitAccountId) {
        // currentPin is ignored on the first call (no row yet) and matches on every later one, since both calls use
        // the same DEMO_PIN — keeps this idempotent across reruns without first checking whether a PIN exists.
        walletPinService.setPin(transitAccountId, SetWalletPinRequest.builder().currentPin(DEMO_PIN).newPin(DEMO_PIN).build());
        TopUpRequest request = TopUpRequest.builder().amountVnd(TOP_UP_VND).pin(DEMO_PIN).build();
        try {
            walletService.topUp(transitAccountId, request, "seed-UNI-72-topup-pax02");
            return true;
        } catch (AppException ex) {
            if (ex.getErrorCode() != ErrorCode.DIRECT_TOPUP_DISABLED) {
                throw ex;
            }
            log.warn("[TicketDemoSeeder.run] Direct top-up is off, demo tickets were not seeded. "
                    + "Set PAYMENT_DIRECT_TOPUP_ENABLED=true to seed them");
            return false;
        }
    }

    // One order, one line, paid at once — same deterministic keys every run (UNI-72 Q3, Q4).
    private void placeAndPayOneTicket(UUID transitAccountId, String productCode, int index) {
        String orderKey = "seed-UNI-72-order-" + index;
        CreateTicketOrderRequest orderRequest = CreateTicketOrderRequest.builder()
                .transitAccountId(transitAccountId)
                .lines(List.of(TicketOrderLineRequest.builder().productCode(productCode).quantity(1).build()))
                .build();
        UUID ticketOrderId = ticketOrderService.createOrder(orderRequest, orderKey).body().getTicketOrderId();

        String payKey = "seed-UNI-72-pay-" + index;
        // The wallet PIN confirms every paid order now (UNI-90 Q15); pax02 has the demo PIN set above.
        PayTicketOrderRequest payRequest = PayTicketOrderRequest.builder().method(PaymentMethod.WALLET).pin(DEMO_PIN).build();
        ticketOrderService.payOrder(ticketOrderId, payRequest, payKey);
    }
}
