package vn.unipass.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.domain.auth.OtpState.SendDecision;
import vn.unipass.domain.auth.OtpVerification.Result;

/** UNI-13 TEST.md U9–U17: OTP rules of docs/database/01-iam-rbac.md §4.5, srs-01 UP-IAM-13, UP-IAM-22. */
class OtpStateTest {

    // Values of srs-01 UP-IAM-13, UP-IAM-22 (also the .env.example values): 3 min, 5 failures, 60 s, 15 min, 5 sends.
    private static final OtpState.Rules RULES =
            new OtpState.Rules(Duration.ofMinutes(3), 5, Duration.ofSeconds(60), Duration.ofMinutes(15), 5);
    private static final Instant T = Instant.parse("2026-10-23T08:00:00Z");
    // Stands in for BCrypt: the stored hash is the code itself.
    private static final BiPredicate<String, String> MATCHES = String::equals;

    private static OtpState loginCodeIssuedAt(Instant at) {
        return OtpState.empty().issue("123456", OtpPurpose.LOGIN, at, RULES);
    }

    @Test
    @DisplayName("U9 issue sets purpose, expiry = send time + 3 min, failed 0, sent time, one send")
    void u9_issueRecordsTheCode() {
        OtpState state = OtpState.empty().issue("hash", OtpPurpose.LOGIN, T, RULES);

        assertThat(state.purpose()).isEqualTo(OtpPurpose.LOGIN);
        assertThat(state.expiresAt()).isEqualTo(Instant.parse("2026-10-23T08:03:00Z")); // 01 §4.5
        assertThat(state.failedCount()).isZero();
        assertThat(state.sentAt()).isEqualTo(T);
        assertThat(state.sendCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("U10 right code at +2m59s is ACCEPTED")
    void u10_rightCodeBeforeExpiry() {
        OtpVerification verification = loginCodeIssuedAt(T)
                .verify("123456", OtpPurpose.LOGIN, T.plus(Duration.ofSeconds(179)), RULES, MATCHES);

        assertThat(verification.result()).isEqualTo(Result.ACCEPTED); // UP-IAM-13: 3 minutes
    }

    @Test
    @DisplayName("U11 right code at +3m01s is EXPIRED")
    void u11_rightCodeAfterExpiry() {
        OtpVerification verification = loginCodeIssuedAt(T)
                .verify("123456", OtpPurpose.LOGIN, T.plus(Duration.ofSeconds(181)), RULES, MATCHES);

        assertThat(verification.result()).isEqualTo(Result.EXPIRED); // UP-IAM-13
    }

    @Test
    @DisplayName("U12 four wrong codes count 1..4; the fifth deletes the code; then NO_PENDING_CODE")
    void u12_fifthWrongCodeCancels() {
        Instant now = T.plusSeconds(10);
        OtpVerification first = loginCodeIssuedAt(T).verify("000000", OtpPurpose.LOGIN, now, RULES, MATCHES);
        OtpVerification second = first.state().verify("000000", OtpPurpose.LOGIN, now, RULES, MATCHES);
        OtpVerification third = second.state().verify("000000", OtpPurpose.LOGIN, now, RULES, MATCHES);
        OtpVerification fourth = third.state().verify("000000", OtpPurpose.LOGIN, now, RULES, MATCHES);
        OtpVerification fifth = fourth.state().verify("000000", OtpPurpose.LOGIN, now, RULES, MATCHES);

        OtpVerification afterwards = fifth.state().verify("123456", OtpPurpose.LOGIN, now, RULES, MATCHES);

        assertThat(first.state().failedCount()).isEqualTo(1);
        assertThat(second.state().failedCount()).isEqualTo(2);
        assertThat(third.state().failedCount()).isEqualTo(3);
        assertThat(fourth.state().failedCount()).isEqualTo(4);
        assertThat(fourth.state().hasPendingCode()).isTrue();
        assertThat(fifth.result()).isEqualTo(Result.WRONG_CODE);
        assertThat(fifth.state().hasPendingCode()).isFalse(); // UP-IAM-13: 5 wrong codes cancel
        assertThat(afterwards.result()).isEqualTo(Result.NO_PENDING_CODE);
    }

    @Test
    @DisplayName("U13 a RESET_PASSWORD code is refused for LOGIN and stays pending")
    void u13_wrongPurposeRefused() {
        OtpState reset = OtpState.empty().issue("123456", OtpPurpose.RESET_PASSWORD, T, RULES);

        OtpVerification verification = reset.verify("123456", OtpPurpose.LOGIN, T.plusSeconds(10), RULES, MATCHES);

        assertThat(verification.result()).isEqualTo(Result.WRONG_PURPOSE); // UP-IAM-22
        assertThat(verification.state().hasPendingCode()).isTrue();
    }

    @Test
    @DisplayName("U14 resend at +59 s is RESEND_TOO_SOON; at +60 s it is allowed")
    void u14_resendInterval() {
        OtpState sent = loginCodeIssuedAt(T);

        SendDecision at59 = sent.checkSend(T.plusSeconds(59), RULES);
        SendDecision at60 = sent.checkSend(T.plusSeconds(60), RULES);

        assertThat(at59).isEqualTo(SendDecision.RESEND_TOO_SOON); // UP-IAM-22: at least 60 s
        assertThat(at60).isEqualTo(SendDecision.ALLOWED);
    }

    @Test
    @DisplayName("U15 after 5 sends at t..t+240 s, a send at t+300 s is SEND_LIMIT_EXCEEDED")
    void u15_fiveSendsPerWindow() {
        OtpState fiveSends = loginCodeIssuedAt(T)
                .issue("2", OtpPurpose.LOGIN, T.plusSeconds(60), RULES)
                .issue("3", OtpPurpose.LOGIN, T.plusSeconds(120), RULES)
                .issue("4", OtpPurpose.LOGIN, T.plusSeconds(180), RULES)
                .issue("5", OtpPurpose.LOGIN, T.plusSeconds(240), RULES);

        SendDecision sixth = fiveSends.checkSend(T.plusSeconds(300), RULES);

        assertThat(fiveSends.sendCount()).isEqualTo(5);
        assertThat(sixth).isEqualTo(SendDecision.SEND_LIMIT_EXCEEDED); // UP-IAM-22: 5 in 15 minutes
    }

    @Test
    @DisplayName("U16 after the 15-minute window (+15m01s) sending is allowed and the count restarts")
    void u16_windowReopens() {
        OtpState fiveSends = loginCodeIssuedAt(T)
                .issue("2", OtpPurpose.LOGIN, T.plusSeconds(60), RULES)
                .issue("3", OtpPurpose.LOGIN, T.plusSeconds(120), RULES)
                .issue("4", OtpPurpose.LOGIN, T.plusSeconds(180), RULES)
                .issue("5", OtpPurpose.LOGIN, T.plusSeconds(240), RULES);
        Instant afterWindow = T.plus(Duration.ofMinutes(15)).plusSeconds(1);

        SendDecision decision = fiveSends.checkSend(afterWindow, RULES);
        OtpState resent = fiveSends.issue("6", OtpPurpose.LOGIN, afterWindow, RULES);

        assertThat(decision).isEqualTo(SendDecision.ALLOWED); // 01 §4.5: a new window after 15 minutes
        assertThat(resent.sendCount()).isEqualTo(1);
        assertThat(resent.sendWindowStartAt()).isEqualTo(afterWindow);
    }

    @Test
    @DisplayName("U17 a new RESET_PASSWORD code replaces a LOGIN code with 2 failures; failures restart at 0")
    void u17_newCodeReplacesOld() {
        Instant now = T.plusSeconds(10);
        OtpState twoFailures = loginCodeIssuedAt(T)
                .verify("000000", OtpPurpose.LOGIN, now, RULES, MATCHES).state()
                .verify("000000", OtpPurpose.LOGIN, now, RULES, MATCHES).state();

        OtpState replaced = twoFailures.issue("654321", OtpPurpose.RESET_PASSWORD, T.plusSeconds(70), RULES);

        assertThat(twoFailures.failedCount()).isEqualTo(2);
        assertThat(replaced.purpose()).isEqualTo(OtpPurpose.RESET_PASSWORD);
        assertThat(replaced.failedCount()).isZero(); // 01 §4.5: OtpFailedCount back to 0
        assertThat(replaced.verify("123456", OtpPurpose.RESET_PASSWORD, T.plusSeconds(80), RULES, MATCHES).result())
                .isEqualTo(Result.WRONG_CODE);
    }
}
