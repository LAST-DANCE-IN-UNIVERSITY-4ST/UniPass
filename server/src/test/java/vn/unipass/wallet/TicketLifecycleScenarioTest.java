package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.response.ticket.PayTicketOrderResponse;
import vn.unipass.dto.response.ticket.TicketActivationResult;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.TicketLifecycle;

/**
 * UNI-31 TEST.md T1 to T10, T12 to T14: TicketLifecycle called directly as module Đo would at tap-in, no login, no HTTP
 * (RideWalletService mẫu). Each test buys its own time pass, so tests do not depend on each other.
 */
class TicketLifecycleScenarioTest extends TicketSalesScenarioSupport {

    private static final OffsetDateTime AT = OffsetDateTime.parse("2026-11-02T08:00:00Z");

    @Autowired
    private TicketLifecycle lifecycle;

    private static TicketOrderLineRequest line(String productCode) {
        return TicketOrderLineRequest.builder().productCode(productCode).quantity(1).build();
    }

    // Buys one ticket of the product and returns the account it was issued to, as ISSUED, untouched by activation.
    private UUID buy(Wallet w, String productCode) throws Exception {
        CreateTicketOrderRequest request = CreateTicketOrderRequest.builder().transitAccountId(w.transitAccountId())
                .lines(List.of(line(productCode))).build();
        TicketOrderResponse placed = asRider(w, () -> orders.createOrder(request, clientKey()).body());
        asRider(w, () -> orders.payOrder(placed.getTicketOrderId(),
                PayTicketOrderRequest.builder().method(PaymentMethod.WALLET).pin(PIN).build(), clientKey()).body());
        return w.transitAccountId();
    }

    private Map<String, Object> latestTicketRow(UUID transitAccountId) {
        return admin().queryForMap(
                "select * from tblPassengerTicket where TransitAccountId = ? order by PurchasedAt desc limit 1", transitAccountId);
    }

    @Test
    @DisplayName("UNI-31 T1 activating an ISSUED day pass sets ActivatedAt/ValidFrom = at and ValidTo = at + 1 day, ACTIVE (1.2, UP-SALE-09)")
    void t1_activateDayPass() throws Exception {
        UUID account = buy(rider(false, 100_000), "MULTI_DAY");

        TicketActivationResult result = lifecycle.activateOnFirstTap(account, AT);

        assertThat(result.status()).isEqualTo(PassengerTicketStatus.ACTIVE);
        assertThat(result.validFrom()).isEqualTo(AT);
        assertThat(result.validTo()).isEqualTo(AT.plusDays(1));
        assertThat(latestTicketRow(account)).containsEntry("status", "ACTIVE");
    }

    @Test
    @DisplayName("UNI-31 T2 activating a week pass sets ValidTo = at + 7 days (1.2)")
    void t2_activateWeekPass() throws Exception {
        UUID account = buy(rider(false, 300_000), "MULTI_WEEK");

        TicketActivationResult result = lifecycle.activateOnFirstTap(account, AT);

        assertThat(result.validTo()).isEqualTo(AT.plusDays(7));
    }

    @Test
    @DisplayName("UNI-31 T3 activating a month pass sets ValidTo = at + 30 days (1.2)")
    void t3_activateMonthPass() throws Exception {
        UUID account = buy(rider(false, 600_000), "MULTI_MONTH");

        TicketActivationResult result = lifecycle.activateOnFirstTap(account, AT);

        assertThat(result.validTo()).isEqualTo(AT.plusDays(30));
    }

    @Test
    @DisplayName("UNI-31 T4 a freshly issued, not yet tapped ticket is usable (1.1, 1.3, Q3)")
    void t4_issuedIsUsable() throws Exception {
        UUID account = buy(rider(false, 100_000), "MULTI_DAY");

        assertThat(lifecycle.isUsable(account, AT)).isTrue();
    }

    @Test
    @DisplayName("UNI-31 T5 an ACTIVE ticket is usable before its ValidTo (1.3, Q3)")
    void t5_activeBeforeValidToIsUsable() throws Exception {
        UUID account = buy(rider(false, 100_000), "MULTI_DAY");
        lifecycle.activateOnFirstTap(account, AT);

        assertThat(lifecycle.isUsable(account, AT.plusHours(1))).isTrue();
    }

    @Test
    @DisplayName("UNI-31 T6 an expired ticket (at past ValidTo) is refused, not usable (1.4, Q3)")
    void t6_pastValidToIsRefused() throws Exception {
        UUID account = buy(rider(false, 100_000), "MULTI_DAY");
        lifecycle.activateOnFirstTap(account, AT);

        assertThat(lifecycle.isUsable(account, AT.plusDays(2))).isFalse();
    }

