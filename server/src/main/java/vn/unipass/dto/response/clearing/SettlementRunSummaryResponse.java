package vn.unipass.dto.response.clearing;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.SettlementPeriodType;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.enums.SettlementRunType;

/**
 * The header and totals of one settlement run. Source: docs/database/08-revenue-clearing.md §4.8; UNI-66 Q11.
 * Fields that are null are left out of the JSON: an operator accountant gets the header only (UNI-73 Q18).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementRunSummaryResponse {

    UUID settlementRunId;

    @Schema(description = "Run number CLR-<first day yyyyMMdd>-<3-digit counter>.", example = "CLR-20261001-001")
    String runNo;

    @Schema(description = "Always REGULAR in this release.", example = "REGULAR")
    SettlementRunType runType;

    @Schema(description = "Always MONTHLY in this release.", example = "MONTHLY")
    SettlementPeriodType periodType;

    @Schema(description = "First day of the period.", example = "2026-10-01")
    LocalDate periodStart;

    @Schema(description = "Last day of the period, included.", example = "2026-10-31")
    LocalDate periodEnd;

    @Schema(description = "Version of the run; 1 until the run is recalculated.", example = "1")
    Short runVersion;

    @Schema(description = "DRAFT when created, CALCULATED after the calculation.", example = "CALCULATED")
    SettlementRunStatus status;

    @Schema(description = "Sum of the statements' gross revenue, in VND, an integer. Left out for an operator accountant.", example = "300000")
    Long totalGrossRevenueVnd;

    @Schema(description = "State subsidy, in VND, an integer. Always 0 in this release.", example = "0")
    Long totalSubsidyVnd;

    @Schema(description = "Cash the operators kept, in VND, an integer. Always 0 in this release.", example = "0")
    Long totalCashCollectedVnd;

    @Schema(description = "Deductions, in VND, an integer. Always 0 in this release.", example = "0")
    Long totalDeductionVnd;

    @Schema(description = "Sum of the statements' net payable, in VND, an integer.", example = "300000")
    Long totalNetPayableVnd;

    @Schema(description = "SHA-256 (hex) of the allocation and ride ids the run took. 64 zeros until the run is calculated.",
            example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
    String inputDataHash;

    @Schema(description = "Formula version of the run.", example = "DTI_QD3316_2025_v1")
    String formulaVersion;

    @Schema(description = "The maker: the user who created the run, the only one allowed to calculate it.")
    UUID calculatedBy;

    @Schema(description = "When the run was calculated; empty while DRAFT.")
    OffsetDateTime calculatedAt;

    @Schema(description = "Notes or latest rejection reason.")
    String notes;

    OffsetDateTime createdAt;

    @Schema(description = "Whether voiding a run is switched on (SETTLEMENT_RUN_VOID_ENABLED). Set on the runs of a list; "
            + "the screen hides the VOID runs while it is false.", example = "true")
    Boolean voidEnabled;
}
