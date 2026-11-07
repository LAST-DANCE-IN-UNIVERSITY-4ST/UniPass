package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.domain.ride.RidePlace;
import vn.unipass.dto.response.wallet.LedgerEntryResponse;
import vn.unipass.enums.LedgerCardKind;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.LedgerSummaryCode;
import vn.unipass.enums.RideStatus;
import vn.unipass.mapper.LedgerEntryMapper;

/**
 * Passenger statement cards. Oracle: a bus hold is already taken from the balance; the card shows the stored hold, the
 * stored release, and the part kept (hold minus release). A missed tap-out keeps the hold. Source:
 * docs/database/05-account-wallet.md §6 rule 1.
 */
class WalletStatementComposerTest {

    private static final LocalDate RIDE_DAY = LocalDate.of(2026, 11, 7);
    private static final long RIDE_ID = 70L;
    private static final LedgerEntryMapper MAPPER = Mappers.getMapper(LedgerEntryMapper.class);

    @Test
    @DisplayName("a hold and its release on one ride become one card: held, released, and the part kept")
    void foldsHoldAndReleaseIntoOneCard() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord release = rideLine(2L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, 92_500L, at(2), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(release, hold), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), true);

        assertThat(cards).hasSize(1);
        LedgerEntryResponse card = cards.get(0);
        assertThat(card.getCardKind()).isEqualTo(LedgerCardKind.TRIP);
        assertThat(card.getSummaryCode()).isEqualTo(LedgerSummaryCode.TRIP);
        assertThat(card.getHeldVnd()).isEqualTo(12_000L);
        assertThat(card.getReleasedVnd()).isEqualTo(4_500L);
        // Part kept = stored hold 12_000 minus stored release 4_500. Source: 05-account-wallet.md §6 rule 1.
        assertThat(card.getPaidVnd()).isEqualTo(7_500L);
        assertThat(card.getBalanceAfterVnd()).isEqualTo(92_500L);
        assertThat(card.getLedgerEntryId()).isEqualTo(2L);
        assertThat(card.getRouteName()).isEqualTo("Tuyến buýt 07");
        assertThat(card.getBoardingStopName()).isEqualTo("Cát Linh");
        assertThat(card.getAlightingStopName()).isEqualTo("Yên Nghĩa");
    }

    @Test
    @DisplayName("a newer top-up stays its own line in front of the folded ride")
    void topUpStaysASeparateLineAheadOfTheRide() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord release = rideLine(2L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, 92_500L, at(2), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord topUp = paymentLine(3L, LedgerEntryType.TOPUP, LedgerDirection.CR, 20_000L, 112_500L, at(3));

        List<LedgerEntryResponse> cards = present(List.of(topUp, release, hold), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), true);

        assertThat(cards).hasSize(2);
        assertThat(cards.get(0).getEntryType()).isEqualTo(LedgerEntryType.TOPUP);
        assertThat(cards.get(0).getCardKind()).isEqualTo(LedgerCardKind.LINE);
        assertThat(cards.get(0).getSummaryCode()).isNull();
        assertThat(cards.get(0).getAmountVnd()).isEqualTo(20_000L);
        assertThat(cards.get(1).getCardKind()).isEqualTo(LedgerCardKind.TRIP);
        assertThat(cards.get(1).getPaidVnd()).isEqualTo(7_500L);
    }

    @Test
    @DisplayName("two rides are not folded together")
    void doesNotFoldDifferentRides() {
        LedgerEntryRecord first = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), 70L, RIDE_DAY);
        LedgerEntryRecord second = rideLine(2L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 3_000L, 85_000L, at(2), 71L, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(second, first), List.of(
                place(70L, RideStatus.OPEN, null),
                place(71L, RIDE_DAY, RideStatus.OPEN, "Tuyến buýt 08", "Giáp Bát", null)), true);

        assertThat(cards).hasSize(2);
        assertThat(cards).allMatch(card -> card.getCardKind() == LedgerCardKind.LINE);
        assertThat(cards.get(0).getAmountVnd()).isEqualTo(3_000L);
        assertThat(cards.get(0).getRouteName()).isEqualTo("Tuyến buýt 08");
        assertThat(cards.get(1).getAmountVnd()).isEqualTo(12_000L);
        assertThat(cards.get(1).getRouteName()).isEqualTo("Tuyến buýt 07");
    }

    @Test
    @DisplayName("the same ride id on another business date is a different ride")
    void sameRideIdOnAnotherDayStaysSeparate() {
        LocalDate otherDay = LocalDate.of(2026, 11, 8);
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord other = rideLine(2L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, 92_500L, at(2), RIDE_ID, otherDay);

        List<LedgerEntryResponse> cards = present(List.of(other, hold), List.of(place(RideStatus.OPEN, null)), true);

        assertThat(cards).hasSize(2);
        assertThat(cards.get(0).getSummaryCode()).isEqualTo(LedgerSummaryCode.RELEASE);
        assertThat(cards.get(1).getSummaryCode()).isEqualTo(LedgerSummaryCode.HOLD_OPEN);
    }

    @Test
    @DisplayName("an open ride with only a hold stays one line and says the surplus comes back on tap-out")
    void openHoldStaysALine() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(hold), List.of(place(RideStatus.OPEN, null)), true);

        assertThat(cards).hasSize(1);
        LedgerEntryResponse card = cards.get(0);
        assertThat(card.getCardKind()).isEqualTo(LedgerCardKind.LINE);
        assertThat(card.getSummaryCode()).isEqualTo(LedgerSummaryCode.HOLD_OPEN);
        assertThat(card.getAmountVnd()).isEqualTo(12_000L);
        assertThat(card.getHeldVnd()).isNull();
        assertThat(card.getPaidVnd()).isNull();
        assertThat(card.getRouteName()).isEqualTo("Tuyến buýt 07");
        assertThat(card.getBoardingStopName()).isEqualTo("Cát Linh");
        assertThat(card.getAlightingStopName()).isNull();
    }

    @Test
    @DisplayName("a missed tap-out keeps the hold: no refund card, and the sentence says nothing is returned")
    void missedAlightKeepsTheHold() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(hold), List.of(place(RideStatus.EXIT_INFERRED, null)), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getCardKind()).isEqualTo(LedgerCardKind.LINE);
        assertThat(cards.get(0).getSummaryCode()).isEqualTo(LedgerSummaryCode.HOLD_KEPT);
        assertThat(cards.get(0).getReleasedVnd()).isNull();
        assertThat(cards.get(0).getAmountVnd()).isEqualTo(12_000L);
    }

    @Test
    @DisplayName("a completed ride that used the whole hold shows a refund of zero and paid equal to the hold")
    void completedRideWithNoReleaseLineShowsZeroRefund() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(hold), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getCardKind()).isEqualTo(LedgerCardKind.TRIP);
        assertThat(cards.get(0).getSummaryCode()).isEqualTo(LedgerSummaryCode.TRIP);
        assertThat(cards.get(0).getHeldVnd()).isEqualTo(12_000L);
        assertThat(cards.get(0).getReleasedVnd()).isEqualTo(0L);
        assertThat(cards.get(0).getPaidVnd()).isEqualTo(12_000L);
        assertThat(cards.get(0).getAlightingStopName()).isEqualTo("Yên Nghĩa");
    }

    @Test
    @DisplayName("a cancelled ride is not treated as a finished trip that refunded zero")
    void cancelledRideStaysAHoldLine() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(hold), List.of(place(RideStatus.CANCELLED, null)), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getCardKind()).isEqualTo(LedgerCardKind.LINE);
        assertThat(cards.get(0).getSummaryCode()).isEqualTo(LedgerSummaryCode.HOLD_OPEN);
        assertThat(cards.get(0).getPaidVnd()).isNull();
    }

    @Test
    @DisplayName("when the stored release equals the stored hold, the part kept is zero")
    void equalHoldAndReleaseKeepsZero() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 8_000L, 92_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord release = rideLine(2L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 8_000L, 100_000L, at(2), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(release, hold), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getHeldVnd()).isEqualTo(8_000L);
        assertThat(cards.get(0).getReleasedVnd()).isEqualTo(8_000L);
        assertThat(cards.get(0).getPaidVnd()).isEqualTo(0L);
    }

    @Test
    @DisplayName("a release larger than the hold does not show a negative fare")
    void releaseAboveHoldDoesNotShowANegativeFare() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 1_000L, 99_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord release = rideLine(2L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 1_500L, 100_500L, at(2), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(release, hold), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getHeldVnd()).isEqualTo(1_000L);
        assertThat(cards.get(0).getReleasedVnd()).isEqualTo(1_500L);
        assertThat(cards.get(0).getPaidVnd()).isNull();
    }

    @Test
    @DisplayName("asking for one entry type does not fold the pair, so each rule can be read on its own")
    void typeFilterDoesNotFold() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord release = rideLine(2L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, 92_500L, at(2), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(release, hold), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), false);

        assertThat(cards).hasSize(2);
        assertThat(cards.get(0).getCardKind()).isEqualTo(LedgerCardKind.LINE);
        assertThat(cards.get(0).getSummaryCode()).isEqualTo(LedgerSummaryCode.RELEASE);
        assertThat(cards.get(0).getAmountVnd()).isEqualTo(4_500L);
        assertThat(cards.get(1).getSummaryCode()).isEqualTo(LedgerSummaryCode.HOLD_OPEN);
        assertThat(cards.get(1).getAmountVnd()).isEqualTo(12_000L);
    }

    @Test
    @DisplayName("a release whose hold is outside the list stays a release line and does not invent a hold")
    void releaseWithoutHoldStaysAReleaseLine() {
        LedgerEntryRecord release = rideLine(2L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, 92_500L, at(2), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(release), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getCardKind()).isEqualTo(LedgerCardKind.LINE);
        assertThat(cards.get(0).getSummaryCode()).isEqualTo(LedgerSummaryCode.RELEASE);
        assertThat(cards.get(0).getHeldVnd()).isNull();
        assertThat(cards.get(0).getPaidVnd()).isNull();
        assertThat(cards.get(0).getRouteName()).isEqualTo("Tuyến buýt 07");
    }

    @Test
    @DisplayName("a metro charge stays one line and names the route, even on a ride that also has a hold")
    void chargeIsNotSwallowedByAHold() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord charge = rideLine(3L, LedgerEntryType.FARE_CHARGE, LedgerDirection.DR, 8_595L, 79_405L, at(3), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(charge, hold), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), true);

        assertThat(cards).hasSize(2);
        assertThat(cards.get(0).getEntryType()).isEqualTo(LedgerEntryType.FARE_CHARGE);
        assertThat(cards.get(0).getCardKind()).isEqualTo(LedgerCardKind.LINE);
        assertThat(cards.get(0).getSummaryCode()).isEqualTo(LedgerSummaryCode.CHARGE);
        assertThat(cards.get(0).getAmountVnd()).isEqualTo(8_595L);
        assertThat(cards.get(0).getRouteName()).isEqualTo("Tuyến buýt 07");
        assertThat(cards.get(1).getCardKind()).isEqualTo(LedgerCardKind.TRIP);
    }

    @Test
    @DisplayName("a period-ticket purchase says later rides do not debit the wallet, and has no route")
    void ticketPurchaseHasItsOwnSentence() {
        LedgerEntryRecord purchase = paymentLine(4L, LedgerEntryType.TICKET_PURCHASE, LedgerDirection.DR, 150_000L, 50_000L, at(4));

        List<LedgerEntryResponse> cards = present(List.of(purchase), List.of(), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getSummaryCode()).isEqualTo(LedgerSummaryCode.TICKET);
        assertThat(cards.get(0).getRouteName()).isNull();
        assertThat(cards.get(0).getBoardingStopName()).isNull();
        assertThat(cards.get(0).getAmountVnd()).isEqualTo(150_000L);
    }

    @Test
    @DisplayName("a pair with no stored place still folds, and leaves the stop names empty")
    void pairWithoutAPlaceStillFolds() {
        LedgerEntryRecord hold = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord release = rideLine(2L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, 92_500L, at(2), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(release, hold), List.of(), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getPaidVnd()).isEqualTo(7_500L);
        assertThat(cards.get(0).getRouteName()).isNull();
        assertThat(cards.get(0).getBoardingStopName()).isNull();
        assertThat(cards.get(0).getAlightingStopName()).isNull();
    }

    @Test
    @DisplayName("when two holds exist for one ride, the card uses the newer hold")
    void newerHoldWinsWhenTwoHoldsExist() {
        LedgerEntryRecord older = rideLine(1L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 9_000L, 91_000L, at(1), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord newer = rideLine(2L, LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, 88_000L, at(2), RIDE_ID, RIDE_DAY);
        LedgerEntryRecord release = rideLine(3L, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, 92_500L, at(3), RIDE_ID, RIDE_DAY);

        List<LedgerEntryResponse> cards = present(List.of(release, newer, older), List.of(place(RideStatus.COMPLETED, "Yên Nghĩa")), true);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).getHeldVnd()).isEqualTo(12_000L);
        assertThat(cards.get(0).getReleasedVnd()).isEqualTo(4_500L);
        assertThat(cards.get(0).getPaidVnd()).isEqualTo(7_500L);
    }

    @Test
    @DisplayName("an empty statement stays empty")
    void emptyStatementStaysEmpty() {
        assertThat(present(List.of(), List.of(), true)).isEmpty();
    }

    private static List<LedgerEntryResponse> present(List<LedgerEntryRecord> lines, List<RidePlace> places, boolean groupFarePairs) {
        return WalletStatementComposer.present(lines, places, MAPPER, groupFarePairs);
    }

    private static RidePlace place(RideStatus status, String alightingStopName) {
        return place(RIDE_ID, RIDE_DAY, status, "Tuyến buýt 07", "Cát Linh", alightingStopName);
    }

    private static RidePlace place(long rideId, RideStatus status, String alightingStopName) {
        return place(rideId, RIDE_DAY, status, "Tuyến buýt 07", "Cát Linh", alightingStopName);
    }

    private static RidePlace place(long rideId, LocalDate day, RideStatus status, String routeName, String boardingStopName,
            String alightingStopName) {
        return new RidePlace(rideId, day, status, routeName, boardingStopName, alightingStopName);
    }

    private static OffsetDateTime at(int hour) {
        return OffsetDateTime.parse("2026-11-07T0" + hour + ":00:00Z");
    }

    private static LedgerEntryRecord rideLine(long id, LedgerEntryType type, LedgerDirection direction, long amountVnd,
            long balanceAfterVnd, OffsetDateTime postedAt, long rideId, LocalDate rideDay) {
        return new LedgerEntryRecord(id, rideDay, postedAt, UUID.randomUUID(), type, direction, amountVnd, balanceAfterVnd,
                LedgerSource.ofRide(rideId, rideDay), null, null);
    }

    private static LedgerEntryRecord paymentLine(long id, LedgerEntryType type, LedgerDirection direction, long amountVnd,
            long balanceAfterVnd, OffsetDateTime postedAt) {
        return new LedgerEntryRecord(id, RIDE_DAY, postedAt, UUID.randomUUID(), type, direction, amountVnd, balanceAfterVnd,
                LedgerSource.ofPayment(UUID.randomUUID()), null, null);
    }
}
