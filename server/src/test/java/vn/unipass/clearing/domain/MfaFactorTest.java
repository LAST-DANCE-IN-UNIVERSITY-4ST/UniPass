package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.OtpExpired;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.error.OtpResendTooSoon;
import vn.unipass.clearing.domain.error.OtpWrong;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;

/** Unit behaviors U7–U11 of .vibe/UNI-13/TEST.md. */
class MfaFactorTest {

    private static final Instant T0 = Instant.parse("2026-10-20T01:00:00Z");

    @Test
    @DisplayName("U7 a new code expires 3 minutes after issue with no failed tries")
    void u7_codeLivesThreeMinutes() {
        MfaFactor factor = mailFactor();

        factor.issueChallenge("h", T0);

        assertThat(factor.otpExpiresAt()).contains(T0.plus(Duration.ofMinutes(3))); // UP-IAM-13
        assertThat(factor.otpFailedCount()).isZero();
    }

    @Test
    @DisplayName("U8 five wrong codes count down 4..0 and cancel the code")
    void u8_fiveWrongCodesCancel() {
        MfaFactor factor = mailFactor();
        factor.issueChallenge("h", T0);
        Instant t = T0.plus(Duration.ofMinutes(1));

        List<Integer> remaining = List.of(wrong(factor, t), wrong(factor, t), wrong(factor, t), wrong(factor, t),
                wrong(factor, t));
        AuthError afterCancel = factor.checkChallenge(h -> true, t).orElseThrow();

        assertThat(remaining).containsExactly(4, 3, 2, 1, 0); // UP-IAM-13
        assertThat(afterCancel).isInstanceOf(OtpNotPending.class);
    }

    @Test
    @DisplayName("U9 the correct code at 3 minutes 1 second is expired")
    void u9_expiredCodeIsRefused() {
        MfaFactor factor = mailFactor();
        factor.issueChallenge("h", T0);

        AuthError result = factor.checkChallenge(h -> true, T0.plus(Duration.ofMinutes(3)).plusSeconds(1)).orElseThrow();

        assertThat(result).isInstanceOf(OtpExpired.class); // UP-IAM-13
    }

    @Test
    @DisplayName("U10 the correct code works once and marks the factor verified")
    void u10_codeIsSingleUse() {
        MfaFactor factor = mailFactor();
        factor.issueChallenge("h", T0);
        Instant t = T0.plus(Duration.ofMinutes(1));

        boolean firstAccepted = factor.checkChallenge(h -> true, t).isEmpty();
        AuthError second = factor.checkChallenge(h -> true, t).orElseThrow();

        assertThat(firstAccepted).isTrue();
        assertThat(factor.verified()).isTrue(); // P22
        assertThat(second).isInstanceOf(OtpNotPending.class); // UP-IAM-13
    }

    @Test
    @DisplayName("U11 a resend at 59 s is refused; at 61 s it issues a code valid 3 more minutes")
    void u11_resendWaitsSixtySeconds() {
        MfaFactor factor = mailFactor();
        factor.issueChallenge("h1", T0);

        assertThatThrownBy(() -> factor.issueChallenge("h2", T0.plusSeconds(59))).isInstanceOf(OtpResendTooSoon.class); // P10
        Instant expires = factor.issueChallenge("h3", T0.plusSeconds(61));

        assertThat(expires).isEqualTo(T0.plusSeconds(61).plus(Duration.ofMinutes(3)));
    }

    private static MfaFactor mailFactor() {
        return MfaFactor.create(UUID.randomUUID(), UUID.randomUUID(), FactorType.EMAIL_OTP, "a@unipass.test", false);
    }

    private static int wrong(MfaFactor factor, Instant at) {
        return ((OtpWrong) factor.checkChallenge(h -> false, at).orElseThrow()).remainingAttempts();
    }
}
