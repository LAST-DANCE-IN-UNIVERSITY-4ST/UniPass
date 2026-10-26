package vn.unipass.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-13 TEST.md U8: email normalisation of srs-01 UP-IAM-26. */
class EmailAddressTest {

    @Test
    @DisplayName("U8 both ends are trimmed and the case is kept")
    void u8_trimsAndKeepsCase() {
        EmailAddress email = EmailAddress.of("  Ab@X.com  ");

        assertThat(email.value()).isEqualTo("Ab@X.com"); // UP-IAM-26: trim both ends
    }
}
