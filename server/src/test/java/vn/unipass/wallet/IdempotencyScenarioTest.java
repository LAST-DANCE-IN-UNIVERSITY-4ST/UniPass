package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import vn.unipass.domain.idempotency.IdempotencyRequest;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.entity.Payment;
import vn.unipass.enums.IdempotencyScope;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.service.IdempotencyService;
import vn.unipass.service.LedgerService;

/**
 * UNI-29 TEST.md T1 to T11: the idempotency service on a real PostgreSQL, through a payment command that exists only in this
 * test (Q1 a). The command debits the wallet through the ledger, so "one debit" is checked against real ledger lines.
 */
@Import(IdempotencyScenarioTest.Beans.class)
class IdempotencyScenarioTest extends WalletScenarioSupport {

    // Vé tháng phổ thông, docs/specs/architecture/02-cong-nghe-va-demo.md §3.
    private static final long MONTHLY_TICKET = 500_000;

    @Autowired
    PayCommand pay;

    @Autowired
    IdempotencyService idempotency;

    /** The answer of the test payment command; stored by the service as JSON and read back on a repeat. */
    public record PayResult(UUID paymentId, long ledgerEntryId, long balanceVnd) {}

    /** A payment command for the tests: one payment row and one TICKET_PURCHASE DR line, behind an idempotency key. */
    public static class PayCommand {

        private final IdempotencyService idempotency;
        private final PaymentRepository payments;
        private final LedgerService ledger;

        PayCommand(IdempotencyService idempotency, PaymentRepository payments, LedgerService ledger) {
            this.idempotency = idempotency;
            this.payments = payments;
            this.ledger = ledger;
        }

        // Pays amountVnd from the account once per key.
        IdempotentResult<PayResult> pay(UUID userId, UUID transitAccountId, long amountVnd, String clientKey) {
            String fingerprint = transitAccountId + "|" + amountVnd;
            return idempotency.execute(new IdempotencyRequest(IdempotencyScope.PAYMENT, userId, clientKey, fingerprint), PayResult.class,
                    () -> debit(userId, transitAccountId, amountVnd));
        }

        private PayResult debit(UUID userId, UUID transitAccountId, long amountVnd) {
            Payment payment = payments.saveAndFlush(Payment.builder()
                    .paymentId(UUID.randomUUID())
                    .transitAccountId(transitAccountId)
                    .purpose(PaymentPurpose.TICKET_PURCHASE)
                    .method(PaymentMethod.PAYMENT_GATEWAY)
                    .direction(PaymentDirection.IN)
                    .status(PaymentStatus.SUCCEEDED)
                    .amountVnd(amountVnd)
                    .createdBy(userId)
                    .updatedBy(userId)
                    .build());
            LedgerEntryRecord entry = ledger.post(transitAccountId, LedgerEntryType.TICKET_PURCHASE, LedgerDirection.DR, amountVnd,
                    LedgerSource.ofPayment(payment.getPaymentId()));
            return new PayResult(payment.getPaymentId(), entry.ledgerEntryId(), entry.balanceAfterVnd());
        }
    }

    @TestConfiguration
    static class Beans {

        @Bean
        PayCommand payCommand(IdempotencyService idempotency, PaymentRepository payments, LedgerService ledger) {
            return new PayCommand(idempotency, payments, ledger);
        }
    }

    // ----- helpers -----

    private Wallet fundedWallet(long balanceVnd) {
        Wallet wallet = newWallet("ACTIVE");
        topUpThroughLedger(wallet.transitAccountId(), balanceVnd);
        return wallet;
    }

    private static String clientKey() {
        return "k-" + UUID.randomUUID();
    }

    private long debitLines(UUID transitAccountId) {
        return admin().queryForObject("select count(*) from tblLedgerEntry where TransitAccountId = ? and EntryType = 'TICKET_PURCHASE' and Direction = 'DR'",
                Long.class, transitAccountId);
    }

    private long paymentLines(UUID transitAccountId) {
        return admin().queryForObject("select count(*) from tblPayment where TransitAccountId = ? and Purpose = 'TICKET_PURCHASE'",
                Long.class, transitAccountId);
    }

    private long balance(UUID transitAccountId) {
        return admin().queryForObject("select BalanceVnd from tblAccountBalance where TransitAccountId = ?", Long.class, transitAccountId);
    }

    private List<Map<String, Object>> keyRows(String storedKey) {
        return admin().queryForList("select * from tblIdempotencyKey where IdempotencyKey = ?", storedKey);
    }

    private static void assertErrorCode(Throwable thrown, ErrorCode expected) {
        assertThat(thrown).isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }

    // ----- cases -----

