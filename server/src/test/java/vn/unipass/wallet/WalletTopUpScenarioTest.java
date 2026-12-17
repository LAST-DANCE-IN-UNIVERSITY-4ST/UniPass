package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.domain.ledger.BalanceCheckResult;
import vn.unipass.exception.ErrorCode;

/** UNI-26 TEST.md T1 to T6, T9 to T18: the top-up and balance endpoints on a real PostgreSQL. */
class WalletTopUpScenarioTest extends WalletScenarioSupport {

    // Long.MAX_VALUE (9223372036854775807) minus 50, as TEST.md T6 states.
    private static final long NEAR_LONG_MAX = 9223372036854775757L;

    @Test
    @DisplayName("UNI-26 T1 owner tops up 100,000 VND: one TOPUP CR line, balance and pointer updated (1.1, 1.2)")
    void t1_topUpWritesLedgerLineAndBalance() throws Exception {
        Wallet a = newWallet("ACTIVE");

        var response = topUp(loginAs(a), a.transitAccountId(), 100000)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceVnd").value(100000));
        long ledgerEntryId = body(response).at("/data/ledgerEntryId").asLong();

        List<Map<String, Object>> lines = ledgerRows(a.transitAccountId());
        assertThat(lines).hasSize(1);
        assertThat(lines.get(0))
                .containsEntry("ledgerentryid", ledgerEntryId)
                .containsEntry("entrytype", "TOPUP")
                .containsEntry("direction", "CR")
                .containsEntry("amountvnd", 100000L)
                .containsEntry("balanceaftervnd", 100000L);
        assertThat(lines.get(0).get("paymentid")).isNotNull();
        Map<String, Object> balance = admin().queryForMap("select * from tblAccountBalance where TransitAccountId = ?", a.transitAccountId());
        assertThat(balance).containsEntry("balancevnd", 100000L).containsEntry("lastledgerentryid", ledgerEntryId);
        // The row is created with RowVersion 1 and the top-up raises it.
        assertThat((Integer) balance.get("rowversion")).isGreaterThan(1);
    }

    @Test
    @DisplayName("UNI-26 T2 each top-up writes a succeeded WALLET_TOPUP payment linked to its ledger line (1.3, Q1 a, Q8 a)")
    void t2_topUpWritesPaymentLine() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Instant paidAt = clock.instant();

        // UNI-72 Q8: the Idempotency-Key now lives in tblIdempotencyKey, not on the payment row, so providerTxnId
        // is always null regardless of the key sent — it is no longer the place that tracks a retry.
        topUp(loginAs(a), a.transitAccountId(), topUpBody(100000), "abc-123").andExpect(status().isOk());

