package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** UNI-28 TEST.md U6 (pepper), U7 and U8: the HMAC of a card token, without Spring. */
class TokenHasherTest {

    private static final String PEPPER = "0123456789abcdef0123456789abcdef";
    private static final String OTHER_PEPPER = "fedcba9876543210fedcba9876543210";

    @ParameterizedTest(name = "U6 pepper [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"short", "0123456789abcdef0123456789abcde"})
    @DisplayName("UNI-28 U6c a missing pepper, or one shorter than 32 characters, stops the application at startup (Q6)")
    void u6c_badPepper(String pepper) {
        assertThrows(IllegalStateException.class, () -> new TokenHasher(pepper));
    }

    @Test
    @DisplayName("UNI-28 U7 the hash is a 32-byte HMAC: the same input and pepper repeat, another UID or another pepper differ (05 §4.3)")
    void u7_isAKeyedHash() {
        TokenHasher hasher = new TokenHasher(PEPPER);

        assertThat(hasher.hash("04A1B2C3")).hasSize(32).isEqualTo(hasher.hash("04A1B2C3"));
        assertThat(hasher.hash("04A1B2C4")).isNotEqualTo(hasher.hash("04A1B2C3"));
        assertThat(new TokenHasher(OTHER_PEPPER).hash("04A1B2C3")).isNotEqualTo(hasher.hash("04A1B2C3"));
    }

    @Test
    @DisplayName("UNI-28 U8 the hash does not contain the UID bytes (05 §4.3)")
    void u8_hideTheUid() {
        byte[] uid = "04A1B2C3".getBytes(StandardCharsets.UTF_8);

        byte[] hash = new TokenHasher(PEPPER).hash(uid);

        assertThat(new String(hash, StandardCharsets.ISO_8859_1)).doesNotContain("04A1B2C3");
        assertThat(hash).isNotEqualTo(uid);
    }
}
