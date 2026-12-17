package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

/**
 * One route's share of a tblPassAllocation window. Only CreatedAt (no other audit columns) — not a BaseEntity.
 * Source: V11 tblPassAllocationLine, docs/database/08-revenue-clearing.md §4.4.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPassAllocationLine")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassAllocationLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PassAllocationLineId", nullable = false, updatable = false)
    Long passAllocationLineId;

    @Column(name = "PassAllocationId", nullable = false)
    UUID passAllocationId;

    @Column(name = "RouteId", nullable = false)
    Integer routeId;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Column(name = "ModeId", nullable = false)
    Short modeId;

    @Column(name = "BoardingsCount", nullable = false)
    Integer boardingsCount;

    @Column(name = "TotalDistanceM", nullable = false)
    Long totalDistanceM;

    @Column(name = "BaseFareVndUsed", nullable = false)
    Integer baseFareVndUsed;

    @Column(name = "PerKmVndUsed", nullable = false)
    Integer perKmVndUsed;

    @Column(name = "WeightMilli", nullable = false)
    Long weightMilli;

    @Column(name = "AllocatedAmountVnd", nullable = false)
    Long allocatedAmountVnd;

    @Column(name = "RemainderRank")
    Short remainderRank;

    @CreationTimestamp
    @Column(name = "CreatedAt", nullable = false, updatable = false)
    OffsetDateTime createdAt;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
