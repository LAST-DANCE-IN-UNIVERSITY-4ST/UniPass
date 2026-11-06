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

    @Schema(description = "Ticket number / code from ticket sales or pass allocation.", example = "TK-202610-001")
    String ticketNo;

    @Schema(description = "Product / ticket name.", example = "Vé tháng liên thông đa phương thức")
    String ticketName;

    @Schema(description = "Ticket owner full name.", example = "Nguyễn Văn An")
    String passengerName;

    @Schema(description = "Route code.", example = "02")
    String routeCode;

    @Schema(description = "Route display name.", example = "Tuyến 02: Bác Cổ - BX Yên Nghĩa")
    String routeName;

    @Schema(description = "Operator organization code.", example = "TRANSERCO")
    String organizationCode;

    @Schema(description = "Operator organization display name.", example = "Tổng Công ty Vận tải Hà Nội (Transerco)")
    String organizationName;

    @Schema(description = "Number of boardings / tap-ins on this route (ai).", example = "16")
    Integer aiBoardings;

    @Schema(description = "Total distance in metres on this route (bi), an integer.", example = "22000")
    Long totalDistanceM;

    @Schema(description = "Unit price according to transit mode.", example = "Bus: 3.000đ + 450đ/km")
    String unitPriceModeText;
}
