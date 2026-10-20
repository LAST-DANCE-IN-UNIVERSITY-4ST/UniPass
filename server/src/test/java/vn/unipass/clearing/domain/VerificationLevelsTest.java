package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.clearing.domain.model.VerificationLevel;
import vn.unipass.clearing.domain.service.VerificationLevels;

/** Unit behavior U27 of .vibe/UNI-13/TEST.md (Q-A37). */
class VerificationLevelsTest {

    @ParameterizedTest(name = "{0}: {2}")
    @CsvSource({
        "phone-verified-by-sms, true, PHONE_OTP",
        "email-only, false, NONE"
    })
    @DisplayName("U27 a verified phone gives PHONE_OTP, an email alone gives NONE")
    void u27_levelFromVerifiedPhone(String partition, boolean phoneVerified, VerificationLevel expected) {
        assertThat(VerificationLevels.forNewProfile(phoneVerified)).isEqualTo(expected); // Q-A37
    }
}