    @Test
    @DisplayName("UNI-31 T7 activating an already ACTIVE ticket again changes nothing and is not refused (Q1)")
    void t7_activateIsIdempotent() throws Exception {
        UUID account = buy(rider(false, 100_000), "MULTI_DAY");
        TicketActivationResult first = lifecycle.activateOnFirstTap(account, AT);

        TicketActivationResult second = lifecycle.activateOnFirstTap(account, AT.plusHours(3));

        assertThat(second.status()).isEqualTo(first.status());
        assertThat(second.validFrom()).isEqualTo(first.validFrom());
        assertThat(second.validTo()).isEqualTo(first.validTo());
    }

    @Test
    @DisplayName("UNI-31 T8 an account with no ISSUED/ACTIVE time pass is not usable, and activation refuses (Q3)")
    void t8_noTicketAtAll() throws Exception {
        UUID account = rider(false, 0).transitAccountId();

        assertThat(lifecycle.isUsable(account, AT)).isFalse();
        assertThatThrownBy(() -> lifecycle.activateOnFirstTap(account, AT)).isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.PASSENGER_TICKET_NOT_USABLE);
    }

    @Test
    @DisplayName("UNI-31 T9 checking a past-due ACTIVE ticket is refused and writes Status = EXPIRED, with no job (Q2 b)")
    void t9_lazyExpiry() throws Exception {
        UUID account = buy(rider(false, 100_000), "MULTI_DAY");
        lifecycle.activateOnFirstTap(account, AT);

        boolean usable = lifecycle.isUsable(account, AT.plusDays(2));

        assertThat(usable).isFalse();
        assertThat(latestTicketRow(account)).containsEntry("status", "EXPIRED");
    }

    @Test
    @DisplayName("UNI-31 T10 with an ACTIVE ticket still usable and a newer ISSUED one, the ACTIVE ticket is the one acted on (Q5)")
    void t10_picksActiveOverNewerIssued() throws Exception {
        Wallet w = rider(false, 300_000);
        UUID account = buy(w, "MULTI_DAY");
        lifecycle.activateOnFirstTap(account, AT);
        buy(w, "MULTI_WEEK");

        assertThat(lifecycle.isUsable(account, AT.plusHours(1))).isTrue();
        TicketActivationResult result = lifecycle.activateOnFirstTap(account, AT.plusHours(2));
        assertThat(result.status()).isEqualTo(PassengerTicketStatus.ACTIVE);
        assertThat(result.validTo()).isEqualTo(AT.plusDays(1));
    }

    @Test
    @DisplayName("UNI-31 T12 an ACTIVE ticket already past its ValidTo does not block a still-usable ISSUED one (review F1)")
    void t12_expiredActiveDoesNotBlockUsableIssued() throws Exception {
        Wallet w = rider(false, 300_000);
        UUID account = buy(w, "MULTI_DAY");
        lifecycle.activateOnFirstTap(account, AT);
        buy(w, "MULTI_WEEK");
        OffsetDateTime pastDayPass = AT.plusDays(2);

        assertThat(lifecycle.isUsable(account, pastDayPass)).isTrue();
        TicketActivationResult result = lifecycle.activateOnFirstTap(account, pastDayPass);

        assertThat(result.status()).isEqualTo(PassengerTicketStatus.ACTIVE);
        assertThat(result.validTo()).isEqualTo(pastDayPass.plusDays(7));
    }

    @Test
    @DisplayName("UNI-31 T13 concurrent checks on the same past-due ACTIVE ticket all succeed, no raw concurrency exception leaks (review F2)")
    void t13_concurrentExpiryDoesNotLeakException() throws Exception {
        UUID account = buy(rider(false, 100_000), "MULTI_DAY");
        lifecycle.activateOnFirstTap(account, AT);
        OffsetDateTime pastDue = AT.plusDays(2);

        List<Boolean> outcomes = inParallel(5, () -> lifecycle.isUsable(account, pastDue));

        assertThat(outcomes).containsOnly(false);
        assertThat(latestTicketRow(account)).containsEntry("status", "EXPIRED");
    }

    @Test
    @DisplayName("UNI-31 T14 concurrent activations of the same ISSUED ticket all succeed with the same result, no exception leaks (review F2, round 2 G2)")
    void t14_concurrentActivationDoesNotLeakException() throws Exception {
        UUID account = buy(rider(false, 100_000), "MULTI_DAY");

        List<TicketActivationResult> outcomes = inParallel(5, () -> lifecycle.activateOnFirstTap(account, AT));

        assertThat(outcomes).allSatisfy(result -> {
            assertThat(result.status()).isEqualTo(PassengerTicketStatus.ACTIVE);
            assertThat(result.validFrom()).isEqualTo(AT);
            assertThat(result.validTo()).isEqualTo(AT.plusDays(1));
        });
        assertThat(latestTicketRow(account)).containsEntry("status", "ACTIVE");
    }
}
