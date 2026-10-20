package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.clearing.domain.error.InvalidPhoneNumber;
import vn.unipass.clearing.domain.model.PhoneNumber;

/** Unit behavior U13 of .vibe/UNI-13/TEST.md (P12, Q-A23). */
class PhoneNumberTest {

    @ParameterizedTest(name = "{0}: {1} → {2}")
    @CsvSource({
        "domestic-09, 0912345678, +84912345678",
        "already-e164, +84912345678, +84912345678",
        "domestic-03, 0312345678, +84312345678"
    })
    @DisplayName("U13 Vietnamese mobile numbers become +84 form")
    void u13_mobileNumbersAreNormalized(String partition, String raw, String expected) {
        assertThat(PhoneNumber.parse(raw).e164()).isEqualTo(expected); // P12, Q-A23
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({
        "no-prefix, 912345678",
        "letter, 0912a45678",
        "one-digit-short, 091234567",
        "one-digit-long, 09123456789",
        "prefix-01, 0112345678",
        "prefix-02, 0212345678"
    })
    @DisplayName("U13 numbers outside the Vietnamese mobile format are refused")
    void u13_otherNumbersAreRefused(String partition, String raw) {
        assertThatThrownBy(() -> PhoneNumber.parse(raw)).isInstanceOf(InvalidPhoneNumber.class); // Q-A23
    }
}
