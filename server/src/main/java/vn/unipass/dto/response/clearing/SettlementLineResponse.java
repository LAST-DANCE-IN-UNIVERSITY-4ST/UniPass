package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.FundingSource;
import vn.unipass.enums.RevenueClass;
import vn.unipass.enums.SettlementDirection;

/** One line of the current run version. Source: docs/database/08-revenue-clearing.md §4.9; UNI-66 Q8, Q11 (b). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementLineResponse {

    Long settlementLineId;

    UUID operatorStatementId;

    Integer organizationId;

    Integer routeId;

    @Schema(description = "PASS_PRORATA (time-pass share) or SINGLE_RIDE (single-ride fares of one day).", example = "PASS_PRORATA")
    RevenueClass revenueClass;

    @Schema(example = "PASSENGER_FARE")
    FundingSource fundingSource;

    @Schema(example = "CR")
    SettlementDirection direction;

    @Schema(description = "Amount, in VND, an integer, always above 0.", example = "216585")
    Long amountVnd;

    @Schema(description = "Allocation window behind a PASS_PRORATA line.")
    UUID sourcePassAllocationId;

    @Schema(description = "Business date of a SINGLE_RIDE line.", example = "2026-10-05")
    LocalDate sourceRideBusinessDate;
}
