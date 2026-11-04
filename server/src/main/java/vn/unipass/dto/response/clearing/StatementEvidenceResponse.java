package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StatementEvidenceResponse {

    @Schema(description = "Evidence ID.", example = "1")
    Long statementEvidenceId;

    @Schema(description = "Operator Statement ID. Empty for an approver's file.")
    UUID operatorStatementId;
    @Schema(description = "Settlement run ID. Set for an approver's file, empty for a statement file.")
    UUID settlementRunId;
    @Schema(description = "The approval or rejection this file belongs to. Empty while the file waits for the decision.")
    Long settlementApprovalId;

    @Schema(description = "Run version when this evidence was attached.", example = "1")
    Short runVersion;

    @Schema(description = "Uploaded file name.", example = "doi-soat-thang-10.pdf")
    String fileName;

    @Schema(description = "MIME content type.", example = "application/pdf")
    String contentType;

    @Schema(description = "File size in bytes.", example = "102400")
    Long sizeBytes;

    @Schema(description = "SHA-256 hash of the file content in lower-case hex.", example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
    String sha256;

    @Schema(description = "User who uploaded the evidence.")
    UUID uploadedBy;

    @Schema(description = "Timestamp when the evidence was uploaded.")
    OffsetDateTime uploadedAt;
}

