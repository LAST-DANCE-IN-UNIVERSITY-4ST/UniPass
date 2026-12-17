package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.UpdateTimestamp;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblAccountBalance")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AccountBalance {

    @Id
    @Column(name = "TransitAccountId", nullable = false)
    UUID transitAccountId;

    @Column(name = "BalanceVnd", nullable = false)
    Long balanceVnd;

    @Column(name = "OverdraftLimitVnd", nullable = false)
    Long overdraftLimitVnd;

    @Column(name = "LastLedgerEntryId")
    Long lastLedgerEntryId;

    @UpdateTimestamp
    @Column(name = "UpdatedAt", nullable = false)
    OffsetDateTime updatedAt;

    @Version
    @Column(name = "RowVersion", nullable = false)
    // Null for a new entity, so Spring Data persists it. A default of 1 made save() merge and fail.
    Integer rowVersion;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
