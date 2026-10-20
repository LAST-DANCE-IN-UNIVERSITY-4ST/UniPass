package vn.unipass.clearing.adapter.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.clearing.config.OtpProperties;
import vn.unipass.clearing.domain.model.OtpPurpose;

/** Unit behavior U19 of .vibe/UNI-13/TEST.md (P9: hash bound to purpose and factor). */
class HmacOtpHasherTest {

    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final UUID FACTOR = UUID.fromString("0192f0a0-0000-7000-8000-000000000001");
    private static final UUID OTHER_FACTOR = UUID.fromString("0192f0a0-0000-7000-8000-000000000002");

    private final HmacOtpHasher hasher = new HmacOtpHasher(
            new OtpProperties(KEY, "dev-box@unipass.test", "noreply@unipass.test"));
    private final String stored = hasher.hash(OtpPurpose.LOGIN, FACTOR, "000123");

    @Test
    @DisplayName("U19 the same purpose, factor and code match")
    void u19_samePurposeMatches() {
        assertThat(hasher.matches(OtpPurpose.LOGIN, FACTOR, "000123", stored)).isTrue(); // P9
    }

    @Test
    @DisplayName("U19 a LOGIN code does not match for PASSWORD_RESET")
    void u19_otherPurposeDoesNotMatch() {
        assertThat(hasher.matches(OtpPurpose.PASSWORD_RESET, FACTOR, "000123", stored)).isFalse(); // P9
    }

    @Test
    @DisplayName("U19 the code does not match for another factor")
    void u19_otherFactorDoesNotMatch() {
        assertThat(hasher.matches(OtpPurpose.LOGIN, OTHER_FACTOR, "000123", stored)).isFalse(); // P9
    }

    @Test
    @DisplayName("U19 another code does not match")
    void u19_otherCodeDoesNotMatch() {
        assertThat(hasher.matches(OtpPurpose.LOGIN, FACTOR, "000124", stored)).isFalse(); // P9
    }
}
