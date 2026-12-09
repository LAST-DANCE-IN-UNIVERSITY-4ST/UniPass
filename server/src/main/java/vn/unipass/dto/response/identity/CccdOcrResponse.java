package vn.unipass.dto.response.identity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Fields extracted from CCCD front/back photos via FPT.AI OCR.")
public class CccdOcrResponse {

    @Schema(description = "CCCD/CMND number.")
    String idNumber;

    @Schema(description = "Full name.")
    String fullName;

    @Schema(description = "Date of birth as returned by OCR (often dd/MM/yyyy).")
    String dateOfBirth;

    @Schema(description = "Sex / gender.")
    String sex;

    @Schema(description = "Nationality.")
    String nationality;

    @Schema(description = "Place of origin (quê quán).")
    String placeOfOrigin;

    @Schema(description = "Place of residence (thường trú).")
    String placeOfResidence;

    @Schema(description = "Issue date (mặt sau).")
    String issueDate;

    @Schema(description = "Issuing authority printed on the back (nơi cấp).")
    String placeOfIssue;

    @Schema(description = "Expiry date (doe).")
    String expiryDate;

    @Schema(description = "Identifying features (đặc điểm nhận dạng, mặt sau).")
    String features;

    @Schema(description = "Document side/type labels from OCR (debug).")
    String documentTypeFront;

    @Schema(description = "Document side/type labels from OCR (debug).")
    String documentTypeBack;
}
