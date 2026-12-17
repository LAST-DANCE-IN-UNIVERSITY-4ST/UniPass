package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A file attached to a decision: an operator's accountant on a statement, or an approver on a run (uploaded before the
 * decision, linked to the decision row once it is made). The file lives in storage; the row keeps its key and hash.
 * Exactly one of OperatorStatementId and SettlementRunId is set. Source: V20, V26 tblStatementEvidence,
 * docs/database/08-revenue-clearing.md §4.14; UNI-73 Q4.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblStatementEvidence")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StatementEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "StatementEvidenceId", nullable = false, updatable = false)
    Long statementEvidenceId;

    // Set for a statement file; empty for an approver's file (CK_tblStatementEvidence_Owner).
    @Column(name = "OperatorStatementId")
    UUID operatorStatementId;

    // Set for an approver's file; empty for a statement file.
    @Column(name = "SettlementRunId")
    UUID settlementRunId;

    // The decision this approver's file belongs to; empty while the file waits for the decision (V26).
    @Column(name = "SettlementApprovalId")
    Long settlementApprovalId;

    // Equals the statement's RunVersion (08 §4.14).
    @Column(name = "RunVersion", nullable = false)
    Short runVersion;

    @Column(name = "FileName", nullable = false, length = 255)
    String fileName;

    // PDF, DOCX, XLSX, CSV, PNG or JPEG (CK_tblStatementEvidence_ContentType, V26; UNI-73 Q5).
    @Column(name = "ContentType", nullable = false, length = 100)
    String contentType;

    @Column(name = "SizeBytes", nullable = false)
    Long sizeBytes;

    // Key in the storage, not an absolute path (08 §4.14).
    @Column(name = "StorageKey", nullable = false, length = 300)
    String storageKey;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "Sha256", nullable = false, length = 64)
    String sha256;

    @Column(name = "UploadedBy", nullable = false)
    UUID uploadedBy;

    @Column(name = "UploadedAt", nullable = false)
    OffsetDateTime uploadedAt;

    @CreationTimestamp
    @Column(name = "CreatedAt", nullable = false, updatable = false)
    OffsetDateTime createdAt;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
