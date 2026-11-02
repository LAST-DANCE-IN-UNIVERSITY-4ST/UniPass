package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.service.calculator.TicketLifecycleCalculator.TicketCandidate;

/** UNI-31 TEST.md U1 to U13: pure rules, no Spring, no I/O. */
class TicketLifecycleCalculatorTest {

    private static final OffsetDateTime VALID_TO = OffsetDateTime.parse("2026-11-03T08:00:00Z");

    @Test
    @DisplayName("U1 an ISSUED ticket, never tapped, is usable at any time (Q3)")
    void u1_issuedIsAlwaysUsable() {
        boolean usable = TicketLifecycleCalculator.isUsable(PassengerTicketStatus.ISSUED, null,
                OffsetDateTime.parse("2099-01-01T00:00:00Z"));

        assertThat(usable).isTrue();
    }

    @Test
    @DisplayName("U2 an ACTIVE ticket is usable when at is not after ValidTo (Q3)")
    void u2_activeBeforeValidToIsUsable() {
        boolean usable = TicketLifecycleCalculator.isUsable(PassengerTicketStatus.ACTIVE, VALID_TO, VALID_TO);

        assertThat(usable).isTrue();
    }

    @Test
    @DisplayName("U3 an ACTIVE ticket is not usable when at is after ValidTo (Q3)")
    void u3_activeAfterValidToIsNotUsable() {
        boolean usable = TicketLifecycleCalculator.isUsable(PassengerTicketStatus.ACTIVE, VALID_TO, VALID_TO.plusSeconds(1));

        assertThat(usable).isFalse();
    }

    @ParameterizedTest(name = "U4 {0} is never usable (Q3)")
    @EnumSource(value = PassengerTicketStatus.class, names = {"EXPIRED", "CANCELLED", "REFUNDED", "EXHAUSTED"})
    void u4_terminalStatusesAreNotUsable(PassengerTicketStatus status) {
        boolean usable = TicketLifecycleCalculator.isUsable(status, VALID_TO, VALID_TO.minusDays(1));

        assertThat(usable).isFalse();
    }

    @Test
    @DisplayName("U5 a day pass's ValidTo is ValidFrom plus 1 day (V18 ValidityDays)")
    void u5_dayPassValidTo() {
        OffsetDateTime from = OffsetDateTime.parse("2026-11-02T08:00:00Z");

        assertThat(TicketLifecycleCalculator.computeValidTo(from, (short) 1)).isEqualTo(from.plusDays(1));
    }

    @Test
    @DisplayName("U6 a week pass's ValidTo is ValidFrom plus 7 days (V18 ValidityDays)")
    void u6_weekPassValidTo() {
        OffsetDateTime from = OffsetDateTime.parse("2026-11-02T08:00:00Z");

        assertThat(TicketLifecycleCalculator.computeValidTo(from, (short) 7)).isEqualTo(from.plusDays(7));
    }

    @Test
    @DisplayName("U7 a month pass's ValidTo is ValidFrom plus 30 days (V18 ValidityDays)")
    void u7_monthPassValidTo() {
        OffsetDateTime from = OffsetDateTime.parse("2026-11-02T08:00:00Z");

        assertThat(TicketLifecycleCalculator.computeValidTo(from, (short) 30)).isEqualTo(from.plusDays(30));
    }

    @Test
    @DisplayName("U8 pick chooses a still-usable ACTIVE candidate over a more recently purchased ISSUED one (Q5)")
    void u8_pickPrefersUsableActive() {
        TicketCandidate active = new TicketCandidate(UUID.randomUUID(), PassengerTicketStatus.ACTIVE, VALID_TO,
                OffsetDateTime.parse("2026-10-01T00:00:00Z"));
        TicketCandidate issued = new TicketCandidate(UUID.randomUUID(), PassengerTicketStatus.ISSUED, null,
                OffsetDateTime.parse("2026-11-02T00:00:00Z"));

        Optional<TicketCandidate> picked = TicketLifecycleCalculator.pick(List.of(active, issued), VALID_TO);

        assertThat(picked).contains(active);
    }

    @Test
    @DisplayName("U9 with no ACTIVE candidate, pick chooses the ISSUED one with the latest PurchasedAt (Q5)")
    void u9_pickLatestIssuedWhenNoActive() {
        TicketCandidate older = new TicketCandidate(UUID.randomUUID(), PassengerTicketStatus.ISSUED, null,
                OffsetDateTime.parse("2026-10-01T00:00:00Z"));
        TicketCandidate newer = new TicketCandidate(UUID.randomUUID(), PassengerTicketStatus.ISSUED, null,
                OffsetDateTime.parse("2026-11-02T00:00:00Z"));

        Optional<TicketCandidate> picked = TicketLifecycleCalculator.pick(List.of(older, newer), VALID_TO);

        assertThat(picked).contains(newer);
    }

    @Test
    @DisplayName("U10 pick of no candidates is empty, not an error (Q3)")
    void u10_pickOfEmptyListIsEmpty() {
        assertThat(TicketLifecycleCalculator.pick(List.of(), VALID_TO)).isEmpty();
    }

    @Test
    @DisplayName("U12 pick prefers a usable ISSUED candidate over an ACTIVE one already past its ValidTo (review F1)")
    void u12_pickPrefersUsableIssuedOverExpiredActive() {
        TicketCandidate expiredActive = new TicketCandidate(UUID.randomUUID(), PassengerTicketStatus.ACTIVE, VALID_TO,
                OffsetDateTime.parse("2026-10-01T00:00:00Z"));
        TicketCandidate usableIssued = new TicketCandidate(UUID.randomUUID(), PassengerTicketStatus.ISSUED, null,
                OffsetDateTime.parse("2026-11-02T00:00:00Z"));

        Optional<TicketCandidate> picked = TicketLifecycleCalculator.pick(List.of(expiredActive, usableIssued),
                VALID_TO.plusSeconds(1));

        assertThat(picked).contains(usableIssued);
    }

    @Test
    @DisplayName("U13 with only an ACTIVE candidate already past its ValidTo, pick still returns it so the caller can expire it (Q2 b)")
    void u13_pickFallsBackToExpiredActiveWhenNothingElseExists() {
        TicketCandidate expiredActive = new TicketCandidate(UUID.randomUUID(), PassengerTicketStatus.ACTIVE, VALID_TO,
                OffsetDateTime.parse("2026-10-01T00:00:00Z"));

        Optional<TicketCandidate> picked = TicketLifecycleCalculator.pick(List.of(expiredActive), VALID_TO.plusSeconds(1));

        assertThat(picked).contains(expiredActive);
    }
}