    @Test
    @DisplayName("UNI-29 T1 first payment runs once: one COMPLETED key row, one DR line, balance 100,000 (1.1, 1.2, 1.3, 1.7, Q6, Q8)")
    void t1_firstCallRunsOnceAndStoresTheKey() {
        Wallet a = fundedWallet(600_000);
        String key = clientKey();

        IdempotentResult<PayResult> result = pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key);

        assertThat(result.replayed()).isFalse();
        assertThat(result.body().balanceVnd()).isEqualTo(100_000);
        Map<String, Object> row = keyRows("PAYMENT:" + a.userId() + ":" + key).get(0);
        assertThat(row).containsEntry("status", "COMPLETED").containsEntry("responsecode", 200).containsEntry("useraccountid", a.userId());
        assertThat((String) row.get("requesthash")).hasSize(64).matches("[0-9a-f]{64}");
        assertThat(admin().queryForObject("select (ExpiresAt - CreatedAt) = interval '7 days' from tblIdempotencyKey where IdempotencyKey = ?",
                Boolean.class, "PAYMENT:" + a.userId() + ":" + key)).isTrue();
        assertThat(admin().queryForObject("select ResponseBody->>'paymentId' from tblIdempotencyKey where IdempotencyKey = ?", String.class,
                "PAYMENT:" + a.userId() + ":" + key)).isEqualTo(result.body().paymentId().toString());
        assertThat(debitLines(a.transitAccountId())).isEqualTo(1);
        assertThat(balance(a.transitAccountId())).isEqualTo(100_000);
    }

    @Test
    @DisplayName("UNI-29 T2 the same payment with the same key twice debits once and answers the first result (1.2, 1.5, UP-SALE-05)")
    void t2_sameKeyTwiceDebitsOnce() {
        Wallet a = fundedWallet(600_000);
        String key = clientKey();

        IdempotentResult<PayResult> first = pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key);
        IdempotentResult<PayResult> second = pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key);

        assertThat(second.replayed()).isTrue();
        assertThat(second.body()).isEqualTo(first.body());
        assertThat(second.responseCode()).isEqualTo(first.responseCode());
        assertThat(debitLines(a.transitAccountId())).isEqualTo(1);
        assertThat(paymentLines(a.transitAccountId())).isEqualTo(1);
        assertThat(balance(a.transitAccountId())).isEqualTo(100_000);
        assertThat(keyRows("PAYMENT:" + a.userId() + ":" + key)).hasSize(1);
    }

    @Test
    @DisplayName("UNI-29 T3 the same key with another amount is IDEMPOTENCY_CONFLICT and changes nothing (1.4, Q3)")
    void t3_sameKeyDifferentCommandIsRefused() {
        Wallet a = fundedWallet(600_000);
        String key = clientKey();
        PayResult first = pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key).body();

        assertThatThrownBy(() -> pay.pay(a.userId(), a.transitAccountId(), 400_000, key))
                .satisfies(e -> assertErrorCode(e, ErrorCode.IDEMPOTENCY_CONFLICT));

        assertThat(debitLines(a.transitAccountId())).isEqualTo(1);
        assertThat(balance(a.transitAccountId())).isEqualTo(100_000);
        IdempotentResult<PayResult> again = pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key);
        assertThat(again.replayed()).isTrue();
        assertThat(again.body()).isEqualTo(first);
    }

    @Test
    @DisplayName("UNI-29 T4 a refused payment leaves nothing, so the same key works after a top-up (1.8, Q4 b, Q5)")
    void t4_failureRollsBackTheKey() {
        Wallet b = fundedWallet(300_000);
        String key = clientKey();

        assertThatThrownBy(() -> pay.pay(b.userId(), b.transitAccountId(), MONTHLY_TICKET, key))
                .satisfies(e -> assertErrorCode(e, ErrorCode.INSUFFICIENT_BALANCE));

        assertThat(keyRows("PAYMENT:" + b.userId() + ":" + key)).isEmpty();
        assertThat(paymentLines(b.transitAccountId())).isZero();
        assertThat(debitLines(b.transitAccountId())).isZero();
        assertThat(balance(b.transitAccountId())).isEqualTo(300_000);

        topUpThroughLedger(b.transitAccountId(), 300_000);
        IdempotentResult<PayResult> second = pay.pay(b.userId(), b.transitAccountId(), MONTHLY_TICKET, key);
        assertThat(second.replayed()).isFalse();
        assertThat(debitLines(b.transitAccountId())).isEqualTo(1);
        assertThat(balance(b.transitAccountId())).isEqualTo(100_000);

        IdempotentResult<PayResult> third = pay.pay(b.userId(), b.transitAccountId(), MONTHLY_TICKET, key);
        assertThat(third.replayed()).isTrue();
        assertThat(debitLines(b.transitAccountId())).isEqualTo(1);
        assertThat(balance(b.transitAccountId())).isEqualTo(100_000);
    }

    @Test
    @DisplayName("UNI-29 T5 four simultaneous payments with one key debit once; each is a success or a 409 (1.3, 1.5, Q3, Q5)")
    void t5_simultaneousCallsDebitOnce() throws Exception {
        Wallet a = fundedWallet(600_000);
        String key = clientKey();

        List<Object> results = inParallel(4, () -> payOrErrorCode(a, key));

        List<Object> successes = results.stream().filter(UUID.class::isInstance).toList();
        assertThat(successes).isNotEmpty();
        assertThat(successes).containsOnly(successes.get(0));
        assertThat(results).allMatch(r -> r instanceof UUID || r == ErrorCode.IDEMPOTENCY_CONFLICT);
        assertThat(debitLines(a.transitAccountId())).isEqualTo(1);
        assertThat(paymentLines(a.transitAccountId())).isEqualTo(1);
        assertThat(balance(a.transitAccountId())).isEqualTo(100_000);
        IdempotentResult<PayResult> after = pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key);
        assertThat(after.replayed()).isTrue();
        assertThat(after.body().paymentId()).isEqualTo(successes.get(0));
    }

    @Test
    @DisplayName("UNI-29 T6 two users with the same client key run independently and never see each other's answer (1.6, Q2, Q9)")
    void t6_usersAreIndependent() {
        Wallet u = fundedWallet(600_000);
        Wallet v = fundedWallet(600_000);
        String key = clientKey();

        IdempotentResult<PayResult> forU = pay.pay(u.userId(), u.transitAccountId(), MONTHLY_TICKET, key);
        IdempotentResult<PayResult> forV = pay.pay(v.userId(), v.transitAccountId(), MONTHLY_TICKET, key);

        assertThat(forU.replayed()).isFalse();
        assertThat(forV.replayed()).isFalse();
        assertThat(forV.body().paymentId()).isNotEqualTo(forU.body().paymentId());
        assertThat(debitLines(u.transitAccountId())).isEqualTo(1);
        assertThat(debitLines(v.transitAccountId())).isEqualTo(1);
        assertThat(balance(u.transitAccountId())).isEqualTo(100_000);
        assertThat(balance(v.transitAccountId())).isEqualTo(100_000);
        assertThat(keyRows("PAYMENT:" + u.userId() + ":" + key)).hasSize(1);
        assertThat(keyRows("PAYMENT:" + v.userId() + ":" + key)).hasSize(1);
    }

    @Test
    @DisplayName("UNI-29 T7 an order key and a payment key with the same client key are separate (1.1, 1.6, Q2)")
    void t7_scopesAreSeparate() {
        Wallet a = newWallet("ACTIVE");
        String key = clientKey();
        AtomicInteger runs = new AtomicInteger();

        IdempotentResult<String> order = idempotency.execute(
                new IdempotencyRequest(IdempotencyScope.TICKET_ORDER, a.userId(), key, "same"), String.class, () -> runs.incrementAndGet() + "-order");
        IdempotentResult<String> payment = idempotency.execute(
                new IdempotencyRequest(IdempotencyScope.PAYMENT, a.userId(), key, "same"), String.class, () -> runs.incrementAndGet() + "-payment");

        assertThat(order.replayed()).isFalse();
        assertThat(payment.replayed()).isFalse();
        assertThat(runs.get()).isEqualTo(2);
        assertThat(keyRows("TICKET_ORDER:" + a.userId() + ":" + key)).hasSize(1);
        assertThat(keyRows("PAYMENT:" + a.userId() + ":" + key)).hasSize(1);
    }

    @Test
    @DisplayName("UNI-29 T8 a row answers a repeat until 7 days pass, then the key counts as new (1.7, Q6)")
    void t8_expiredRowIsIgnored() {
        Wallet a = fundedWallet(1_200_000);
        String key = clientKey();
        String storedKey = "PAYMENT:" + a.userId() + ":" + key;
        Instant start = clock.instant();

        pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key);

        clock.set(start.plus(Duration.ofDays(7)).minusSeconds(1));
        assertThat(pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key).replayed()).isTrue();
        assertThat(debitLines(a.transitAccountId())).isEqualTo(1);

        Instant later = start.plus(Duration.ofDays(7)).plusSeconds(1);
        clock.set(later);
        IdempotentResult<PayResult> renewed = pay.pay(a.userId(), a.transitAccountId(), MONTHLY_TICKET, key);

        assertThat(renewed.replayed()).isFalse();
        assertThat(debitLines(a.transitAccountId())).isEqualTo(2);
        assertThat(balance(a.transitAccountId())).isEqualTo(200_000);
        assertThat(keyRows(storedKey)).hasSize(1);
        assertThat(admin().queryForObject("select CreatedAt = ? from tblIdempotencyKey where IdempotencyKey = ?", Boolean.class,
                OffsetDateTime.ofInstant(later, ZoneOffset.UTC), storedKey)).isTrue();
    }

    @ParameterizedTest(name = "T9 key of length {0} is refused")
    @MethodSource("badClientKeys")
    @DisplayName("UNI-29 T9a an empty, blank or 71-character key is refused before anything runs (1.3, Q2 (3), Q10 a)")
    void t9a_badClientKeyIsRefused(String bad) {
        Wallet a = newWallet("ACTIVE");
        AtomicInteger runs = new AtomicInteger();

        assertThatThrownBy(() -> idempotency.execute(new IdempotencyRequest(IdempotencyScope.PAYMENT, a.userId(), bad, "fp"), String.class,
                () -> runs.incrementAndGet() + ""))
                .satisfies(e -> assertErrorCode(e, ErrorCode.IDEMPOTENCY_KEY_INVALID));

        assertThat(runs.get()).isZero();
        assertThat(admin().queryForObject("select count(*) from tblIdempotencyKey where UserAccountId = ?", Long.class, a.userId())).isZero();
    }

    static Stream<String> badClientKeys() {
        return Stream.of("", "   ", "x".repeat(71));
    }

    @Test
    @DisplayName("UNI-29 T9b a 70-character key with the longest scope fits the 120-character column (Q10 a)")
    void t9b_longestKeyFits() {
        Wallet a = newWallet("ACTIVE");

        IdempotentResult<String> ok = idempotency.execute(
                new IdempotencyRequest(IdempotencyScope.TICKET_ORDER, a.userId(), "x".repeat(70), "fp"), String.class, () -> "done");

        assertThat(ok.replayed()).isFalse();
        assertThat(admin().queryForObject("select length(IdempotencyKey) from tblIdempotencyKey where UserAccountId = ?", Integer.class,
                a.userId())).isEqualTo(120);
    }

    @Test
    @DisplayName("UNI-29 T10 a system caller uses the SYSTEM segment and an empty user, and its repeat is answered (1.1, Q9)")
    void t10_systemCaller() {
        String key = clientKey();
        AtomicInteger runs = new AtomicInteger();
        IdempotencyRequest request = new IdempotencyRequest(IdempotencyScope.PAYMENT, null, key, "fp");

        IdempotentResult<String> first = idempotency.execute(request, String.class, () -> "run-" + runs.incrementAndGet());
        IdempotentResult<String> second = idempotency.execute(request, String.class, () -> "run-" + runs.incrementAndGet());

        assertThat(first.replayed()).isFalse();
        assertThat(second.replayed()).isTrue();
        assertThat(second.body()).isEqualTo("run-1");
        assertThat(runs.get()).isEqualTo(1);
        Map<String, Object> row = keyRows("PAYMENT:SYSTEM:" + key).get(0);
        assertThat(row.get("useraccountid")).isNull();
    }

    @Test
    @DisplayName("UNI-29 T11 while the first call still runs, the second call gets 409 at once and does not wait (1.3, Q3)")
    void t11_runningFirstCallRefusesTheSecondAtOnce() throws Exception {
        Wallet a = newWallet("ACTIVE");
        IdempotencyRequest request = new IdempotencyRequest(IdempotencyScope.PAYMENT, a.userId(), clientKey(), "fp");
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService threads = Executors.newSingleThreadExecutor();

        Future<IdempotentResult<String>> first = threads.submit(
                () -> idempotency.execute(request, String.class, () -> holdUntil(started, release)));
        assertThat(started.await(30, TimeUnit.SECONDS)).isTrue();

        assertThatThrownBy(() -> idempotency.execute(request, String.class, () -> "second"))
                .satisfies(e -> assertErrorCode(e, ErrorCode.IDEMPOTENCY_CONFLICT));
        assertThat(first.isDone()).isFalse();

        release.countDown();
        assertThat(first.get(30, TimeUnit.SECONDS).replayed()).isFalse();
        threads.shutdown();
        IdempotentResult<String> third = idempotency.execute(request, String.class, () -> "third");
        assertThat(third.replayed()).isTrue();
        assertThat(third.body()).isEqualTo("first");
    }

    // ----- helpers that need try, kept out of the test bodies -----

    // One simultaneous attempt: the payment id on success, the error code when the service refuses.
    private Object payOrErrorCode(Wallet wallet, String key) {
        try {
            return pay.pay(wallet.userId(), wallet.transitAccountId(), MONTHLY_TICKET, key).body().paymentId();
        } catch (AppException e) {
            return e.getErrorCode();
        }
    }

    // Tells the test the action has started, then waits until the test lets it finish.
    private static String holdUntil(CountDownLatch started, CountDownLatch release) {
        started.countDown();
        try {
            release.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        return "first";
    }
}
