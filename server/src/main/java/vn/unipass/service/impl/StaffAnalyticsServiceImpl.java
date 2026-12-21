package vn.unipass.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.RideProperties;
import vn.unipass.domain.ride.StaffAnalyticsFilter;
import vn.unipass.domain.ride.StaffExceptionColumnFilter;
import vn.unipass.domain.ride.StaffRouteColumnFilter;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.RouteShare;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.StopCount;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.TrendPoint;
import vn.unipass.dto.response.dashboard.StaffExceptionFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffExceptionResponse;
import vn.unipass.dto.response.dashboard.StaffRouteFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffStopTapFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffStopTapTrendResponse;
import vn.unipass.dto.response.dashboard.StaffJourneyResponse;
import vn.unipass.dto.response.dashboard.StaffTapEventResponse;
import vn.unipass.entity.Organization;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.StaffAnalyticsJdbcRepository;
import vn.unipass.repository.StaffAnalyticsJdbcRepository.ExceptionRow;
import vn.unipass.repository.StaffAnalyticsJdbcRepository.IntermodalCounts;
import vn.unipass.repository.StaffAnalyticsJdbcRepository.RideRow;
import vn.unipass.repository.StaffAnalyticsJdbcRepository.TapRow;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.StaffAnalyticsService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.SpendingPeriodCalculator;

