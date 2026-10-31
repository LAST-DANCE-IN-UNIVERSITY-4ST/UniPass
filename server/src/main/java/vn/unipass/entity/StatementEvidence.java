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
 * A file the operator's accountant attached when disputing a statement. The file lives in storage; the row keeps its
 * key and hash. Source: V20 tblStatementEvidence, docs/database/08-revenue-clearing.md §4.14.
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

    @Column(name = "OperatorStatementId", nullable = false)
    UUID operatorStatementId;

    // Equals the statement's RunVersion (08 §4.14).
    @Column(name = "RunVersion", nullable = false)
    Short runVersion;

    @Column(name = "FileName", nullable = false, length = 255)
    String fileName;

    // application/pdf, image/png or image/jpeg (CK_tblStatementEvidence_ContentType, UNI-64 Q7).
    @Column(name = "ContentType", nullable = false, length = 50)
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
}
