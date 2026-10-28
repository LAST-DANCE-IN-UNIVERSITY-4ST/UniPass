package vn.unipass.service.calculator;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Text form of the 30-second QR: UP1.&lt;FareMediumId&gt;.&lt;issued-at in epoch seconds&gt;.&lt;signature in Base64Url&gt;. The signature covers
 * UP1|&lt;FareMediumId&gt;|&lt;issued-at&gt;. Pure; any malformed text is QR_CODE_INVALID. Source: docs/database/05-account-wallet.md §4.3; UNI-28 Q6, Q7.
 */
public final class QrCodeFormat {

    static final String PREFIX = "UP1";
    private static final int MAX_LENGTH = 300;

    /** The three parts of a QR text. */
    public record Parts(UUID fareMediumId, long issuedAtEpochSeconds, byte[] signature) {}

    private QrCodeFormat() {}

    /** The bytes that the signature covers. */
    public static byte[] payload(UUID fareMediumId, long issuedAtEpochSeconds) {
        return (PREFIX + "|" + fareMediumId + "|" + issuedAtEpochSeconds).getBytes(StandardCharsets.UTF_8);
    }

    /** The QR text. */
    public static String build(UUID fareMediumId, long issuedAtEpochSeconds, byte[] signature) {
        return PREFIX + "." + fareMediumId + "." + issuedAtEpochSeconds + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
    }

    /** Splits a QR text, or throws QR_CODE_INVALID for anything that is not exactly the form above. */
    public static Parts parse(String qrCode) {
        if (qrCode == null || qrCode.isBlank() || qrCode.length() > MAX_LENGTH) {
            throw invalid();
        }
        String[] pieces = qrCode.split("\\.", -1);
        if (pieces.length != 4 || !PREFIX.equals(pieces[0])) {
            throw invalid();
        }
        try {
            UUID id = UUID.fromString(pieces[1]);
            long issuedAt = Long.parseLong(pieces[2]);
            byte[] signature = Base64.getUrlDecoder().decode(pieces[3]);
            if (!id.toString().equals(pieces[1]) || issuedAt < 0 || !Long.toString(issuedAt).equals(pieces[2]) || signature.length == 0) {
                throw invalid();
            }
            return new Parts(id, issuedAt, signature);
        } catch (IllegalArgumentException exception) {
            throw invalid();
        }
    }

    private static AppException invalid() {
        return new AppException(ErrorCode.QR_CODE_INVALID);
    }
}
