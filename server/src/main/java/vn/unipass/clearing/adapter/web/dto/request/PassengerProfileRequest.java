package vn.unipass.clearing.adapter.web.dto.request;

import java.time.LocalDate;

/**
 * Body of PUT /auth/me/profile (sign-up step 4 and later edits). Contacts are not here; extra JSON fields are ignored.
 * The rules are checked in the domain so the error names the field. Source: SPECS Q-A41, Q-A49.
 */
public record PassengerProfileRequest(String fullName, LocalDate dateOfBirth, String gender, String preferredLanguage) {
}
