package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.clearing.domain.error.InvalidEmail;
import vn.unipass.clearing.domain.model.EmailAddress;

/** Unit behavior U25 of .vibe/UNI-13/TEST.md (Q-A39). */
class EmailAddressTest {

    @Test
    @DisplayName("U25 an email is lower-cased")
    void u25_lowerCased() {
        assertThat(EmailAddress.parse("Khach@Example.com").value()).isEqualTo("khach@example.com"); // Q-A39
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"khach@example", "@example.com"})
    @DisplayName("U25 a malformed email is refused")
    void u25_malformedRefused(String raw) {
        assertThatThrownBy(() -> EmailAddress.parse(raw)).isInstanceOf(InvalidEmail.class); // Q-A39
    }

    @Test
    @DisplayName("U25 an email of 151 characters is refused")
    void u25_tooLongRefused() {
        String raw = "a".repeat(139) + "@example.com"; // 139 + 12 = 151 characters

        assertThatThrownBy(() -> EmailAddress.parse(raw)).isInstanceOf(InvalidEmail.class); // 03 §4.1 Email varchar(150)
    }
}
