package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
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

    @Schema(description = "Ticket number / code from ticket sales or pass allocation.", example = "TK-202610-001")
    String ticketNo;

    @Schema(description = "Product / ticket name.", example = "Vé tháng liên thông đa phương thức")
    String ticketName;

    @Schema(description = "Ticket owner full name.", example = "Nguyễn Văn An")
    String passengerName;

    @Schema(description = "Single-ride lines only: full names of at most three riders of the rides behind the line, one entry per "
            + "person, in the order of each rider's first ride. Empty when the riders are unknown or all guests.", nullable = true)
    List<String> passengerNames;

    @Schema(description = "Single-ride lines only: number of riders behind the line, a ride with no passenger counting as one guest. "
            + "More than the size of passengerNames when others are not listed. Null for other lines.", example = "5", nullable = true)
    Integer passengerCount;

    @Schema(description = "Catalog code of the ticket product behind a pass line: MULTI_DAY, MULTI_WEEK or MULTI_MONTH. Null for every other line.",
            example = "MULTI_WEEK", nullable = true)
    String ticketProductCode;

    @Schema(description = "Route code. Null when the line has no route figure.", example = "02", nullable = true)
    String routeCode;

    @Schema(description = "Route display name. Null when the line has no route figure.", example = "Tuyến 02: Bác Cổ - BX Yên Nghĩa",
            nullable = true)
    String routeName;

    @Schema(description = "Operator organization code.", example = "TRANSERCO")
    String organizationCode;

    @Schema(description = "Operator organization display name.", example = "Tổng Công ty Vận tải Hà Nội (Transerco)")
    String organizationName;

    @Schema(description = "Number of boardings / tap-ins on this route (ai). For a single-ride line it is the number of rides "
            + "behind the line. Null when no figure exists.", example = "16", nullable = true)
    Integer aiBoardings;

    @Schema(description = "Total distance in metres on this route (bi), an integer. For a single-ride line it is the sum of the "
            + "metres the rides recorded (0 when they recorded 0 m); null when no ride recorded a distance. For a pass line it is "
            + "null when the allocation recorded no distance.", example = "22000", nullable = true)
    Long totalDistanceM;

    @Schema(description = "Unit price according to transit mode.", example = "Bus: 3.000đ + 450đ/km")
    String unitPriceModeText;
}
