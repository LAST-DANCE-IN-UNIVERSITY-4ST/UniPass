package vn.unipass.wallet;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;

/**
 * The wallet screen's numbers, on PostgreSQL. The balance is already net of a hold. The open-hold figure is only rides
 * still open. A hold and its release are one card. Source: docs/database/05-account-wallet.md §6 rule 1.
 */
class WalletStatementScenarioTest extends WalletScenarioSupport {

    private static final LocalDate RIDE_DAY = LocalDate.of(2026, 11, 7);

    @Test
    @DisplayName("a top-up answers with the amount posted and the new balance, and an open hold of zero")
    void topUpReturnsPostedAmountAndNewBalance() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));

        topUp(session, wallet.transitAccountId(), 50_000L).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.postedAmountVnd").value(50_000))
                .andExpect(jsonPath("$.data.balanceVnd").value(50_000))
                .andExpect(jsonPath("$.data.openHoldVnd").value(0));

        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        topUp(session, wallet.transitAccountId(), 20_000L).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.postedAmountVnd").value(20_000))
                .andExpect(jsonPath("$.data.balanceVnd").value(70_000))
                .andExpect(jsonPath("$.data.openHoldVnd").value(0));
    }

    @Test
    @DisplayName("the balance is already net of the open hold, and the hold is reported beside it, not subtracted again")
    void openHoldSitsBesideTheBalance() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "OPEN", false, "Tuyến buýt 07", "Cát Linh", null);
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L,
                LedgerSource.ofRide(rideId, RIDE_DAY));

        getBalance(session, wallet.transitAccountId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceVnd").value(88_000))
                .andExpect(jsonPath("$.data.openHoldVnd").value(12_000))
                .andExpect(jsonPath("$.data.postedAmountVnd").value(Matchers.nullValue()));
    }

    @Test
    @DisplayName("two open holds add up; a completed hold and a missed tap-out are not still open")
    void onlyOpenRidesCountAsHeld() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        UUID medium = fareMedium(wallet.transitAccountId());
        // One account may have only one active app card, and one medium may have only one open ride.
        UUID secondMedium = fareMedium(wallet.transitAccountId(), "CCCD_CHIP");
        long openA = insertRide(wallet.transitAccountId(), medium, "OPEN", false, "Tuyến A", "Điểm A", null);
        long openB = insertRide(wallet.transitAccountId(), secondMedium, "OPEN", false, "Tuyến B", "Điểm B", null);
        long finished = insertRide(wallet.transitAccountId(), medium, "COMPLETED", false, "Tuyến C", "Điểm C", "Điểm D");
        long missed = insertRide(wallet.transitAccountId(), medium, "EXIT_INFERRED", true, "Tuyến D", "Điểm E", null);
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, LedgerSource.ofRide(openA, RIDE_DAY));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 3_000L, LedgerSource.ofRide(openB, RIDE_DAY));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 7_000L, LedgerSource.ofRide(finished, RIDE_DAY));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 5_000L, LedgerSource.ofRide(missed, RIDE_DAY));

        getBalance(session, wallet.transitAccountId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceVnd").value(73_000))
                .andExpect(jsonPath("$.data.openHoldVnd").value(15_000));
    }

    @Test
    @DisplayName("a reversed open hold is no longer money waiting for tap-out")
    void reversedOpenHoldIsNotCounted() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "OPEN", false, "Tuyến buýt 07", "Cát Linh", null);
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        var hold = ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L,
                LedgerSource.ofRide(rideId, RIDE_DAY));
        ledger.reverseEntry(hold.ledgerEntryId(), "test reversal");

        getBalance(session, wallet.transitAccountId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceVnd").value(100_000))
                .andExpect(jsonPath("$.data.openHoldVnd").value(0));
    }

    @Test
    @DisplayName("the statement folds one ride into held, released and the part kept, and names the route and stops")
    void statementFoldsOneRide() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "COMPLETED", false, "Tuyến buýt 07", "Cát Linh", "Yên Nghĩa");
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, LedgerSource.ofRide(rideId, RIDE_DAY));
        clock.set(Instant.parse("2026-11-07T03:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, LedgerSource.ofRide(rideId, RIDE_DAY));

        getLedger(session, wallet.transitAccountId(), "page=0&size=10").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.items[0].cardKind").value("TRIP"))
                .andExpect(jsonPath("$.data.items[0].summaryCode").value("TRIP"))
                .andExpect(jsonPath("$.data.items[0].heldVnd").value(12_000))
                .andExpect(jsonPath("$.data.items[0].releasedVnd").value(4_500))
                .andExpect(jsonPath("$.data.items[0].paidVnd").value(7_500))
                .andExpect(jsonPath("$.data.items[0].balanceAfterVnd").value(92_500))
                .andExpect(jsonPath("$.data.items[0].routeName").value("Tuyến buýt 07"))
                .andExpect(jsonPath("$.data.items[0].boardingStopName").value("Cát Linh"))
                .andExpect(jsonPath("$.data.items[0].alightingStopName").value("Yên Nghĩa"))
                .andExpect(jsonPath("$.data.items[0].rideId").doesNotExist())
                .andExpect(jsonPath("$.data.items[1].entryType").value("TOPUP"))
                .andExpect(jsonPath("$.data.items[1].amountVnd").value(100_000))
                .andExpect(jsonPath("$.data.items[1].cardKind").value("LINE"));
    }

    @Test
    @DisplayName("a completed ride with no release line shows a refund of zero")
    void wholeHoldShowsZeroRefund() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "COMPLETED", false, "Tuyến buýt 07", "Cát Linh", "Yên Nghĩa");
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, LedgerSource.ofRide(rideId, RIDE_DAY));

        getLedger(session, wallet.transitAccountId(), "page=0&size=10").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].cardKind").value("TRIP"))
                .andExpect(jsonPath("$.data.items[0].heldVnd").value(12_000))
                .andExpect(jsonPath("$.data.items[0].releasedVnd").value(0))
                .andExpect(jsonPath("$.data.items[0].paidVnd").value(12_000));
    }

    @Test
    @DisplayName("a missed tap-out is a kept hold, not an open hold and not a refund")
    void missedAlightIsKept() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "EXIT_INFERRED", true, "Tuyến buýt 07", "Cát Linh", null);
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, LedgerSource.ofRide(rideId, RIDE_DAY));

        getBalance(session, wallet.transitAccountId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceVnd").value(88_000))
                .andExpect(jsonPath("$.data.openHoldVnd").value(0));
        getLedger(session, wallet.transitAccountId(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].cardKind").value("LINE"))
                .andExpect(jsonPath("$.data.items[0].summaryCode").value("HOLD_KEPT"))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(12_000));
    }

    @Test
    @DisplayName("filtering by entry type returns only that type, unfolded")
    void filterReturnsOneType() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "COMPLETED", false, "Tuyến buýt 07", "Cát Linh", "Yên Nghĩa");
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, LedgerSource.ofRide(rideId, RIDE_DAY));
        clock.set(Instant.parse("2026-11-07T03:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, LedgerSource.ofRide(rideId, RIDE_DAY));
        clock.set(Instant.parse("2026-11-07T04:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_CHARGE, LedgerDirection.DR, 8_595L, LedgerSource.ofRide(rideId, RIDE_DAY));

        getLedger(session, wallet.transitAccountId(), "entryType=FARE_HOLD").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].entryType").value("FARE_HOLD"))
                .andExpect(jsonPath("$.data.items[0].cardKind").value("LINE"))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(12_000))
                .andExpect(jsonPath("$.data.items[0].routeName").value("Tuyến buýt 07"));
        getLedger(session, wallet.transitAccountId(), "entryType=FARE_RELEASE").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].entryType").value("FARE_RELEASE"))
                .andExpect(jsonPath("$.data.items[0].summaryCode").value("RELEASE"))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(4_500));
        getLedger(session, wallet.transitAccountId(), "entryType=FARE_CHARGE").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].summaryCode").value("CHARGE"))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(8_595))
                .andExpect(jsonPath("$.data.items[0].boardingStopName").value("Cát Linh"));
        getLedger(session, wallet.transitAccountId(), "entryType=TOPUP").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].entryType").value("TOPUP"))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(100_000));
        getLedger(session, wallet.transitAccountId(), "entryType=TICKET_PURCHASE").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.items").isEmpty());
    }

    @Test
    @DisplayName("an unknown entry type is rejected")
    void unknownEntryTypeIsRejected() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);

        getLedger(session, wallet.transitAccountId(), "entryType=NOT_A_TYPE").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("the first page of one card is the whole ride, not the release half")
    void pageDoesNotSplitAPair() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "COMPLETED", false, "Tuyến buýt 07", "Cát Linh", "Yên Nghĩa");
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, LedgerSource.ofRide(rideId, RIDE_DAY));
        clock.set(Instant.parse("2026-11-07T03:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, LedgerSource.ofRide(rideId, RIDE_DAY));

        getLedger(session, wallet.transitAccountId(), "page=0&size=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].cardKind").value("TRIP"))
                .andExpect(jsonPath("$.data.items[0].heldVnd").value(12_000))
                .andExpect(jsonPath("$.data.items[0].releasedVnd").value(4_500));
    }

    @Test
    @DisplayName("a date window that contains only the release does not invent the hold from outside it")
    void dateWindowDoesNotPullAHoldFromOutside() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(session, wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "COMPLETED", false, "Tuyến buýt 07", "Cát Linh", "Yên Nghĩa");
        clock.set(Instant.parse("2026-11-02T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, LedgerSource.ofRide(rideId, RIDE_DAY));
        clock.set(Instant.parse("2026-11-03T03:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, LedgerSource.ofRide(rideId, RIDE_DAY));

        getLedger(session, wallet.transitAccountId(), "from=2026-11-03T00:00:00Z&to=2026-11-03T23:59:59Z")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].cardKind").value("LINE"))
                .andExpect(jsonPath("$.data.items[0].entryType").value("FARE_RELEASE"))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(4_500))
                .andExpect(jsonPath("$.data.items[0].heldVnd").value(Matchers.nullValue()));
    }

    // ----- UNI-80: statement chips and range checks (TEST.md T1-T9, PLAN G1-G2) -----

    // A wallet with one top-up, one folded trip (hold 12,000, release 4,500) and one adjustment.
    private Wallet walletWithTopUpTripAndAdjustment(Cookie[] sessionOut) throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        sessionOut[0] = loginAs(wallet);
        clock.set(Instant.parse("2026-11-07T01:00:00Z"));
        topUp(sessionOut[0], wallet.transitAccountId(), 100_000L).andExpect(status().isOk());
        long rideId = insertRide(wallet.transitAccountId(), "COMPLETED", false, "Tuyến buýt 07", "Cát Linh", "Yên Nghĩa");
        clock.set(Instant.parse("2026-11-07T02:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12_000L, LedgerSource.ofRide(rideId, RIDE_DAY));
        clock.set(Instant.parse("2026-11-07T03:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4_500L, LedgerSource.ofRide(rideId, RIDE_DAY));
        clock.set(Instant.parse("2026-11-07T04:00:00Z"));
        ledger.post(wallet.transitAccountId(), LedgerEntryType.ADJUSTMENT, LedgerDirection.CR, 3_000L,
                LedgerSource.ofRideAdjustment(UUID.randomUUID()));
        return wallet;
    }

    @Test
    @DisplayName("UNI-80 T1 a range that ends before it starts is a 400 and returns no data")
    void t1_rangeEndingBeforeItStartsIsRefused() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);

        getLedger(session, wallet.transitAccountId(), "from=2026-11-08T00:00:00Z&to=2026-11-07T00:00:00Z")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("UNI-80 T2 an unknown category is a 400")
    void t2_unknownCategoryIsRefused() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);

        getLedger(session, wallet.transitAccountId(), "category=BOGUS").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-80 T3 the TOPUP chip returns only the top-up line")
    void t3_topUpChip() throws Exception {
        Cookie[] session = new Cookie[1];
        Wallet wallet = walletWithTopUpTripAndAdjustment(session);

        getLedger(session[0], wallet.transitAccountId(), "category=TOPUP").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].entryType").value("TOPUP"))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(100_000));
    }

    @Test
    @DisplayName("UNI-80 T4 the SPEND chip returns the folded trip as one card, without the top-up or the adjustment")
    void t4_spendChipKeepsTheTripFolded() throws Exception {
        Cookie[] session = new Cookie[1];
        Wallet wallet = walletWithTopUpTripAndAdjustment(session);

        getLedger(session[0], wallet.transitAccountId(), "category=SPEND").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].cardKind").value("TRIP"))
                .andExpect(jsonPath("$.data.items[0].heldVnd").value(12_000))
                .andExpect(jsonPath("$.data.items[0].releasedVnd").value(4_500));
    }

    @Test
    @DisplayName("UNI-80 T5 with no chip every line shows, the adjustment included, and the trip stays one card")
    void t5_noChipShowsEverything() throws Exception {
        Cookie[] session = new Cookie[1];
        Wallet wallet = walletWithTopUpTripAndAdjustment(session);

        getLedger(session[0], wallet.transitAccountId(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3));
    }

    @Test
    @DisplayName("UNI-80 T6 a chip with no matching line answers an empty page, not null")
    void t6_emptyChip() throws Exception {
        Cookie[] session = new Cookie[1];
        Wallet wallet = walletWithTopUpTripAndAdjustment(session);

        getLedger(session[0], wallet.transitAccountId(), "category=REFUND").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.totalPages").value(0));
    }

    @Test
    @DisplayName("UNI-80 T7 a negative page, a zero size and a huge size fall back to page 0, size 20 and size 100")
    void t7_pagingIsClamped() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);

        getLedger(session, wallet.transitAccountId(), "page=-1&size=0").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20));
        getLedger(session, wallet.transitAccountId(), "size=1000").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(100));
    }

    @Test
    @DisplayName("UNI-80 T8 a page past the end answers an empty page with the true total")
    void t8_pagePastTheEnd() throws Exception {
        Cookie[] session = new Cookie[1];
        Wallet wallet = walletWithTopUpTripAndAdjustment(session);

        getLedger(session[0], wallet.transitAccountId(), "page=5&size=10").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(3));
    }

    @Test
    @DisplayName("UNI-80 T9 another passenger gets 403 and a wallet that does not exist gets 404")
    void t9_ownershipAndMissingWallet() throws Exception {
        Wallet owner = newWallet("ACTIVE");
        Wallet other = newWallet("ACTIVE");

        getLedger(loginAs(other), owner.transitAccountId(), "category=TOPUP").andExpect(status().isForbidden());
        getLedger(loginAs(owner), UUID.randomUUID(), "category=TOPUP").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("UNI-80 T31 the balance names the top-up channel; the test config has the direct demo switch on and no gateway")
    void t31_balanceNamesTheTopUpChannel() throws Exception {
        Wallet wallet = newWallet("ACTIVE");
        Cookie session = loginAs(wallet);
        topUp(session, wallet.transitAccountId(), 50_000L).andExpect(status().isOk());

        getBalance(session, wallet.transitAccountId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.topUpChannel").value("DIRECT_DEMO"));
    }

    private long insertRide(UUID transitAccountId, String status, boolean exitInferred, String routeName, String originName,
            String destinationName) {
        return insertRide(transitAccountId, fareMedium(transitAccountId), status, exitInferred, routeName, originName, destinationName);
    }

    private UUID fareMedium(UUID transitAccountId) {
        return fareMedium(transitAccountId, "APP_QR");
    }

    private UUID fareMedium(UUID transitAccountId, String mediumType) {
        UUID fareMediumId = UUID.randomUUID();
        admin().update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, "
                        + "CreatedBy, UpdatedBy) values (?, ?, ?, decode(?, 'hex'), 'ACTIVE', now(), ?, ?)",
                fareMediumId, transitAccountId, mediumType, UUID.randomUUID().toString().replace("-", ""), SYSTEM_ID, SYSTEM_ID);
        return fareMediumId;
    }

    private long insertRide(UUID transitAccountId, UUID fareMediumId, String status, boolean exitInferred, String routeName,
            String originName, String destinationName) {
        JdbcTemplate db = admin();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        int organizationId = db.queryForObject(
                "insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, "
                        + "CreatedBy, UpdatedBy) values (?, 'Test operator', 'BUS_OPERATOR', true, true, ?, ?) returning OrganizationId",
                Integer.class, "ORG-" + suffix, SYSTEM_ID, SYSTEM_ID);
        int routeId = db.queryForObject(
                "insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 1, 'BUS_CITY', false, current_date, 'ACTIVE', ?, ?) returning RouteId",
                Integer.class, "RT-" + suffix, routeName, SYSTEM_ID, SYSTEM_ID);
        int originStopId = insertStop(db, "OS-" + suffix, originName);
        Integer destinationStopId = destinationName == null ? null : insertStop(db, "DS-" + suffix, destinationName);
        String distanceSource = exitInferred ? "TERMINAL_DEFAULT" : null;
        return db.queryForObject(
                "insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, CoverageType, RouteId, OrganizationId, "
                        + "ModeId, OriginStopId, DestinationStopId, BoardedAt, AlightedAt, ExitInferred, DistanceSource, "
                        + "PaymentClass, Status, FareStatus, MatchingVersion) "
                        + "values (?, ?, ?, 'STORED_VALUE', ?, ?, 1, ?, ?, ?, ?, ?, ?, 'ELECTRONIC', ?, 'CHARGED', 1) returning RideId",
                Long.class, RIDE_DAY, fareMediumId, transitAccountId, routeId, organizationId, originStopId, destinationStopId,
                OffsetDateTime.parse("2026-11-07T01:00:00Z"), destinationName == null ? null : OffsetDateTime.parse("2026-11-07T01:20:00Z"),
                exitInferred, distanceSource, status);
    }

    private int insertStop(JdbcTemplate db, String code, String name) {
        return db.queryForObject(
                "insert into tblStop (StopCode, StopName, StopKind, Latitude, Longitude, ZoneCode, Status, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 'BUS_STOP', 21.0, 105.8, 'RING1', 'ACTIVE', ?, ?) returning StopId",
                Integer.class, code, name, SYSTEM_ID, SYSTEM_ID);
    }
}
