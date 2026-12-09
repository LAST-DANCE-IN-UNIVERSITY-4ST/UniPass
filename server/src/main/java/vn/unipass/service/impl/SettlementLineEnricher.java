package vn.unipass.service.impl;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vn.unipass.domain.clearing.SingleRideUsage;
import vn.unipass.dto.response.clearing.SettlementLineResponse;
import vn.unipass.entity.Organization;
import vn.unipass.entity.SettlementLine;
import vn.unipass.enums.RevenueClass;
import vn.unipass.mapper.SettlementRunMapper;
import vn.unipass.repository.PassAllocationJdbcRepository;
import vn.unipass.service.RideQuery;

/**
 * Enriches raw settlement lines with ticket details, passenger name, route breakdown and mode unit price.
 * Shared between SettlementRunService and OperatorStatementService (08 §4.9; UNI-69).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SettlementLineEnricher {

    SettlementRunMapper settlementRunMapper;
    PassAllocationJdbcRepository passAllocationJdbcRepository;
    RideQuery rideQuery;

    /**
     * Enriches lines for an operator statement with a single organization.
     */
    public List<SettlementLineResponse> enrich(List<SettlementLine> lines, Organization organization) {
        Map<Integer, Organization> orgMap = (organization != null && organization.getOrganizationId() != null)
                ? Map.of(organization.getOrganizationId(), organization)
                : Collections.emptyMap();
        return enrich(lines, orgMap);
    }

    /**
     * Enriches lines for a settlement run with multiple organizations.
     */
    public List<SettlementLineResponse> enrich(List<SettlementLine> lines, Map<Integer, Organization> organizations) {
        if (lines == null || lines.isEmpty()) {
            return Collections.emptyList();
        }

        List<UUID> allocationIds = lines.stream()
                .map(SettlementLine::getSourcePassAllocationId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<String, PassAllocationJdbcRepository.AllocationTicketDetail> ticketDetails = allocationIds.isEmpty()
                ? Collections.emptyMap()
                : passAllocationJdbcRepository.findTicketDetailsForAllocations(allocationIds);

        Map<SingleRideKey, SingleRideUsage> singleRideUsages = singleRideUsagesOf(lines);

        return lines.stream().map(line -> {
            Organization org = organizations != null ? organizations.get(line.getOrganizationId()) : null;
            String orgCode = org != null ? org.getOrganizationCode() : null;

            String routeCode = null;
            String routeName = null;
            String ticketNo = null;
            String ticketName = null;
            String passengerName = null;
            List<String> passengerNames = null;
            Integer passengerCount = null;
            Integer aiBoardings = null;
            Long totalDistanceM = null;
            Short modeId = null;
            Integer baseFareVndUsed = null;
            Integer perKmVndUsed = null;

            if (line.getSourcePassAllocationId() != null) {
                String key = line.getSourcePassAllocationId() + "_" + (line.getRouteId() != null ? line.getRouteId() : 0);
                PassAllocationJdbcRepository.AllocationTicketDetail detail = ticketDetails.get(key);
                if (detail == null) {
                    detail = ticketDetails.get(line.getSourcePassAllocationId().toString());
                }
                if (detail != null) {
                    ticketNo = (detail.ticketNo() != null && !detail.ticketNo().isEmpty())
                            ? detail.ticketNo()
                            : "TK-" + line.getSourcePassAllocationId().toString().substring(0, 8).toUpperCase();
                    ticketName = resolveTicketProductName(detail.productCode(), line.getRevenueClass());
                    passengerName = detail.passengerName();
                    routeCode = detail.routeCode();
                    routeName = detail.routeName();
                    modeId = detail.modeId();
                    baseFareVndUsed = detail.baseFareVndUsed();
                    perKmVndUsed = detail.perKmVndUsed();
                    if (detail.boardingsCount() != null && detail.boardingsCount() > 0) {
                        aiBoardings = detail.boardingsCount();
                    }
                    if (detail.totalDistanceM() != null && detail.totalDistanceM() > 0) {
                        totalDistanceM = detail.totalDistanceM();
                    }
                } else {
                    ticketNo = "TK-" + line.getSourcePassAllocationId().toString().substring(0, 8).toUpperCase();
                    ticketName = resolveTicketProductName(null, line.getRevenueClass());
                }
            } else if (line.getSourceRideBusinessDate() != null) {
                ticketNo = "VL-" + line.getSourceRideBusinessDate().toString().replace("-", "").substring(2);
                ticketName = "Vé lượt điện tử";
                passengerName = "Hành khách vé lượt";
                SingleRideUsage usage = singleRideUsages.get(new SingleRideKey(
                        line.getOrganizationId(), line.getRouteId(), line.getSourceRideBusinessDate()));
                if (usage != null) {
                    passengerNames = usage.passengerNames();
                    passengerCount = usage.passengerCount();
                    aiBoardings = usage.ridesCount();
                    totalDistanceM = usage.distanceM();
                    routeCode = usage.routeCode();
                    routeName = usage.routeName();
                }
            }

            String unitPriceModeText = formatUnitPriceModeText(
                    line.getRevenueClass(), modeId, orgCode, routeName, baseFareVndUsed, perKmVndUsed);

            return settlementRunMapper.toLine(line, org, routeCode, routeName, ticketNo, ticketName, passengerName,
                    passengerNames, passengerCount, aiBoardings, totalDistanceM, unitPriceModeText);
        }).toList();
    }

    // Rides, kilometres and route of the single-ride lines of this list, read in one call over their date range, none when the
    // list has no single-ride line. Source: UNI-84 SPECS B6, Q3, Q5, Q9; 08-revenue-clearing.md §6 step 2, Q83.
    private Map<SingleRideKey, SingleRideUsage> singleRideUsagesOf(List<SettlementLine> lines) {
        List<LocalDate> dates = lines.stream()
                .filter(line -> line.getSourcePassAllocationId() == null)
                .map(SettlementLine::getSourceRideBusinessDate)
                .filter(Objects::nonNull)
                .toList();
        if (dates.isEmpty()) {
            return Collections.emptyMap();
        }
        LocalDate from = Collections.min(dates);
        LocalDate to = Collections.max(dates);
        Map<SingleRideKey, SingleRideUsage> usages = new HashMap<>();
        rideQuery.singleRideUsages(from, to).forEach(usage -> usages.put(
                new SingleRideKey(usage.organizationId(), usage.routeId(), usage.businessDate()), usage));
        log.info("[SettlementLineEnricher.singleRideUsagesOf] {}..{} groups={}", from, to, usages.size());
        return usages;
    }

    /** The group a single-ride line stands for: organization, route and business date (Q83). */
    private record SingleRideKey(Integer organizationId, Integer routeId, LocalDate businessDate) {}

    /**
     * Formats unit price mode text dynamically from BaseFareVndUsed and PerKmVndUsed.
     * For deduction, cash offset, or adjustment lines, returns null since they do not carry transit fares.
     */
    private String formatUnitPriceModeText(RevenueClass revenueClass, Short modeId, String orgCode, String routeName,
            Integer baseFareVndUsed, Integer perKmVndUsed) {
        if (revenueClass == RevenueClass.DEDUCTION || revenueClass == RevenueClass.CASH_OFFSET || revenueClass == RevenueClass.ADJUSTMENT) {
            return null;
        }

        boolean isMetro = (orgCode != null && orgCode.contains("METRO"))
                || (modeId != null && modeId == 2)
                || (routeName != null && routeName.toLowerCase().contains("metro"));
        String modeLabel = isMetro ? "Metro" : "Bus";

        if (baseFareVndUsed != null && perKmVndUsed != null) {
            return String.format(Locale.GERMANY, "%s: %,dđ + %,dđ/km", modeLabel, baseFareVndUsed, perKmVndUsed);
        }

        // Default standard rates according to locked business rules (Metro: 8,000 + 850đ/km; Bus: 3,000 + 450đ/km)
        if (revenueClass == RevenueClass.SINGLE_RIDE || revenueClass == RevenueClass.PASS_PRORATA
                || revenueClass == RevenueClass.PASS_DIRECT || revenueClass == RevenueClass.FREE_IMPUTED
                || revenueClass == RevenueClass.RING1_SUBSIDY) {
            int defaultBase = isMetro ? 8_000 : 3_000;
            int defaultPerKm = isMetro ? 850 : 450;
            return String.format(Locale.GERMANY, "%s: %,dđ + %,dđ/km", modeLabel, defaultBase, defaultPerKm);
        }

        return null;
    }

    /**
     * Resolves product display name from catalog code or revenue class. Source: docs/database/04-fare-product-catalog.md §4.4.
     */
    public String resolveTicketProductName(String productCode, RevenueClass revenueClass) {
        if ("MULTI_MONTH".equalsIgnoreCase(productCode)) {
            return "Vé tháng liên thông đa phương thức";
        } else if ("MULTI_WEEK".equalsIgnoreCase(productCode)) {
            return "Vé tuần đa phương thức";
        } else if ("MULTI_DAY".equalsIgnoreCase(productCode)) {
            return "Vé ngày đa phương thức";
        } else if ("BUS_MONTH_MULTI_1M".equalsIgnoreCase(productCode)) {
            return "Vé tháng xe buýt liên tuyến";
        } else if ("BUS_MONTH_SINGLE_1M".equalsIgnoreCase(productCode) || revenueClass == RevenueClass.PASS_DIRECT) {
            return "Vé tháng xe buýt một tuyến";
        } else if (revenueClass == RevenueClass.SINGLE_RIDE) {
            return "Vé lượt điện tử";
        } else if (revenueClass == RevenueClass.FREE_IMPUTED) {
            return "Vé miễn phí / Ưu tiên";
        } else if (revenueClass == RevenueClass.RING1_SUBSIDY) {
            return "Miễn vé buýt Vành đai 1 (ngân sách thành phố)";
        }
        return "Vé tháng liên thông đa phương thức";
    }
}

