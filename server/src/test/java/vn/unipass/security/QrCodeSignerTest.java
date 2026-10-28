package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** UNI-28 TEST.md U5 and U6: Ed25519 signing of the QR with the JDK, without Spring. */
class QrCodeSignerTest {

    private static String signingA;
    private static String publicA;
    private static String signingB;
    private static String publicB;

    @BeforeAll
    static void makeKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("Ed25519");
        KeyPair a = generator.generateKeyPair();
        KeyPair b = generator.generateKeyPair();
        signingA = Base64.getEncoder().encodeToString(a.getPrivate().getEncoded());
        publicA = Base64.getEncoder().encodeToString(a.getPublic().getEncoded());
        signingB = Base64.getEncoder().encodeToString(b.getPrivate().getEncoded());
        publicB = Base64.getEncoder().encodeToString(b.getPublic().getEncoded());
    }

    @Test
    @DisplayName("UNI-28 U5a a signature verifies with the matching public key on the same payload (Q6)")
    void u5a_signsAndVerifies() {
        QrCodeSigner signer = new QrCodeSigner(signingA, publicA, "v1");
        byte[] payload = "UP1|id|1793000000".getBytes(StandardCharsets.UTF_8);

        assertThat(signer.verify(payload, signer.sign(payload))).isTrue();
        assertThat(signer.publicKeyBase64()).isEqualTo(publicA);
        assertThat(signer.keyRef()).isEqualTo("v1");
    }

    @Test
    @DisplayName("UNI-28 U5b a signature fails under another key pair, on an altered payload, and when one signature byte changes (Q6)")
    void u5b_rejectsWhatIsNotTheirs() {
        QrCodeSigner signer = new QrCodeSigner(signingA, publicA, "v1");
        QrCodeSigner other = new QrCodeSigner(signingB, publicB, "v1");
        byte[] payload = "UP1|id|1793000000".getBytes(StandardCharsets.UTF_8);
        byte[] signature = signer.sign(payload);
        byte[] changed = signature.clone();
        changed[0] ^= 1;

        assertThat(other.verify(payload, signature)).isFalse();
        assertThat(signer.verify("UP1|id|1793000001".getBytes(StandardCharsets.UTF_8), signature)).isFalse();
        assertThat(signer.verify(payload, changed)).isFalse();
        assertThat(signer.verify(payload, new byte[] {1, 2, 3})).isFalse();
    }

    @ParameterizedTest(name = "U6 signing key [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"not-base64!!", "AAAA"})
    @DisplayName("UNI-28 U6a a missing or malformed signing key stops the application at startup (Q6)")
    void u6a_badSigningKey(String key) {
        assertThrows(IllegalStateException.class, () -> new QrCodeSigner(key, publicA, "v1"));
    }

    @Test
    @DisplayName("UNI-28 U6b a public key that does not match the signing key, or a missing key label, stops the application at startup (Q6, D1)")
    void u6b_mismatchedPair() {
        assertThrows(IllegalStateException.class, () -> new QrCodeSigner(signingA, publicB, "v1"));
        assertThrows(IllegalStateException.class, () -> new QrCodeSigner(signingA, publicA, " "));
        assertThrows(IllegalStateException.class, () -> new QrCodeSigner(signingA, "", "v1"));
    }
}
