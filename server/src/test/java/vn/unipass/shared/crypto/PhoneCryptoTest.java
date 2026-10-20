package vn.unipass.shared.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit behaviors U23–U24 of .vibe/UNI-13/TEST.md (Q-A35). */
class PhoneCryptoTest {

    private static final String AES_KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String HMAC_KEY = "ZmVkY2JhOTg3NjU0MzIxMGZlZGNiYTk4NzY1NDMyMTA=";

    private final PhoneCrypto crypto = new PhoneCrypto(new PiiProperties(AES_KEY, HMAC_KEY));

    @Test
    @DisplayName("U23 two encryptions of one number differ and both decrypt back")
    void u23_randomIvAndRoundTrip() {
        byte[] first = crypto.encrypt("+84912345678");
        byte[] second = crypto.encrypt("+84912345678");

        assertThat(first).isNotEqualTo(second); // Q-A35 (random IV)
        assertThat(crypto.decrypt(first)).isEqualTo("+84912345678");
        assertThat(crypto.decrypt(second)).isEqualTo("+84912345678");
    }

    @Test
    @DisplayName("U24 equal numbers hash equal; a different number hashes differently")
    void u24_hashIsDeterministic() {
        byte[] first = crypto.hash("+84912345678");
        byte[] again = crypto.hash("+84912345678");
        byte[] other = crypto.hash("+84912345679");

        assertThat(first).isEqualTo(again); // Q-A35, 03 §4.1 (lookup by PhoneHash)
        assertThat(first).isNotEqualTo(other);
    }
}
