package vn.unipass.entity;

import java.time.OffsetDateTime;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** A legal document a fare or an entitlement rests on, read only. Source: docs/database/06-fare-catalog.md (tblLegalDocument); UNI-90 Q14. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblLegalDocument")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LegalDocument {

    @Id
    @Column(name = "LegalDocumentId", nullable = false, updatable = false)
    Integer legalDocumentId;

    @Column(name = "DocumentCode", nullable = false, length = 40)
    String documentCode;

    @Column(name = "DocumentNo", length = 60)
    String documentNo;

    @Column(name = "Title", nullable = false, length = 300)
    String title;

    @Column(name = "IssuingBody", nullable = false, length = 150)
    String issuingBody;

    @Column(name = "EffectiveDate")
    LocalDate effectiveDate;

    @Column(name = "DocumentStatus", nullable = false, length = 12)
    String documentStatus;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
