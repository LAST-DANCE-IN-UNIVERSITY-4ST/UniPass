package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.AllocationBucket;
import vn.unipass.enums.PassAllocationStatus;

/** One calendar-month window of DTi for one time pass. Source: V11 tblPassAllocation, docs/database/08-revenue-clearing.md §4.3. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPassAllocation")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassAllocation extends BaseEntity {

    @Id
    @Column(name = "PassAllocationId", nullable = false, updatable = false)
    UUID passAllocationId;

    @Column(name = "PassengerTicketId", nullable = false)
    UUID passengerTicketId;

    @Column(name = "WindowStart", nullable = false)
    LocalDate windowStart;

    @Column(name = "WindowEnd", nullable = false)
    LocalDate windowEnd;

    @Column(name = "IsProvisional", nullable = false)
    Boolean isProvisional;

    @Column(name = "PricePaidVnd", nullable = false)
    Long pricePaidVnd;

    @Column(name = "TotalWeightMilli", nullable = false)
    Long totalWeightMilli;

    @Column(name = "FormulaVersion", nullable = false, length = 20)
    String formulaVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "AllocationBucket", nullable = false, length = 20)
    AllocationBucket allocationBucket;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 24)
    PassAllocationStatus status;

    @Column(name = "CalculatedAt")
    OffsetDateTime calculatedAt;

    @Column(name = "SettlementRunId")
    UUID settlementRunId;
}
