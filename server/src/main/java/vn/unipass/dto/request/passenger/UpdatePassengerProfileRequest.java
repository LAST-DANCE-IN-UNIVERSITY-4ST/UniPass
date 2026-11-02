package vn.unipass.dto.request.passenger;

import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** Passenger profile patch for entitlement job (UNI-100 Q3 a). */
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdatePassengerProfileRequest {

    LocalDate dateOfBirth;
}
