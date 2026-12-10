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
import vn.unipass.repository.SubsidyJdbcRepository;
import vn.unipass.repository.SubsidyJdbcRepository.SubsidyLineDetail;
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
    SubsidyJdbcRepository subsidyJdbcRepository;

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
        Map<String, SubsidyLineDetail> freeDetails = subsidyDetailsOf(lines, true);
        Map<String, SubsidyLineDetail> ring1Details = subsidyDetailsOf(lines, false);
        Map<UUID, FreeHolders> holders = freeCardHoldersOf(freeDetails);

        return lines.stream().map(line -> {
            Organization org = organizations != null ? organizations.get(line.getOrganizationId()) : null;
            String orgCode = org != null ? org.getOrganizationCode() : null;

            String routeCode = null;
            String routeName = null;
            String ticketNo = null;
            String ticketName = null;
            String ticketProductCode = null;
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
                    ticketProductCode = detail.productCode();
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
            } else if (line.getSourceFreeCalcId() != null || line.getSourceRing1CalcId() != null) {
                // A state-paid line belongs to one monthly calculation, not to one ticket: every route of the month shares one code (UNI-99-ui §1J).
                boolean free = line.getSourceFreeCalcId() != null;
                UUID calcId = free ? line.getSourceFreeCalcId() : line.getSourceRing1CalcId();
                SubsidyLineDetail detail = (free ? freeDetails : ring1Details).get(subsidyKey(calcId, line.getRouteId()));
                String month = detail != null && detail.periodMonth() != null
                        ? detail.periodMonth().toString().substring(0, 7).replace("-", "") : calcId.toString().substring(0, 6).toUpperCase();
                ticketNo = (free ? "VMP-" : "VD1-") + month;
                ticketName = free ? "Vé miễn phí" : "Chuyến buýt miễn cước Vành đai 1";
                if (detail != null) {
                    aiBoardings = detail.boardings();
                    totalDistanceM = detail.distanceM();
                    if (free) {
                        FreeHolders calcHolders = holders.get(calcId);
                        passengerName = holderLabel(calcHolders == null ? null : calcHolders.all());
                        // The people who rode this route, listed like the riders of a single-ride line
                        List<String> routeHolders = calcHolders == null ? null : calcHolders.byRoute().get(line.getRouteId());
                        if (routeHolders != null && !routeHolders.isEmpty()) {
                            passengerNames = routeHolders;
                            passengerCount = routeHolders.size();
                        }
                    } else {
                        passengerName = "Hành khách chuyến miễn cước Vành đai 1";
                    }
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

            return settlementRunMapper.toLine(line, org, routeCode, routeName, ticketNo, ticketName, ticketProductCode, passengerName,
                    passengerNames, passengerCount, aiBoardings, totalDistanceM, unitPriceModeText);
        }).toList();
    }

    // Per-route figures of the free-ticket or Ring 1 calculations the lines come from, read in one call, none when no line has that source.
    private Map<String, SubsidyLineDetail> subsidyDetailsOf(List<SettlementLine> lines, boolean free) {
        List<UUID> calcIds = lines.stream()
                .map(line -> free ? line.getSourceFreeCalcId() : line.getSourceRing1CalcId())
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<SubsidyLineDetail> details = free ? subsidyJdbcRepository.freeLineDetails(calcIds) : subsidyJdbcRepository.ring1LineDetails(calcIds);
        Map<String, SubsidyLineDetail> byKey = new HashMap<>();
        details.forEach(detail -> byKey.put(subsidyKey(detail.calcId(), detail.routeId()), detail));
        return byKey;
    }

    // The holders of the free cards behind each free-ticket calculation: all of them, and those who rode each route; one read per month.
    private Map<UUID, FreeHolders> freeCardHoldersOf(Map<String, SubsidyLineDetail> freeDetails) {
        Map<UUID, FreeHolders> holders = new HashMap<>();
        freeDetails.values().stream()
                .filter(detail -> detail.periodMonth() != null)
                .forEach(detail -> holders.computeIfAbsent(detail.calcId(), id -> {
                    LocalDate from = detail.periodMonth();
                    LocalDate to = from.plusMonths(1).minusDays(1);
                    Map<Integer, List<String>> byRoute = new HashMap<>();
                    subsidyJdbcRepository.freeCardHoldersByRoute(from, to)
                            .forEach(holder -> byRoute.computeIfAbsent(holder.routeId(), r -> new java.util.ArrayList<>()).add(holder.fullName()));
                    return new FreeHolders(subsidyJdbcRepository.freeCardHolderNames(from, to), byRoute);
                }));
        return holders;
    }

    /** The free-card holders of one month: everyone counted, and the people who rode each route. */
    private record FreeHolders(List<String> all, Map<Integer, List<String>> byRoute) {}

    // The holder names shown on the free-ticket row: up to three names, then how many more; a generic label when none is known.
    private static String holderLabel(List<String> names) {
        if (names == null || names.isEmpty()) {
            return "Người dùng thẻ miễn phí";
        }
        if (names.size() <= 3) {
            return String.join(", ", names);
        }
        return String.join(", ", names.subList(0, 3)) + " và " + (names.size() - 3) + " người khác";
    }

    private static String subsidyKey(UUID calcId, Integer routeId) {
        return calcId + ":" + routeId;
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

