package vn.unipass.clearing.application.usecase;

import java.time.Instant;
import vn.unipass.clearing.application.port.AccessTokenIssuer.AccessToken;

/** Outcome of a correct password: staff wait for the mail OTP, passengers get a token. Source: SPECS Q-A13.2, N4, B21. */
public sealed interface SignInResult {

    /** Staff must enter the OTP sent to their mail before a token is issued. Source: Q-A13.2. */
    record OtpRequired(Instant otpExpiresAt) implements SignInResult {
    }

    /** Signed in: the access token. Source: UP-IAM-14. */
    record SignedIn(AccessToken token) implements SignInResult {
    }
}