/** See {@link StaffAnalyticsService}. Source: .vibe/UNI-89 SPECS 4.11; docs/database/07-afc-events-rides.md; 01-iam-rbac.md DataScope. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffAnalyticsServiceImpl implements StaffAnalyticsService {

    private static final ZoneId HANOI = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int MAX_DAYS = 90;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_PAGE = 10_000;
    private static final java.util.Set<String> STATUSES = java.util.Set.of("COMPLETED", "IN_PROGRESS", "OVERDUE", "INFERRED", "OTHER");
    private static final java.util.Set<String> COVERAGE_TYPES =
            java.util.Set.of("STORED_VALUE", "TIME_PASS", "SINGLE_TICKET", "FREE_ENTITLEMENT", "UNPAID");
    private static final java.util.Set<String> TAP_TYPES = java.util.Set.of("IN", "OUT");
    private static final java.util.Set<String> TAP_RESULTS = java.util.Set.of("ALLOW", "DENIED");
    private static final int TOP_STOPS = 10;
    private static final int TOP_ROUTES = 8;
    private static final int TOP_PAIRS = 10;
    private static final java.util.Set<String> EXCEPTION_KINDS =
            java.util.Set.of("TAP_DENIED", "RIDE_OVERDUE", "RIDE_EXIT_INFERRED", "FRAUD_ALERT");
    private static final java.util.Set<String> EXCEPTION_SORTS =
            java.util.Set.of("KIND", "OCCURREDAT", "OCCURRED_AT", "ROUTECODE", "ROUTE_CODE", "STOPNAME", "STOP_NAME", "DETAIL");
    private static final java.util.Set<String> ROUTE_SORTS =
            java.util.Set.of("ROUTECODE", "ROUTENAME", "MODECODE", "RIDES", "FAREVND");
    private static final java.util.Set<String> STOP_TAP_TYPES = java.util.Set.of("IN", "OUT");
    /** Seed ModeId: BUS = 1, METRO = 2 (V18__fare_catalog_seed). */
    private static final short MODE_BUS = 1;
    private static final short MODE_METRO = 2;

    StaffAnalyticsJdbcRepository repository;
    OrganizationRepository organizationRepository;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    RideProperties rideProperties;
    Clock clock;

    /** What the staff member may see: a scope label, whether they may pick the mode, and the mode they are locked to (null = both). */
    private record Scope(String code, String label, boolean modeFilterAllowed, Short lockedModeId) {
    }

    @Override
    @Transactional(readOnly = true)
    public StaffAnalyticsResponse overview(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        LocalDate[] before = SpendingPeriodCalculator.previousWindow(filter.from(), filter.to());
        OffsetDateTime cutoff = overdueCutoff();
        boolean byHour = filter.from().equals(filter.to());
        log.info("[StaffAnalyticsService.overview] from={} to={} scope={} routes={} stops={}", filter.from(), filter.to(), scope.code(),
                filter.routeIds(), filter.stopIds());
        systemLogService.log("StaffAnalyticsService", "overview", "INFO", "from=" + filter.from() + " to=" + filter.to() + " scope=" + scope.code());
        int windowMinutes = rideProperties.intermodalWindowMinutes();
        // Only staff with network access may correlate rides across operators (UNI-89 Q23).
        IntermodalCounts transfers = scope.lockedModeId() == null
                ? repository.intermodalCounts(filter, before[0], windowMinutes)
                : new IntermodalCounts(0, 0);
        return new StaffAnalyticsResponse(scope.code(), scope.label(), scope.modeFilterAllowed(), filter.from(), filter.to(), before[0],
                before[1], byHour ? "HOUR" : "DAY", HANOI.getId(), OffsetDateTime.now(clock), rideProperties.maxOpenHours(), windowMinutes,
                repository.totals(filter, cutoff, transfers.current()),
                repository.totals(filter.withPeriod(before[0], before[1]), cutoff, transfers.previous()),
                repository.trend(filter, byHour), repository.fareTrend(filter, byHour), repository.heatmap(filter), repository.topStops(filter, "IN", TOP_STOPS),
                repository.topStops(filter, "OUT", TOP_STOPS), repository.byMode(filter), repository.byPassengerGroup(filter),
                repository.topRoutes(filter, TOP_ROUTES), repository.topPairs(filter, TOP_PAIRS));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StaffJourneyResponse> journeys(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId,
            String status, String passengerGroup, List<String> routeCodes, List<String> coverageTypes, int page, int size) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        int safePage = Math.min(Math.max(page, 0), MAX_PAGE);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        OffsetDateTime cutoff = overdueCutoff();
        String statusFilter = oneOf(status, STATUSES);
        String groupFilter = trimmedUpper(passengerGroup);
        List<String> routeCodeFilter = trimmedDistinct(routeCodes);
        List<String> coverageFilter = manyOf(coverageTypes, COVERAGE_TYPES);
        var result = repository.rides(filter, statusFilter, cutoff, groupFilter, routeCodeFilter, coverageFilter, safeSize, safePage * safeSize);
        List<StaffJourneyResponse> items = result.items().stream().map(row -> journeyRow(row, cutoff)).toList();
        log.info("[StaffAnalyticsService.journeys] page={} size={} total={} passengerGroup={}", safePage, safeSize, result.total(), groupFilter);
        return page(items, safePage, safeSize, result.total());
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> journeyRouteCodes(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId, String passengerGroup) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        return repository.journeyRouteCodes(filter, trimmedUpper(passengerGroup));
    }

    @Override
    @Transactional(readOnly = true)
    public StaffJourneyResponse.Detail journey(long rideId) {
        Scope scope = scope(null);
        RideRow row = repository.rideById(rideId, scope.lockedModeId()).orElseThrow(() -> {
            log.warn("[StaffAnalyticsService.journey] ride {} not found in scope {}", rideId, scope.code());
            return new AppException(ErrorCode.RIDE_NOT_FOUND);
        });
        List<StaffJourneyResponse.TapRow> taps = repository.tapsOfRide(row).stream()
                .map(tap -> new StaffJourneyResponse.TapRow(tap.source(), tap.tapEventId(), tap.tapType(), tap.tappedAt(), tap.resultCode(), tap.denyReason(),
                        tap.offline(), tap.stopName(), tap.deviceSerial()))
                .toList();
        systemLogService.log("StaffAnalyticsService", "journey", "INFO", "ride=" + rideId);
        return new StaffJourneyResponse.Detail(journeyRow(row, overdueCutoff()), row.heldAmountVnd(), row.releasedAmountVnd(), row.distanceM(), taps);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StaffTapEventResponse> taps(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, List<Integer> stopIds,
            List<Integer> deviceIds, List<String> types, List<String> results, int page, int size) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopIds, deviceIds, scope);
        int safePage = Math.min(Math.max(page, 0), MAX_PAGE);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        List<String> typeFilter = manyOf(types, TAP_TYPES);
        List<String> resultFilter = manyOf(results, TAP_RESULTS);
        long total = repository.countTaps(filter, typeFilter, resultFilter);
        List<StaffTapEventResponse> items = repository.taps(filter, typeFilter, resultFilter, safeSize, safePage * safeSize).stream()
                .map(StaffAnalyticsServiceImpl::tapResponse)
                .toList();
        log.info("[StaffAnalyticsService.taps] page={} size={} total={}", safePage, safeSize, total);
        return page(items, safePage, safeSize, total);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StaffExceptionResponse> exceptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId,
            List<String> kinds, List<String> routeCodes, List<String> stopNames, List<String> details, List<LocalDate> businessDates,
            LocalDate occurredFrom, LocalDate occurredTo, String sortBy, String sortDir, int page, int size) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        StaffExceptionColumnFilter columnFilter = exceptionColumnFilter(filter, kinds, routeCodes, stopNames, details, businessDates, occurredFrom, occurredTo);
        OffsetDateTime cutoff = overdueCutoff();
        boolean includeFraud = includeFraudAlerts(scope, filter);
        String normalizedSortBy = normalizeSortBy(sortBy);
        String normalizedSortDir = normalizeSortDir(sortDir);
        int safePage = Math.min(Math.max(page, 0), MAX_PAGE);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        long total = repository.countExceptions(filter, columnFilter, includeFraud, cutoff);
        List<StaffExceptionResponse> items = repository.exceptions(filter, columnFilter, includeFraud, cutoff, normalizedSortBy, normalizedSortDir,
                        safeSize, safePage * safeSize).stream()
                .map(StaffAnalyticsServiceImpl::exceptionResponse)
                .toList();
        log.info("[StaffAnalyticsService.exceptions] page={} size={} total={} includeFraud={}", safePage, safeSize, total, includeFraud);
        return page(items, safePage, safeSize, total);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Long> exceptionSummary(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId,
            List<String> routeCodes, List<String> stopNames, List<String> details, List<LocalDate> businessDates,
            LocalDate occurredFrom, LocalDate occurredTo) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        StaffExceptionColumnFilter columnFilter = exceptionColumnFilter(filter, List.of(), routeCodes, stopNames, details, businessDates, occurredFrom, occurredTo);
        Map<String, Long> counts = repository.countExceptionsByKind(filter, columnFilter, includeFraudAlerts(scope, filter), overdueCutoff());
        return EXCEPTION_KINDS.stream().collect(Collectors.toMap(kind -> kind, kind -> counts.getOrDefault(kind, 0L)));
    }

    @Override
    @Transactional(readOnly = true)
    public StaffExceptionFilterOptionsResponse exceptionFilterOptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        boolean includeFraud = includeFraudAlerts(scope, filter);
        return repository.exceptionFilterOptions(filter, includeFraud, overdueCutoff());
    }

    private static boolean includeFraudAlerts(Scope scope, StaffAnalyticsFilter filter) {
        return scope.lockedModeId() == null && filter.routeIds().isEmpty() && filter.stopIds().isEmpty() && filter.modeId() == null;
    }

    private static StaffExceptionColumnFilter exceptionColumnFilter(StaffAnalyticsFilter filter, List<String> kinds, List<String> routeCodes,
            List<String> stopNames, List<String> details, List<LocalDate> businessDates, LocalDate occurredFrom, LocalDate occurredTo) {
        if (occurredFrom != null && occurredTo != null && occurredFrom.isAfter(occurredTo)) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        if (occurredFrom != null && occurredFrom.isBefore(filter.from())) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        if (occurredTo != null && occurredTo.isAfter(filter.to())) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        List<String> kindFilter = manyOf(kinds, EXCEPTION_KINDS);
        return new StaffExceptionColumnFilter(kindFilter, copyStrings(routeCodes), copyStrings(stopNames), copyStrings(details),
                businessDates == null ? List.of() : List.copyOf(businessDates), occurredFrom, occurredTo);
    }

    private static List<String> copyStrings(List<String> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private static String normalizeSortBy(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "occurredAt";
        }
        String normalized = sortBy.strip().toUpperCase(Locale.ROOT).replace("-", "_");
        if (!EXCEPTION_SORTS.contains(normalized)) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        return sortBy.strip();
    }

    private static String normalizeSortDir(String sortDir) {
        if (sortDir == null || sortDir.isBlank()) {
            return "desc";
        }
        String normal = sortDir.strip().toLowerCase(Locale.ROOT);
        if (!"asc".equals(normal) && !"desc".equals(normal)) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        return normal;
    }

    private static StaffExceptionResponse exceptionResponse(ExceptionRow row) {
        return new StaffExceptionResponse(row.kind(), row.occurredAt(), row.rideId(), row.routeCode(), row.stopName(), row.deviceSerial(), row.detail());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RouteShare> routes(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId, List<String> modeCodes,
            List<String> routeCodes, List<String> routeNames, List<LocalDate> businessDates, LocalDate businessDateFrom, LocalDate businessDateTo,
            String sortBy, String sortDir, int page, int size) {
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope(mode));
        List<LocalDate> dates = businessDates == null ? List.of() : List.copyOf(businessDates);
        if ((businessDateFrom != null && businessDateFrom.isBefore(filter.from()))
                || (businessDateTo != null && businessDateTo.isAfter(filter.to()))
                || (businessDateFrom != null && businessDateTo != null && businessDateFrom.isAfter(businessDateTo))) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        for (LocalDate date : dates) {
            if (date.isBefore(filter.from()) || date.isAfter(filter.to())) {
                throw new AppException(ErrorCode.INVALID_KEY);
            }
        }

        // Explicit column dates take precedence over the optional range.
        if (dates.isEmpty()) {
            filter = filter.withPeriod(businessDateFrom == null ? filter.from() : businessDateFrom,
                    businessDateTo == null ? filter.to() : businessDateTo);
        }
        var columns = new StaffRouteColumnFilter(copyStrings(modeCodes), copyStrings(routeCodes), copyStrings(routeNames), dates);
        String sortField = oneOf(sortBy, ROUTE_SORTS);
        String direction = normalizeSortDir(sortDir);
        int safePage = Math.min(Math.max(page, 0), MAX_PAGE);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);

        var result = repository.routeStats(filter, columns, sortField, direction, safeSize, safePage * safeSize);
        log.info("[StaffAnalyticsService.routes] page={} size={} total={}", safePage, safeSize, result.total());
        return page(result.items(), safePage, safeSize, result.total());
    }

    @Override
    @Transactional(readOnly = true)
    public StaffRouteFilterOptionsResponse routeFilterOptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        return repository.routeFilterOptions(filter);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StopCount> topBusiestStops(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId, int limit) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        int safeLimit = limit < 1 ? 10 : Math.min(limit, MAX_PAGE_SIZE);
        return repository.topBusiestStops(filter, safeLimit);
    }

    @Override
    @Transactional(readOnly = true)
    public StaffStopTapTrendResponse stopTapTrend(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer dashboardStopId,
            int stopId, List<String> tapTypes, List<LocalDate> businessDates) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, dashboardStopId, scope);
        StopCount stop = repository.stopSummary(filter, stopId).orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
        List<String> typeFilter = manyOf(tapTypes, STOP_TAP_TYPES);
        List<LocalDate> dateFilter = businessDates == null ? List.of() : List.copyOf(businessDates);
        boolean byHour = ChronoUnit.DAYS.between(filter.from(), filter.to()) == 0;
        List<TrendPoint> trend = repository.stopTapTrend(filter, stopId, typeFilter, dateFilter, byHour);
        long[] totals = repository.stopTapTotals(filter, stopId, typeFilter, dateFilter);
        return new StaffStopTapTrendResponse(stop.stopId(), stop.stopCode(), stop.stopName(), byHour ? "HOUR" : "DAY", totals[0], totals[1], trend);
    }

    @Override
    @Transactional(readOnly = true)
    public StaffStopTapFilterOptionsResponse stopTapFilterOptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds,
            Integer dashboardStopId, int stopId) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, dashboardStopId, scope);
        repository.stopSummary(filter, stopId).orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
        return new StaffStopTapFilterOptionsResponse(List.of("IN", "OUT"), repository.stopTapBusinessDates(filter, stopId));
    }

    // Normalises the period and the mode: default today, at most 90 days, no future day; an operator's own mode wins over the request.
    private StaffAnalyticsFilter filter(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId, Scope scope) {
        return filter(from, to, mode, routeIds, stopId == null ? List.of() : List.of(stopId), List.of(), scope);
    }

    private StaffAnalyticsFilter filter(
            LocalDate from, LocalDate to, String mode, List<Integer> routeIds, List<Integer> stopIds, List<Integer> deviceIds, Scope scope) {
        LocalDate today = LocalDate.now(clock.withZone(HANOI));
        LocalDate end = to == null ? today : (to.isAfter(today) ? today : to);
        LocalDate start = from == null ? end : from;
        if (start.isAfter(end)) {
            log.warn("[StaffAnalyticsService] from {} is after to {}", start, end);
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        if (ChronoUnit.DAYS.between(start, end) + 1 > MAX_DAYS) {
            start = end.minusDays(MAX_DAYS - 1L);
        }
        Short modeId = scope.lockedModeId() != null ? scope.lockedModeId() : modeIdOf(mode);
        return new StaffAnalyticsFilter(
                start,
                end,
                modeId,
                routeIds == null ? List.of() : List.copyOf(routeIds),
                stopIds == null ? List.of() : List.copyOf(stopIds),
                deviceIds == null ? List.of() : List.copyOf(deviceIds));
    }

    private static String trimmedUpper(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip().toUpperCase(Locale.ROOT);
    }

    private static List<String> trimmedDistinct(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String value : values) {
            if (value == null || value.isBlank()) {
                continue;
            }
            String normal = value.strip();
            if (!out.contains(normal)) {
                out.add(normal);
            }
        }
        return List.copyOf(out);
    }

    // A filter value must be one of the known values; a blank one means no filter, anything else is 400 INVALID_KEY.
    private static String oneOf(String value, java.util.Set<String> allowed) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normal = value.strip().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normal)) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        return normal;
    }

    // Each value must be one of the known values; blank entries are skipped; anything else is 400 INVALID_KEY.
    private static List<String> manyOf(List<String> values, java.util.Set<String> allowed) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String value : values) {
            if (value == null || value.isBlank()) {
                continue;
            }
            String normal = value.strip().toUpperCase(Locale.ROOT);
            if (!allowed.contains(normal)) {
                throw new AppException(ErrorCode.INVALID_KEY);
            }
            if (!out.contains(normal)) {
                out.add(normal);
            }
        }
        return List.copyOf(out);
    }

    private OffsetDateTime overdueCutoff() {
        return OffsetDateTime.now(clock).minusHours(rideProperties.maxOpenHours());
    }

    private static Short modeIdOf(String mode) {
        String value = mode == null ? "" : mode.strip().toUpperCase(Locale.ROOT);
        if ("BUS".equals(value)) {
            return MODE_BUS;
        }
        if ("METRO".equals(value)) {
            return MODE_METRO;
        }
        return null;
    }

    // Operator staff are locked to their own mode; the Fare Management Center and others see both and may filter.
    private Scope scope(String mode) {
        Integer organizationId = currentUserService.currentOrganizationId();
        Scope locked = organizationId == null ? null
                : organizationRepository.findById(organizationId).map(StaffAnalyticsServiceImpl::lockedScope).orElse(null);
        if (locked != null) {
            return locked;
        }
        Short modeId = modeIdOf(mode);
        if (modeId != null && modeId == MODE_BUS) {
            return new Scope("BUS", "Xe buýt", true, null);
        }
        if (modeId != null && modeId == MODE_METRO) {
            return new Scope("METRO", "Metro", true, null);
        }
        return new Scope("ALL", "Toàn mạng (bus + metro)", true, null);
    }

    private static Scope lockedScope(Organization org) {
        String type = org.getOrganizationType() == null ? "" : org.getOrganizationType();
        String code = org.getOrganizationCode() == null ? "" : org.getOrganizationCode();
        if ("BUS_OPERATOR".equals(type) || "TRANSERCO".equalsIgnoreCase(code)) {
            return new Scope("BUS", "Xe buýt (" + code + ")", false, MODE_BUS);
        }
        if ("METRO_OPERATOR".equals(type) || "METRO".equalsIgnoreCase(code)) {
            return new Scope("METRO", "Metro (" + code + ")", false, MODE_METRO);
        }
        return null;
    }

    // One ride for staff: the passenger is masked, the status is the journey status of the screen.
    private StaffJourneyResponse journeyRow(RideRow row, OffsetDateTime cutoff) {
        Long minutes = row.alightedAt() == null ? null : Duration.between(row.boardedAt(), row.alightedAt()).toMinutes();
        return new StaffJourneyResponse(row.rideId(), row.businessDate(), mask(row.passengerId()), row.modeId() == MODE_METRO ? "METRO" : "BUS",
                row.routeCode(), row.routeName(), row.originStopName(), row.destinationStopName(), row.boardedAt(), row.alightedAt(), minutes,
                row.fareAmountVnd(), row.coverageType(), journeyStatus(row.status(), row.boardedAt(), cutoff));
    }

    private static String journeyStatus(String status, OffsetDateTime boardedAt, OffsetDateTime cutoff) {
        return switch (status) {
            case "COMPLETED" -> "COMPLETED";
            case "EXIT_INFERRED" -> "INFERRED";
            case "OPEN" -> boardedAt.isBefore(cutoff) ? "OVERDUE" : "IN_PROGRESS";
            default -> "OTHER";
        };
    }

    // 'UP-••••1A2B': the last four characters of the passenger id, nothing else (UNI-89 Q23).
    private static String mask(UUID passengerId) {
        if (passengerId == null) {
            return null;
        }
        String compact = passengerId.toString().replace("-", "").toUpperCase(Locale.ROOT);
        return "UP-••••" + compact.substring(compact.length() - 4);
    }

    private static StaffTapEventResponse tapResponse(TapRow tap) {
        return new StaffTapEventResponse(tap.source(), tap.tapEventId(), tap.tapType(), tap.tappedAt(), tap.resultCode(), tap.denyReason(), tap.offline(),
                tap.routeCode(), tap.stopName(), tap.deviceSerial());
    }

    private static <T> PageResponse<T> page(List<T> items, int page, int size, long total) {
        return PageResponse.<T>builder().page(page).size(size).totalElements(total).totalPages((int) Math.ceil(total / (double) size))
                .items(items).build();
    }
}
