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
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.RideProperties;
import vn.unipass.domain.ride.StaffAnalyticsFilter;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse;
import vn.unipass.dto.response.dashboard.StaffExceptionResponse;
import vn.unipass.dto.response.dashboard.StaffJourneyResponse;
import vn.unipass.dto.response.dashboard.StaffTapEventResponse;
import vn.unipass.entity.Organization;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.StaffAnalyticsJdbcRepository;
import vn.unipass.repository.StaffAnalyticsJdbcRepository.AlertRow;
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
    private static final java.util.Set<String> TAP_TYPES = java.util.Set.of("IN", "OUT");
    private static final java.util.Set<String> TAP_RESULTS = java.util.Set.of("ALLOW", "DENIED");
    private static final int TOP_STOPS = 10;
    private static final int TOP_ROUTES = 8;
    private static final int TOP_PAIRS = 10;
    private static final int EXCEPTION_PART = 50;
    private static final int EXCEPTION_MAX = 100;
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
        return new StaffAnalyticsResponse(scope.code(), scope.label(), scope.modeFilterAllowed(), filter.from(), filter.to(), before[0],
                before[1], byHour ? "HOUR" : "DAY", HANOI.getId(), OffsetDateTime.now(clock), rideProperties.maxOpenHours(),
                repository.totals(filter, cutoff), repository.totals(filter.withPeriod(before[0], before[1]), cutoff),
                repository.trend(filter, byHour), repository.heatmap(filter), repository.topStops(filter, "IN", TOP_STOPS),
                repository.topStops(filter, "OUT", TOP_STOPS), repository.byMode(filter), repository.topRoutes(filter, TOP_ROUTES),
                repository.topPairs(filter, TOP_PAIRS));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StaffJourneyResponse> journeys(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId,
            String status, int page, int size) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        int safePage = Math.min(Math.max(page, 0), MAX_PAGE);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        OffsetDateTime cutoff = overdueCutoff();
        String statusFilter = oneOf(status, STATUSES);
        long total = repository.countRides(filter, statusFilter, cutoff);
        List<StaffJourneyResponse> items = repository.rides(filter, statusFilter, cutoff, safeSize, safePage * safeSize).stream()
                .map(row -> journeyRow(row, cutoff))
                .toList();
        log.info("[StaffAnalyticsService.journeys] page={} size={} total={}", safePage, safeSize, total);
        return page(items, safePage, safeSize, total);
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
    public List<StaffExceptionResponse> exceptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId) {
        Scope scope = scope(mode);
        StaffAnalyticsFilter filter = filter(from, to, mode, routeIds, stopId, scope);
        OffsetDateTime cutoff = overdueCutoff();
        List<StaffExceptionResponse> all = new ArrayList<>();
        for (TapRow tap : repository.taps(filter, List.of(), List.of("DENIED"), EXCEPTION_PART, 0)) {
            all.add(new StaffExceptionResponse("TAP_DENIED", tap.tappedAt(), null, tap.routeCode(), tap.stopName(), tap.deviceSerial(),
                    tap.denyReason() == null || tap.denyReason().isBlank() ? tap.resultCode() : tap.denyReason()));
        }
        for (RideRow ride : repository.rides(filter, "OVERDUE", cutoff, EXCEPTION_PART, 0)) {
            all.add(new StaffExceptionResponse("RIDE_OVERDUE", ride.boardedAt(), ride.rideId(), ride.routeCode(), ride.originStopName(), null, null));
        }
        for (RideRow ride : repository.rides(filter, "INFERRED", cutoff, EXCEPTION_PART, 0)) {
            all.add(new StaffExceptionResponse("RIDE_EXIT_INFERRED", ride.boardedAt(), ride.rideId(), ride.routeCode(), ride.originStopName(), null, null));
        }
        // Fraud alerts carry no route, so only staff of the whole network read them, and only when no route or stop filter narrows the page.
        if (scope.lockedModeId() == null && filter.routeIds().isEmpty() && filter.stopIds().isEmpty() && filter.modeId() == null) {
            for (AlertRow alert : repository.fraudAlerts(filter.from(), filter.to(), EXCEPTION_PART)) {
                all.add(new StaffExceptionResponse("FRAUD_ALERT", alert.createdAt(), null, null, null, null, alert.alertType() + " · " + alert.severity()));
            }
        }
        List<StaffExceptionResponse> sorted = all.stream()
                .sorted(Comparator.comparing(StaffExceptionResponse::occurredAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(EXCEPTION_MAX)
                .toList();
        log.info("[StaffAnalyticsService.exceptions] items={}", sorted.size());
        return sorted;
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
