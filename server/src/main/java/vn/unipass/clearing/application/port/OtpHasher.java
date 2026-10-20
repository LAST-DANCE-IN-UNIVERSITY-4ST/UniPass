package vn.unipass.clearing.application.port;

import java.util.UUID;
import vn.unipass.clearing.domain.model.OtpPurpose;

/** Hashes OTP codes bound to their purpose and factor. Source: srs-01 UP-IAM-13, SPECS P9. */
public interface OtpHasher {

    /** Hashes a code for one purpose and one factor. Source: P9. */
    String hash(OtpPurpose purpose, UUID factorId, String code);

    /** Tells whether a code for this purpose and factor matches the stored hash. Source: P9. */
    boolean matches(OtpPurpose purpose, UUID factorId, String code, String storedHash);
}
