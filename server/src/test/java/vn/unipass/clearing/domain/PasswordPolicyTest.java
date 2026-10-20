package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.clearing.domain.error.WeakPassword;
import vn.unipass.clearing.domain.service.PasswordPolicy;

/** Unit behavior U12 of .vibe/UNI-13/TEST.md (N2: at least 8, lowercase, uppercase, digit, special). */
class PasswordPolicyTest {

    @Test
    @DisplayName("U12 eight characters with every kind is accepted")
    void u12_eightCharactersWithEveryKindIsAccepted() {
        assertThatCode(() -> PasswordPolicy.check("Abcdef1!")).doesNotThrowAnyException(); // N2
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({
        "seven-characters, Abcde1!",
        "no-uppercase, abcdef1!",
        "no-lowercase, ABCDEF1!",
        "no-digit, Abcdefg!",
        "no-special, Abcdefg1"
    })
    @DisplayName("U12 a password missing a rule is refused")
    void u12_passwordMissingARuleIsRefused(String partition, String password) {
        assertThatThrownBy(() -> PasswordPolicy.check(password)).isInstanceOf(WeakPassword.class); // N2
    }
}
