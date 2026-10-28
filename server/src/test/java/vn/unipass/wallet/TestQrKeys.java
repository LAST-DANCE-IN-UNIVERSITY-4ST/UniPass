package vn.unipass.wallet;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/** Ed25519 key pairs and a pepper made by the JDK for the UNI-28 tests. The second pair signs forged QRs. No real key is used. */
public final class TestQrKeys {

    public static final String SIGNING_KEY;
    public static final String PUBLIC_KEY;
    public static final String OTHER_SIGNING_KEY;
    public static final String OTHER_PUBLIC_KEY;
    public static final String PEPPER = "test-pepper-of-at-least-32-characters-0123456789";
    public static final String KEY_REF = "test-v1";

    static {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("Ed25519");
            KeyPair main = generator.generateKeyPair();
            KeyPair other = generator.generateKeyPair();
            SIGNING_KEY = Base64.getEncoder().encodeToString(main.getPrivate().getEncoded());
            PUBLIC_KEY = Base64.getEncoder().encodeToString(main.getPublic().getEncoded());
            OTHER_SIGNING_KEY = Base64.getEncoder().encodeToString(other.getPrivate().getEncoded());
            OTHER_PUBLIC_KEY = Base64.getEncoder().encodeToString(other.getPublic().getEncoded());
        } catch (NoSuchAlgorithmException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    private TestQrKeys() {}
}
