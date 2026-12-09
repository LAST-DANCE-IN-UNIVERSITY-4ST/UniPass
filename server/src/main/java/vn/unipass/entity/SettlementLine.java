package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.unipass.enums.FundingSource;
import vn.unipass.enums.RevenueClass;
import vn.unipass.enums.SettlementDirection;

/**
 * One amount of a run version for one organization, route and revenue class. Append-only: never deleted, figures never
 * change, the only change is setting its statement once, to a statement of the same run, version and organization; no
 * line is added while the run awaits or passed approval (V20 TRG_tblSettlementLine_Lock, UNI-64 Q14, Q18, Q19).
 * Source: V11 and V20 tblSettlementLine, docs/database/08-revenue-clearing.md §4.9.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblSettlementLine")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "SettlementLineId", nullable = false, updatable = false)
    Long settlementLineId;

    @Column(name = "SettlementRunId", nullable = false)
    UUID settlementRunId;

    @Column(name = "RunVersion", nullable = false)
    Short runVersion;

    // Set once the statement of the organization is built (08 §4.9).
    @Column(name = "OperatorStatementId")
    UUID operatorStatementId;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    // Empty for an organization-level line (08 §4.9).
    @Column(name = "RouteId")
    Integer routeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "RevenueClass", nullable = false, length = 25)
    RevenueClass revenueClass;

    @Enumerated(EnumType.STRING)
    @Column(name = "FundingSource", nullable = false, length = 20)
    FundingSource fundingSource;

    // char(2) in V11: the CHAR type code keeps schema validation (ddl-auto=validate) satisfied.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "Direction", nullable = false, length = 2)
    SettlementDirection direction;

    // Always > 0; the direction carries the sign (CK_tblSettlementLine_Amount).
    @Column(name = "AmountVnd", nullable = false)
    Long amountVnd;

    @Column(name = "SourcePassAllocationId")
    UUID sourcePassAllocationId;

    @Column(name = "SourceFreeCalcId")
    UUID sourceFreeCalcId;

    // The Ring 1 month behind a RING1_SUBSIDY line (V57, UNI-99).
    @Column(name = "SourceRing1CalcId")
    UUID sourceRing1CalcId;

    // Business date of a SINGLE_RIDE line: one line per organization, route and day (UNI-55 Q83).
    @Column(name = "SourceRideBusinessDate")
    LocalDate sourceRideBusinessDate;

    @Column(name = "DeductionRuleId")
    Integer deductionRuleId;

    @Column(name = "Description", length = 300)
    String description;

    @CreationTimestamp
    @Column(name = "CreatedAt", nullable = false, updatable = false)
    OffsetDateTime createdAt;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
