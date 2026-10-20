package vn.unipass.clearing.adapter.web.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.util.UUID;

/** The passenger's own profile; the phone is shown in full to its owner. Source: SPECS Q-A41, Q-A49, docs/database/03-passenger-identity-entitlement.md §4.1. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PassengerProfileResponse(UUID passengerId, String fullName, LocalDate dateOfBirth, String gender,
        String preferredLanguage, String email, String phoneNumber, String verificationLevel) {
}
