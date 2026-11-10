package vn.unipass.dto.response.entitlement;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Structured OCR fields for entitlement evidence. AI never writes money. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "OCR fields parsed from entitlement proof images; shape depends on entitlementCode.")
public class EntitlementOcrResponse {

    String entitlementCode;

    String documentType;

    String fullName;

    String dateOfBirth;

    /** Student id / certificate number / employee code depending on type. */
    String issuerReference;

    /** School / UBND / company / issuing body. */
    String issuerName;

    String facultyOrMajor;

    String courseOrExpiry;

    String householdAddress;

    String certificateNumber;

    String issuingAuthority;

    String effectiveYear;

    String disabilityLevel;

    String meritCategory;

    String companyOrZoneName;

    String employeeCode;

    String confirmationValidTo;
}