        Map<String, Object> keyed = paymentRows(a.transitAccountId()).get(0);
        Map<String, Object> line = ledgerRows(a.transitAccountId()).get(0);
        assertThat(keyed)
                .containsEntry("purpose", "WALLET_TOPUP")
                .containsEntry("method", "PAYMENT_GATEWAY")
                .containsEntry("direction", "IN")
                .containsEntry("status", "SUCCEEDED")
                .containsEntry("amountvnd", 100000L)
                .containsEntry("transitaccountid", a.transitAccountId())
                .containsEntry("createdby", a.userId())
                .containsEntry("updatedby", a.userId())
                .containsEntry("ledgerentryid", line.get("ledgerentryid"))
                .containsEntry("ledgerbusinessdate", line.get("businessdate"));
        assertThat(keyed.get("providertxnid")).isNull();
        assertThat(keyed.get("providercode")).isNull();
        assertThat(((Timestamp) keyed.get("paidat")).toInstant()).isEqualTo(paidAt);
        assertThat(line.get("paymentid")).isEqualTo(keyed.get("paymentid"));
    }

    @Test
    @DisplayName("UNI-26 T3 three top-ups of 50,000, 30,000 and 20,000: running balances 50,000, 80,000, 100,000 and the ledger matches (1.2)")
    void t3_runningBalanceMatchesLedger() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        topUp(session, a.transitAccountId(), 50000).andExpect(status().isOk());
        topUp(session, a.transitAccountId(), 30000).andExpect(status().isOk());
        topUp(session, a.transitAccountId(), 20000).andExpect(status().isOk());

        assertThat(ledgerRows(a.transitAccountId())).extracting(row -> row.get("balanceaftervnd")).containsExactly(50000L, 80000L, 100000L);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(100000L);
        BalanceCheckResult check = ledger.checkBalance(a.transitAccountId());
        assertThat(check.ledgerSumVnd()).isEqualTo(100000L);
        assertThat(check.matches()).isTrue();
        assertThat(check.differenceVnd()).isZero();
    }

    @Test
    @DisplayName("UNI-26 T4 four simultaneous top-ups of 10,000 VND: no top-up is lost and the ledger matches (1.2)")
    void t4_simultaneousTopUpsLoseNothing() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        List<Integer> statuses = inParallel(4, () -> topUp(session, a.transitAccountId(), 10000).andReturn().getResponse().getStatus());

        assertThat(statuses).containsOnly(200);
        List<Map<String, Object>> lines = ledgerRows(a.transitAccountId());
        assertThat(lines).hasSize(4);
        assertThat(lines).extracting(row -> row.get("balanceaftervnd")).containsExactly(10000L, 20000L, 30000L, 40000L);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(40000L);
        assertThat(ledger.checkBalance(a.transitAccountId()).matches()).isTrue();
    }

    @ParameterizedTest(name = "T5 body {0}")
    @ValueSource(strings = {
            "{\"amountVnd\": 0}",
            "{\"amountVnd\": -1000}",
            "{}",
            "{\"amountVnd\": 100.5}",
            "{\"amountVnd\": 100.0}",
            "{\"amountVnd\": \"abc\"}"})
    @DisplayName("UNI-26 T5 an amount that is not a positive VND integer is refused with 400 and writes nothing (1.4)")
    void t5_invalidAmountRefused(String json) throws Exception {
        Wallet a = newWallet("ACTIVE");

        topUp(loginAs(a), a.transitAccountId(), json).andExpect(status().isBadRequest());

        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
        assertThat(paymentRows(a.transitAccountId())).isEmpty();
        assertThat(storedBalance(a.transitAccountId())).isNull();
    }

    @Test
    @DisplayName("UNI-26 T6 a top-up that would pass the largest long is refused with 400 and changes nothing (1.4, D2)")
    void t6_overflowRefused() throws Exception {
        Wallet a = newWallet("ACTIVE");
        setBalance(a.transitAccountId(), NEAR_LONG_MAX, 0);

        topUp(loginAs(a), a.transitAccountId(), 10000)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        assertThat(storedBalance(a.transitAccountId())).isEqualTo(NEAR_LONG_MAX);
        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
        assertThat(paymentRows(a.transitAccountId())).isEmpty();
    }

    @Test
    @DisplayName("UNI-26 T9 a passenger who does not own the wallet cannot top it up: 403 and nothing written (1.7, Q2 a)")
    void t9_nonOwnerCannotTopUp() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");
        setBalance(a.transitAccountId(), 0, 0);

        topUp(loginAs(b), a.transitAccountId(), 100000)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));

        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
        assertThat(paymentRows(a.transitAccountId())).isEmpty();
        assertThat(storedBalance(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-26 T33 the owner of the wallet whose PASSENGER role is missing cannot top up (403) but can still read the balance (1.7, D6)")
    void t33_topUpNeedsThePermission() throws Exception {
        Wallet a = newWallet("ACTIVE", false);
        setBalance(a.transitAccountId(), 0, 0);
        Cookie session = loginAs(a);

        topUp(session, a.transitAccountId(), 100000)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
        getBalance(session, a.transitAccountId()).andExpect(status().isOk()).andExpect(jsonPath("$.data.balanceVnd").value(0));

        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
        assertThat(paymentRows(a.transitAccountId())).isEmpty();
        assertThat(storedBalance(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-26 T10 the owner reads the balance, a non-owner gets 403 (1.7, Q10)")
    void t10_balanceOnlyForOwner() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");
        topUp(loginAs(a), a.transitAccountId(), 100000).andExpect(status().isOk());

        var owner = getBalance(loginAs(a), a.transitAccountId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceVnd").value(100000));
        assertThat(body(owner).at("/data/ledgerEntryId").isNull() || body(owner).at("/data/ledgerEntryId").isMissingNode()).isTrue();
        getBalance(loginAs(b), a.transitAccountId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
    }

    @Test
    @DisplayName("UNI-26 T11 a transit account that does not exist: 404 WALLET_NOT_FOUND for top-up and balance (Q7 a, D1)")
    void t11_unknownAccount() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        UUID unknown = UUID.randomUUID();

        topUp(session, unknown, 100000)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_NOT_FOUND.getMessage()));
        getBalance(session, unknown)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_NOT_FOUND.getMessage()));

        assertThat(paymentRows(unknown)).isEmpty();
        assertThat(ledgerRows(unknown)).isEmpty();
        assertThat(storedBalance(unknown)).isNull();
    }

    @ParameterizedTest(name = "T12 wallet {0}")
    @ValueSource(strings = {"SUSPENDED", "CLOSED"})
    @DisplayName("UNI-26 T12 a wallet that is not ACTIVE cannot be topped up: 422 WALLET_NOT_ACTIVE (Q7 a)")
    void t12_inactiveWalletRefused(String accountStatus) throws Exception {
        Wallet a = newWallet(accountStatus);

        topUp(loginAs(a), a.transitAccountId(), 100000)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_NOT_ACTIVE.getMessage()));

        assertThat(paymentRows(a.transitAccountId())).isEmpty();
        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
    }

    @Test
    @DisplayName("UNI-26 T13 the first top-up creates the balance row with 0 overdraft limit (Q7 a)")
    void t13_firstTopUpCreatesBalanceRow() throws Exception {
        Wallet a = newWallet("ACTIVE");
        assertThat(storedBalance(a.transitAccountId())).isNull();
        getBalance(loginAs(a), a.transitAccountId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceVnd").value(0));

        topUp(loginAs(a), a.transitAccountId(), 100000).andExpect(status().isOk());

        Map<String, Object> balance = admin().queryForMap("select * from tblAccountBalance where TransitAccountId = ?", a.transitAccountId());
        assertThat(balance).containsEntry("balancevnd", 100000L).containsEntry("overdraftlimitvnd", 0L);
    }

    @Test
    @DisplayName("UNI-26 T14 without a login both endpoints answer 401 and write nothing (1.7)")
    void t14_unauthenticated() throws Exception {
        Wallet a = newWallet("ACTIVE");

        topUp(null, a.transitAccountId(), 100000).andExpect(status().isUnauthorized());
        getBalance(null, a.transitAccountId()).andExpect(status().isUnauthorized());

        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
        assertThat(paymentRows(a.transitAccountId())).isEmpty();
    }

    @Test
    @DisplayName("UNI-72 Q8 the same Idempotency-Key and amount twice replays the first result: one line, 10,000 VND, not 20,000")
    void t15_sameKeyReplaysInsteadOfDoubling() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        String json = topUpBody(10000);

        var first = topUp(session, a.transitAccountId(), json, "same-key").andExpect(status().isOk());
        var second = topUp(session, a.transitAccountId(), json, "same-key").andExpect(status().isOk());

        // The receipt mail fields are added by the controller to the first answer only: a replay returns the stored money result and
        // sends no second mail (TopUpReceiptMailer), so they are not part of "the same result".
        assertThat(withoutReceiptMailFields(body(first))).isEqualTo(withoutReceiptMailFields(body(second)));
        assertThat(ledgerRows(a.transitAccountId())).hasSize(1);
        assertThat(paymentRows(a.transitAccountId())).hasSize(1);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(10000L);
    }

    @Test
    @DisplayName("UNI-72 Q8 the same Idempotency-Key with a different amount is refused as a conflict, not replayed or added")
    void t15b_sameKeyDifferentAmountConflicts() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        topUp(session, a.transitAccountId(), topUpBody(10000), "same-key").andExpect(status().isOk());
        topUp(session, a.transitAccountId(), topUpBody(20000), "same-key")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.IDEMPOTENCY_CONFLICT.getMessage()));

        assertThat(ledgerRows(a.transitAccountId())).hasSize(1);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(10000L);
    }

    @Test
    @DisplayName("UNI-72 Q8 an Idempotency-Key of 71 characters is refused with 400, 70 characters is accepted (IdempotencyKeys.CLIENT_KEY_MAX)")
    void t16_keyLengthLimit() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        topUp(session, a.transitAccountId(), topUpBody(10000), "k".repeat(71)).andExpect(status().isBadRequest());
        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
        topUp(session, a.transitAccountId(), topUpBody(10000), "k".repeat(70)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("UNI-72 Q8 a blank or missing Idempotency-Key is refused with 400 and writes nothing")
    void t16b_blankKeyRefused() throws Exception {
        Wallet a = newWallet("ACTIVE");

        topUp(loginAs(a), a.transitAccountId(), topUpBody(10000), "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.IDEMPOTENCY_KEY_INVALID.getMessage()));
        topUp(loginAs(a), a.transitAccountId(), topUpBody(10000), null)
                .andExpect(status().isBadRequest());

        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
    }

    @Test
    @DisplayName("UNI-26 T17 PostedAt is the clock time and BusinessDate the Vietnam date: 17:30Z is 28/10, 16:59Z is 27/10 (Q9)")
    void t17_businessDateInVietnam() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        clock.set(Instant.parse("2026-10-27T17:30:00Z"));
        topUp(session, a.transitAccountId(), 100000).andExpect(status().isOk());
        clock.set(Instant.parse("2026-10-27T16:59:00Z"));
        topUp(session, a.transitAccountId(), 100000).andExpect(status().isOk());

        List<Map<String, Object>> lines = ledgerRows(a.transitAccountId());
        assertThat(((Timestamp) lines.get(0).get("postedat")).toInstant()).isEqualTo(Instant.parse("2026-10-27T17:30:00Z"));
        assertThat(((Date) lines.get(0).get("businessdate")).toLocalDate()).isEqualTo(LocalDate.of(2026, 10, 28));
        assertThat(((Date) lines.get(1).get("businessdate")).toLocalDate()).isEqualTo(LocalDate.of(2026, 10, 27));
    }

    @Test
    @DisplayName("UNI-75 Q10 top-up is bounded 10,000 to 20,000,000 VND and must be a multiple of 1,000, superseding UNI-26 T18's old 'no limit'")
    void t18_amountIsBoundedAndMustBeAMultipleOf1000() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);

        topUp(session, a.transitAccountId(), 9000).andExpect(status().isBadRequest());
        topUp(session, a.transitAccountId(), 10500).andExpect(status().isBadRequest());
        topUp(session, a.transitAccountId(), 20000001).andExpect(status().isBadRequest());
        assertThat(storedBalance(a.transitAccountId())).isNull();

        topUp(session, a.transitAccountId(), 10000).andExpect(status().isOk());
        topUp(session, a.transitAccountId(), 20000000).andExpect(status().isOk());

        assertThat(storedBalance(a.transitAccountId())).isEqualTo(20010000L);
    }

    // The top-up answer without the three fields about the receipt mail.
    private static com.fasterxml.jackson.databind.JsonNode withoutReceiptMailFields(com.fasterxml.jackson.databind.JsonNode answer) {
        com.fasterxml.jackson.databind.node.ObjectNode copy = answer.deepCopy();
        ((com.fasterxml.jackson.databind.node.ObjectNode) copy.get("data")).remove(java.util.List.of("payerName", "receiptEmail", "receiptEmailed"));
        return copy;
    }
}
