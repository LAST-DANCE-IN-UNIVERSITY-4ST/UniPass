package vn.unipass.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** UNI-98 TEST.md T9, T11, U7: the web address of the buttons in a mail comes from WEB_BASE_URL (SPECS B5, B6, Q2 A). */
class MailPropertiesTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @ParameterizedTest(name = "U7 {0}")
    @ValueSource(strings = {"https://u.example/", "https://u.example//", "  https://u.example/  ", "https://u.example"})
    @DisplayName("T9 U7 the trailing slashes and spaces are removed so a path with a slash can follow without a double slash")
    void t9_trailingSlashIsRemoved(String raw) {
        MailProperties properties = new MailProperties(raw);

        assertThat(properties.webBaseUrl()).isEqualTo("https://u.example");
        assertThat(properties.pageUrl("/approvals/S")).isEqualTo("https://u.example/approvals/S");
        assertThat(VALIDATOR.validate(properties)).isEmpty();
    }

    @ParameterizedTest(name = "T11 {0}")
    @ValueSource(strings = {"", "   ", "ftp://x", "localhost:3000", "unipass.example", "https://", "javascript:alert(1)"})
    @DisplayName("T11 U7 an empty value or a value that is not an http(s) address is refused, so the server does not start with it")
    void t11_badValueIsRefused(String raw) {
        assertThat(VALIDATOR.validate(new MailProperties(raw))).isNotEmpty();
    }

    @Test
    @DisplayName("T11 an absent value is refused")
    void t11_absentValueIsRefused() {
        assertThat(VALIDATOR.validate(new MailProperties(null))).isNotEmpty();
    }

    @Test
    @DisplayName("T9 a local address with a port is accepted (the development value of .env.example)")
    void t9_localAddressIsAccepted() {
        assertThat(VALIDATOR.validate(new MailProperties("http://localhost:3000"))).isEmpty();
    }
}
