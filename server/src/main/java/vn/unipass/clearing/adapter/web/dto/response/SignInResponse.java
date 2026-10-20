package vn.unipass.clearing.adapter.web.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

/**
 * Sign-in answer: either an OTP is required (staff, with its expiry) or the access token with its expiry.
 * Absent fields are left out of the JSON. Source: SPECS P10, Q-A13.2, N4, srs-01 UP-IAM-14.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SignInResponse(boolean otpRequired, Instant otpExpiresAt, String accessToken, Instant expiresAt) {

    /** Staff must now enter the mail OTP. Source: Q-A13.2. */
    public static SignInResponse otpRequired(Instant otpExpiresAt) {
        return new SignInResponse(true, otpExpiresAt, null, null);
    }

    /** Signed in with a token. Source: UP-IAM-14. */
    public static SignInResponse signedIn(String accessToken, Instant expiresAt) {
        return new SignInResponse(false, null, accessToken, expiresAt);
    }
}
