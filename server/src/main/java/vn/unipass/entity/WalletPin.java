package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.UpdateTimestamp;

/** The PIN a passenger must enter to top up the wallet (MoMo-style), 1-1 with tblTransitAccount. Source: V27; UNI-75 Q8. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblWalletPin")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class WalletPin {

    @Id
    @Column(name = "TransitAccountId", nullable = false)
    UUID transitAccountId;

    @Column(name = "PinHash", nullable = false, length = 100)
    String pinHash;

    @Column(name = "PinSetAt", nullable = false)
    OffsetDateTime pinSetAt;

    @Column(name = "FailedAttempts", nullable = false)
    Short failedAttempts;

    @Column(name = "LockedUntil")
    OffsetDateTime lockedUntil;

    @UpdateTimestamp
    @Column(name = "UpdatedAt", nullable = false)
    OffsetDateTime updatedAt;

    @Version
    @Column(name = "RowVersion", nullable = false)
    Integer rowVersion;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
