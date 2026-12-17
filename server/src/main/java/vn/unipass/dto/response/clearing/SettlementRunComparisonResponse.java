package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.RevenueClass;

/**
 * What changed between two versions of a run, per organization, route and revenue class. Amounts only, in VND.
 * Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §13.1 mục 5, §8; .vibe/UNI-73/SPECS.md B18.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementRunComparisonResponse {

    @Schema(description = "Settlement run ID.")
    UUID settlementRunId;

    @Schema(description = "Run number CLR-<first day yyyyMMdd>-<3-digit counter>.", example = "CLR-20261001-001")
    String runNo;

    @Schema(description = "The earlier version.", example = "1")
    Short fromVersion;

    @Schema(description = "The later version.", example = "2")
    Short toVersion;

    @Schema(description = "One entry per organization, lowest id first. An operator's accountant sees only their own.")
    List<OrganizationChange> organizations;

    /** One organization: totals of both versions and the lines. */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class OrganizationChange {
        @Schema(description = "Organization ID.")
        Integer organizationId;
        @Schema(description = "Organization code.", example = "TRANSERCO")
        String organizationCode;
        @Schema(description = "Total of the earlier version, in VND, an integer.", example = "100000")
        Long fromTotalVnd;
        @Schema(description = "Total of the later version, in VND, an integer.", example = "120000")
        Long toTotalVnd;
        @Schema(description = "Later minus earlier, in VND. Negative when the amount fell.", example = "20000")
        Long deltaVnd;
        @Schema(description = "One entry per route and revenue class, lowest route first.")
        List<LineChange> lines;
    }

    /** One route and revenue class of an organization in both versions. */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class LineChange {
        @Schema(description = "Empty for an organization-level line.")
        Integer routeId;
        @Schema(description = "Route code, empty for an organization-level line.", example = "BUS_01")
        String routeCode;
        @Schema(description = "Route name, empty for an organization-level line.", example = "Tuyến buýt 01")
        String routeName;
        @Schema(description = "PASS_PRORATA (time-pass share) or SINGLE_RIDE (single-ride fares).", example = "PASS_PRORATA")
        RevenueClass revenueClass;
        @Schema(description = "Amount in the earlier version, 0 if the line was not there.", example = "100000")
        Long fromAmountVnd;
        @Schema(description = "Amount in the later version, 0 if the line is gone.", example = "120000")
        Long toAmountVnd;
        @Schema(description = "Later minus earlier, in VND, an integer.", example = "20000")
        Long deltaVnd;
    }
}
