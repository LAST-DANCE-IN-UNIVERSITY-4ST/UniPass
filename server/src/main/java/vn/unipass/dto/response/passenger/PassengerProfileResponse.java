package vn.unipass.dto.response.passenger;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Builder;

/** The passenger's own profile. The phone is shown masked, never in full. Source: UNI-90 profile screen. */
@Builder
public record PassengerProfileResponse(
        @Schema(description = "Full name, taken from the citizen ID once verified") String fullName,
        @Schema(description = "Date of birth, null until set; locked once set") LocalDate dateOfBirth,
        @Schema(description = "MALE, FEMALE, OTHER or null") String gender,
        @Schema(description = "Login email, not editable here") String email,
        @Schema(description = "Phone with all but the last 3 digits masked, null when none", example = "*******678") String phoneMasked,
        @Schema(description = "vi or en") String preferredLanguage,
        @Schema(description = "NONE, EMAIL_OTP, PHONE_OTP, EKYC_ID or COUNTER_VERIFIED") String verificationLevel) {
}
