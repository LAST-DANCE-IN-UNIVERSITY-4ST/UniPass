package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.FareMediumStatus;
import vn.unipass.enums.MediumType;

/**
 * One way to pass a gate, pointing at a transit account. The id is assigned by the code because the TokenHash of a virtual
 * card is computed from it. Source: V07 tblFareMedium, docs/database/05-account-wallet.md §4.3.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblFareMedium")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FareMedium extends BaseEntity {

    @Id
    @Column(name = "FareMediumId", nullable = false, updatable = false)
    UUID fareMediumId;

    @Column(name = "TransitAccountId")
    UUID transitAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "MediumType", nullable = false, length = 15)
    MediumType mediumType;

    // HMAC of the UID or token; the raw value is never stored (05 §4.3).
    @Column(name = "TokenHash", nullable = false)
    byte[] tokenHash;

    @Column(name = "TokenLast4", length = 4)
    String tokenLast4;

    @Column(name = "KeyRef", length = 80)
    String keyRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 10)
    FareMediumStatus status;

    @Column(name = "IssuedAt", nullable = false)
    OffsetDateTime issuedAt;

    @Column(name = "ExpiresAt")
    OffsetDateTime expiresAt;

    @Column(name = "BlockedAt")
    OffsetDateTime blockedAt;

    @Column(name = "BlockReason", length = 200)
    String blockReason;
}
