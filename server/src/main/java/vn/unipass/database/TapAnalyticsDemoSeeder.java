package vn.unipass.database;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.UserAccount;
import vn.unipass.service.SystemLogService;

/**
 * Bulk taps and completed rides on the real demo network so the staff analytics dashboard has charts to exercise. Runs only when
 * {@code SEED_ANALYTICS_DEMO=true}. Needs {@link WalletDemoSeeder} passengers and {@link RealNetworkSeeder} routes. Idempotent:
 * rows carry {@code TripKey = ANALYTICS_DEMO} on taps; a second run does nothing.
 */
@Slf4j
@Component
@Order(95)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "unipass.seed.analytics-demo.enabled", havingValue = "true")
public class TapAnalyticsDemoSeeder implements ApplicationRunner {

    private static final String TRIP_KEY = "ANALYTICS_DEMO";
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final UUID SYSTEM = UserAccount.SYSTEM_ACCOUNT_ID;
    private static final String FARE_MEDIUM = "8005";

    private final JdbcTemplate jdbcTemplate;
    private final SystemLogService systemLogService;
    private final Clock clock;

    @Value("${unipass.seed.analytics-demo.days:30}")
    private int days;

    @Value("${unipass.seed.analytics-demo.pairs-per-day:25}")
    private int pairsPerDay;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        log.info("[TapAnalyticsDemoSeeder.run] days={} pairsPerDay={}", days, pairsPerDay);
        if (alreadySeeded()) {
            log.info("[TapAnalyticsDemoSeeder.run] ANALYTICS_DEMO data already present, skip");
            return;
        }
        if (queryPassengerExists(1) == null) {
            log.warn("[TapAnalyticsDemoSeeder.run] WalletDemoSeeder passengers missing (SEED_WALLET_DEMO?). Skip");
            return;
        }
        List<RouteBundle> routes = loadRoutes();
        if (routes.isEmpty()) {
            log.warn("[TapAnalyticsDemoSeeder.run] No METRO_2A/BRT_01 routes; start network seed first");
            return;
        }
        int deviceId = resolveDeviceId();
        ensureFareMediums();
        LocalDate today = LocalDate.now(clock.withZone(VN));
        Random rng = new Random(20251202L);
        long tapSeq = 1;
        int trips = 0;
        for (int dayOffset = 0; dayOffset < days; dayOffset++) {
            LocalDate businessDate = today.minusDays(dayOffset);
            for (int pair = 0; pair < pairsPerDay; pair++) {
                RouteBundle route = routes.get(rng.nextInt(routes.size()));
                UUID medium = fareMediumId(1 + rng.nextInt(3));
                UUID transitAccount = WalletDemoSeeder.transitAccountId(1 + rng.nextInt(3));
                int hour = pickHour(rng);
                int minute = rng.nextInt(60);
                OffsetDateTime boarded = businessDate.atTime(LocalTime.of(hour, minute)).atZone(VN).toOffsetDateTime();
                int originIdx = rng.nextInt(Math.max(1, route.stops().size() - 1));
                int destIdx = originIdx + 1 + rng.nextInt(Math.max(1, route.stops().size() - originIdx - 1));
                StopPoint origin = route.stops().get(originIdx);
                StopPoint dest = route.stops().get(destIdx);
                boolean denied = rng.nextInt(100) < 4;
                if (denied) {
                    insertAttempt(businessDate, deviceId, tapSeq++, boarded, route, origin, medium, transitAccount);
                    continue;
                }
                insertTap(businessDate, deviceId, tapSeq++, boarded, "IN", route, origin, medium, transitAccount);
                OffsetDateTime alighted = boarded.plusMinutes(12 + rng.nextInt(35));
                insertTap(businessDate, deviceId, tapSeq++, alighted, "OUT", route, dest, medium, transitAccount);
                long fare = route.modeId() == 2
                        ? (destIdx - originIdx <= 1 ? 8_595L : 18_625L)
                        : 5_700L;
                insertRide(businessDate, medium, transitAccount, route, origin, dest, boarded, alighted, "COMPLETED", fare);
                trips++;
            }
        }
        systemLogService.log("TapAnalyticsDemoSeeder", "run", "INFO",
                "Seeded " + trips + " rides over " + days + " days (" + TRIP_KEY + ")");
        log.info("[TapAnalyticsDemoSeeder.run] Done: {} ride rows, {} days", trips, days);
    }

    private boolean alreadySeeded() {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from tblTapEvent where TripKey = ?", Integer.class, TRIP_KEY);
        return count != null && count > 0;
    }

    private UUID queryPassengerExists(int pax) {
        List<UUID> ids = jdbcTemplate.queryForList(
                "select PassengerId from tblPassenger where PassengerId = ?",
                UUID.class,
                WalletDemoSeeder.passengerId(pax));
        return ids.isEmpty() ? null : ids.getFirst();
    }

    private int resolveDeviceId() {
        List<Integer> ids = jdbcTemplate.queryForList("select DeviceId from tblAfcDevice order by DeviceId limit 1", Integer.class);
        return ids.isEmpty() ? 1 : ids.getFirst();
    }

    private void ensureFareMediums() {
        for (int pax = 1; pax <= 3; pax++) {
            UUID mediumId = fareMediumId(pax);
            if (Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                    "select exists (select 1 from tblFareMedium where FareMediumId = ?)", Boolean.class, mediumId))) {
                continue;
            }
            byte[] tokenHash = new byte[32];
            new Random(pax).nextBytes(tokenHash);
            jdbcTemplate.update(
                    "insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, CreatedBy, UpdatedBy) "
                            + "values (?, ?, 'APP_QR', ?, 'ACTIVE', now(), ?, ?)",
                    mediumId,
                    WalletDemoSeeder.transitAccountId(pax),
                    tokenHash,
                    SYSTEM,
                    SYSTEM);
        }
    }

    private static UUID fareMediumId(int pax) {
        return UUID.fromString(String.format("00000000-0000-7000-%s-%012d", FARE_MEDIUM, pax));
    }

    private List<RouteBundle> loadRoutes() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                        select r.RouteId, r.ModeId, r.RouteCode, rv.RouteVariantId, ro.OrganizationId
                        from tblRoute r
                        join tblRouteVariant rv on rv.RouteId = r.RouteId and rv.DirectionCode = 'OUT'
                        join tblRouteOperator ro on ro.RouteId = r.RouteId
                            and ro.ValidFrom <= current_date
                            and (ro.ValidTo is null or ro.ValidTo > current_date)
                        where r.RouteCode in ('METRO_2A', 'BRT_01') and r.Status = 'ACTIVE'
                        """);
        List<RouteBundle> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            int variantId = ((Number) row.get("routevariantid")).intValue();
            List<StopPoint> stops = jdbcTemplate.query(
                    """
                            select s.StopId, s.StopName, rvs.SeqNo
                            from tblRouteVariantStop rvs
                            join tblStop s on s.StopId = rvs.StopId
                            where rvs.RouteVariantId = ?
                            order by rvs.SeqNo
                            """,
                    (rs, i) -> new StopPoint(rs.getInt("StopId"), rs.getString("StopName"), rs.getInt("SeqNo")),
                    variantId);
            if (stops.size() < 2) {
                continue;
            }
            out.add(new RouteBundle(
                    ((Number) row.get("routeid")).intValue(),
                    ((Number) row.get("modeid")).shortValue(),
                    (String) row.get("routecode"),
                    variantId,
                    ((Number) row.get("organizationid")).intValue(),
                    stops));
        }
        return out;
    }

    private static int pickHour(Random rng) {
        int bucket = rng.nextInt(100);
        if (bucket < 30) {
            return 7 + rng.nextInt(3);
        }
        if (bucket < 55) {
            return 17 + rng.nextInt(3);
        }
        return 6 + rng.nextInt(16);
    }

    private long insertTap(
            LocalDate businessDate,
            int deviceId,
            long deviceSeq,
            OffsetDateTime at,
            String type,
            RouteBundle route,
            StopPoint stop,
            UUID medium,
            UUID transitAccount) {
        return Optional.ofNullable(jdbcTemplate.queryForObject(
                        """
                                insert into tblTapEvent (BusinessDate, DeviceId, DeviceSeq, TappedAt, ReceivedAt, IsOffline, TapType,
                                FareMediumId, TransitAccountId, StopId, RouteVariantId, ResultCode, TripKey)
                                values (?, ?, ?, ?, ?, false, ?, ?, ?, ?, ?, 'ALLOW', ?) returning TapEventId
                                """,
                        Long.class,
                        businessDate,
                        deviceId,
                        deviceSeq,
                        at,
                        at,
                        type,
                        medium,
                        transitAccount,
                        stop.stopId(),
                        route.variantId(),
                        TRIP_KEY))
                .orElse(0L);
    }

    private void insertAttempt(
            LocalDate businessDate,
            int deviceId,
            long deviceSeq,
            OffsetDateTime at,
            RouteBundle route,
            StopPoint stop,
            UUID medium,
            UUID transitAccount) {
        jdbcTemplate.update(
                """
                        insert into tblTapAttempt (BusinessDate, AttemptedAt, DeviceId, DeviceSeq, TapType, RouteId, StopId,
                        FareMediumId, TransitAccountId, ResultCode, DenyReason)
                        values (?, ?, ?, ?, 'IN', ?, ?, ?, ?, 'DENIED_BALANCE', 'Demo refusal')
                        """,
                businessDate,
                at,
                deviceId,
                deviceSeq,
                route.routeId(),
                stop.stopId(),
                medium,
                transitAccount);
    }

    private void insertRide(
            LocalDate businessDate,
            UUID medium,
            UUID transitAccount,
            RouteBundle route,
            StopPoint origin,
            StopPoint dest,
            OffsetDateTime boarded,
            OffsetDateTime alighted,
            String status,
            Long fare) {
        jdbcTemplate.update(
                """
                        insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, CoverageType, RouteId, RouteVariantId,
                        OrganizationId, ModeId, OriginStopId, DestinationStopId, BoardedAt, AlightedAt, DistanceM, DistanceSource,
                        ExitInferred, FareAmountVnd, PaymentClass, Status, FareStatus, MatchingVersion)
                        values (?, ?, ?, 'STORED_VALUE', ?, ?, ?, ?, ?, ?, ?, ?, ?, 'TAP_PAIR', false, ?, 'ELECTRONIC', ?, ?, 1)
                        """,
                businessDate,
                medium,
                transitAccount,
                route.routeId(),
                route.variantId(),
                route.organizationId(),
                route.modeId(),
                origin.stopId(),
                dest == null ? null : dest.stopId(),
                boarded,
                alighted,
                dest == null ? 3000 : 6000,
                fare,
                status,
                fare == null ? "PENDING" : "CHARGED");
    }

    private record StopPoint(int stopId, String stopName, int sequenceNo) {}

    private record RouteBundle(
            int routeId,
            short modeId,
            String routeCode,
            int variantId,
            int organizationId,
            List<StopPoint> stops) {}
}