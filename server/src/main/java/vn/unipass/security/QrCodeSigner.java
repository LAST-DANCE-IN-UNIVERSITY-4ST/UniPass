package vn.unipass.security;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import vn.unipass.config.FareMediumProperties;

/**
 * Ed25519 signature of the 30-second QR, with the JDK only. Gates verify with the public key, so the signing key never leaves
 * the server (docs/database/05-account-wallet.md §4.3). A missing, malformed or mismatched key pair stops the application at
 * startup. Source: UNI-28 Q6, D1.
 */
@Component
public class QrCodeSigner {

    private static final String ALGORITHM = "Ed25519";

    private final PrivateKey privateKey;
    private final PublicKey publicKey;
    private final String publicKeyBase64;
    private final String keyRef;

    @Autowired
    public QrCodeSigner(FareMediumProperties properties) {
        this(properties.qrSigningKey(), properties.qrPublicKey(), properties.qrKeyRef());
    }

    public QrCodeSigner(String signingKeyBase64, String publicKeyBase64, String keyRef) {
        if (signingKeyBase64 == null || signingKeyBase64.isBlank() || publicKeyBase64 == null || publicKeyBase64.isBlank()
                || keyRef == null || keyRef.isBlank()) {
            throw new IllegalStateException("FARE_MEDIUM_QR_SIGNING_KEY, FARE_MEDIUM_QR_PUBLIC_KEY and FARE_MEDIUM_QR_KEY_REF are required");
        }
        try {
            KeyFactory factory = KeyFactory.getInstance(ALGORITHM);
            this.privateKey = factory.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(signingKeyBase64.strip())));
            this.publicKey = factory.generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64.strip())));
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new IllegalStateException("The QR key pair is not a valid Ed25519 PKCS#8 / X.509 pair in Base64", exception);
        }
        this.publicKeyBase64 = publicKeyBase64.strip();
        this.keyRef = keyRef.strip();
        byte[] probe = {1, 2, 3};
        if (!verify(probe, sign(probe))) {
            throw new IllegalStateException("FARE_MEDIUM_QR_PUBLIC_KEY does not match FARE_MEDIUM_QR_SIGNING_KEY");
        }
    }

    /** Signs a payload with the private key. */
    public byte[] sign(byte[] payload) {
        try {
            Signature signature = Signature.getInstance(ALGORITHM);
            signature.initSign(privateKey);
            signature.update(payload);
            return signature.sign();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Ed25519 signing failed", exception);
        }
    }

    /** True only when the signature belongs to the payload under the public key; any malformed input is false. */
    public boolean verify(byte[] payload, byte[] signatureBytes) {
        try {
            Signature signature = Signature.getInstance(ALGORITHM);
            signature.initVerify(publicKey);
            signature.update(payload);
            return signature.verify(signatureBytes);
        } catch (GeneralSecurityException exception) {
            return false;
        }
    }

    /** Public key (X.509, Base64) that gates use to verify the QR offline. */
    public String publicKeyBase64() {
        return publicKeyBase64;
    }

    /** Version label of the signing key, stored in tblFareMedium.KeyRef. */
    public String keyRef() {
        return keyRef;
    }
}
