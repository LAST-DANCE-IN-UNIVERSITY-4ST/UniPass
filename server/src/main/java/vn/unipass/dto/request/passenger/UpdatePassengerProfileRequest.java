package vn.unipass.dto.request.passenger;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** Passenger profile patch for entitlement job (UNI-100 Q3 a). DOB locked after first set. */
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdatePassengerProfileRequest {

    @NotNull
    @Past
    LocalDate dateOfBirth;
}
