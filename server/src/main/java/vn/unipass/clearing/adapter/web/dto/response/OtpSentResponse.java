package vn.unipass.clearing.adapter.web.dto.response;

import java.time.Instant;

/** A registration OTP was sent; it expires at this time. Source: srs-01 UP-IAM-18, UP-IAM-13. */
public record OtpSentResponse(Instant otpExpiresAt) {
}
