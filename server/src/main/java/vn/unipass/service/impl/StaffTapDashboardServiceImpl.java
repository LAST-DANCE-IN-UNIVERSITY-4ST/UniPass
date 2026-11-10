package vn.unipass.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.DailyPoint;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.Highlights;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.HourPoint;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.ModePoint;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.RoutePoint;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.TodayKpi;
import vn.unipass.entity.Organization;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.StaffTapDashboardJdbcRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.StaffTapDashboardService;
import vn.unipass.service.SystemLogService;

/**
 * Aggregates tap/ride facts for staff overview.
 * Operator orgs (TRANSERCO/BUS, METRO) are locked to their mode.
 * FMC / other orgs may filter ALL | BUS | METRO.
 * Source: docs/database/07-afc-events-rides.md; docs/database/01-iam-rbac.md DataScope.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffTapDashboardServiceImpl implements StaffTapDashboardService {

    private static final ZoneId HANOI = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int DEFAULT_DAYS = 14;
    private static final int MAX_DAYS = 90;
    private static final int TOP_ROUTES = 8;
    /** Seed ModeId: BUS=1, METRO=2 (V18__fare_catalog_seed). */
    private static final short MODE_BUS = 1;
    private static final short MODE_METRO = 2;

    StaffTapDashboardJdbcRepository repository;
    OrganizationRepository organizationRepository;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public StaffTapDashboardResponse load(LocalDate fromInclusive, LocalDate toInclusive, String modeFilter) {
        LocalDate today = LocalDate.now(HANOI);
        LocalDate to = toInclusive == null ? today : toInclusive;
        if (to.isAfter(today)) {
            to = today;
        }
        LocalDate from = fromInclusive == null ? to.minusDays(DEFAULT_DAYS - 1L) : fromInclusive;
        if (from.isAfter(to)) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        long span = ChronoUnit.DAYS.between(from, to) + 1;
        if (span > MAX_DAYS) {
            from = to.minusDays(MAX_DAYS - 1L);
            span = MAX_DAYS;
        }

        DashboardScope orgScope = resolveOrgScope();
        boolean modeFilterAllowed = orgScope.modeId() == null;
        DashboardScope scope = modeFilterAllowed ? applyModeFilter(modeFilter) : orgScope;
        Short modeId = scope.modeId();

        TodayKpi period = repository.loadPeriodKpi(from, to, modeId);
        List<DailyPoint> daily = repository.loadDaily(from, to, modeId);
        List<RoutePoint> topRoutes = repository.loadTopRoutes(from, to, TOP_ROUTES, modeId);
        List<HourPoint> hourly = repository.loadHourlyTaps(from, to, modeId);
        List<ModePoint> byMode = repository.loadByMode(from, to, modeId);

        DailyPoint busiestDay = daily.stream()
                .max(Comparator.comparingLong(DailyPoint::getRides)
                        .thenComparing(DailyPoint::getDate))
                .orElse(null);
        RoutePoint busiestRoute = topRoutes.isEmpty() ? null : topRoutes.getFirst();
        HourPoint peakHour = hourly.stream()
                .max(Comparator.comparingLong(HourPoint::getTapCount)
                        .thenComparingInt(HourPoint::getHour))
                .filter(h -> h.getTapCount() > 0)
                .orElse(null);

        Highlights highlights = Highlights.builder()
                .busiestDay(busiestDay == null || busiestDay.getRides() == 0 ? null : busiestDay.getDate())
                .busiestDayRides(busiestDay == null ? 0 : busiestDay.getRides())
                .busiestRouteCode(busiestRoute == null ? null : busiestRoute.getRouteCode())
                .busiestRouteName(busiestRoute == null ? null : busiestRoute.getRouteName())
                .busiestRouteRides(busiestRoute == null ? 0 : busiestRoute.getRideCount())
                .peakHour(peakHour == null ? null : peakHour.getHour())
                .peakHourTaps(peakHour == null ? 0 : peakHour.getTapCount())
                .build();

        log.info("[StaffTapDashboardService.load] from={} to={} days={} scope={} filterAllowed={} tapIn={}",
                from, to, span, scope.scopeCode(), modeFilterAllowed, period.getTapIn());
        systemLogService.log("StaffTapDashboardService", "load", "INFO",
                "from=" + from + " to=" + to + " scope=" + scope.scopeCode());

        return StaffTapDashboardResponse.builder()
                .asOfDate(to)
                .fromDate(from)
                .toDate(to)
                .days((int) span)
                .scopeCode(scope.scopeCode())
                .scopeLabel(scope.scopeLabel())
                .organizationCode(orgScope.organizationCode())
                .modeFilterAllowed(modeFilterAllowed)
                .today(period)
                .daily(daily)
                .topRoutes(topRoutes)
                .hourly(hourly)
                .byMode(byMode)
                .highlights(highlights)
                .build();
    }

    /** Operator staff locked to BUS/METRO; FMC and others → ALL (filter allowed). */
    private DashboardScope resolveOrgScope() {
        Integer organizationId = currentUserService.currentOrganizationId();
        if (organizationId == null) {
            return DashboardScope.all();
        }
        return organizationRepository.findById(organizationId)
                .map(this::scopeForOrganization)
                .orElseGet(DashboardScope::all);
    }

    private DashboardScope scopeForOrganization(Organization org) {
        String type = org.getOrganizationType() == null ? "" : org.getOrganizationType();
        String code = org.getOrganizationCode() == null ? "" : org.getOrganizationCode();
        if ("BUS_OPERATOR".equals(type) || "TRANSERCO".equalsIgnoreCase(code)) {
            return new DashboardScope("BUS", "Xe buýt (" + code + ")", code, MODE_BUS);
        }
        if ("METRO_OPERATOR".equals(type) || "METRO".equalsIgnoreCase(code)) {
            return new DashboardScope("METRO", "Metro (" + code + ")", code, MODE_METRO);
        }
        return DashboardScope.all();
    }

    private static DashboardScope applyModeFilter(String modeFilter) {
        String mode = modeFilter == null ? "" : modeFilter.strip().toUpperCase(Locale.ROOT);
        if ("BUS".equals(mode)) {
            return new DashboardScope("BUS", "Xe buýt", null, MODE_BUS);
        }
        if ("METRO".equals(mode)) {
            return new DashboardScope("METRO", "Metro", null, MODE_METRO);
        }
        return DashboardScope.all();
    }

    private record DashboardScope(String scopeCode, String scopeLabel, String organizationCode, Short modeId) {
        static DashboardScope all() {
            return new DashboardScope("ALL", "Toàn mạng (bus + metro)", null, null);
        }
    }
}
