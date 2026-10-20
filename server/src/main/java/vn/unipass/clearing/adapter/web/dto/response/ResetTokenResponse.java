package vn.unipass.clearing.adapter.web.dto.response;

import java.time.Instant;

/** The reset code was correct; send this token with the new password before it expires. Source: SPECS §4.11 (B42, Q-A51). */
public record ResetTokenResponse(String resetToken, Instant expiresAt) {
}
