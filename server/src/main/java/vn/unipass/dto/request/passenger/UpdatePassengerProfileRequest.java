package vn.unipass.dto.request.passenger;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/**
 * Passenger profile patch: send only the fields to change. The date of birth is locked after it is first set. The name belongs to
 * the citizen ID and is not editable here. An empty phoneNumber or gender removes that value. Source: UNI-90 profile screen;
 * UNI-100 Q3 a (date of birth).
 */
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdatePassengerProfileRequest {

    @Schema(description = "Date of birth; accepted once, then locked", example = "1990-05-17")
    @Past
    LocalDate dateOfBirth;

    @Schema(description = "MALE, FEMALE or OTHER; empty removes it", example = "FEMALE")
    @Pattern(regexp = "^(MALE|FEMALE|OTHER)?$", message = "GENDER_INVALID")
    String gender;

    @Schema(description = "Contact phone, 9 to 11 digits; empty removes it", example = "0912345678")
    @Pattern(regexp = "^(\\d{9,11})?$", message = "PHONE_NUMBER_INVALID")
    String phoneNumber;

    @Schema(description = "Preferred language: vi or en", example = "vi")
    @Pattern(regexp = "^(vi|en)?$", message = "LANGUAGE_INVALID")
    String preferredLanguage;
}
