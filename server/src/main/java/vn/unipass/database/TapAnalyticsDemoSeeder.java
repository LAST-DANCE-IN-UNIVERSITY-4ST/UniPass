package vn.unipass.database;

import java.time.Clock;
import java.time.DayOfWeek;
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
 * Bulk taps and rides on the demo network so staff analytics / ride history look busy. Runs when
 * {@code SEED_ANALYTICS_DEMO=true}. Needs {@link WalletDemoSeeder} and network seed. Idempotent via
 * {@code TripKey = ANALYTICS_DEMO_V3} on taps (V3 = all city/BRT/metro routes, higher volume, overdue/inferred rides).
 */
@Slf4j
@Component
@Order(95)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "unipass.seed.analytics-demo.enabled", havingValue = "true")
public class TapAnalyticsDemoSeeder implements ApplicationRunner {

    private static final String TRIP_KEY = "ANALYTICS_DEMO_V3";
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final UUID SYSTEM = UserAccount.SYSTEM_ACCOUNT_ID;
    private static final String FARE_MEDIUM = "8005";

    private final JdbcTemplate jdbcTemplate;
    private final SystemLogService systemLogService;
    private final Clock clock;

    @Value("${unipass.seed.analytics-demo.days:90}")
    private int days;

    @Value("${unipass.seed.analytics-demo.pairs-per-day:100}")
    private int pairsPerDay;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        log.info("[TapAnalyticsDemoSeeder.run] days={} pairsPerDay={} key={}", days, pairsPerDay, TRIP_KEY);
        if (alreadySeeded()) {
            log.info("[TapAnalyticsDemoSeeder.run] {} already present, skip", TRIP_KEY);
            return;
        }
        if (queryPassengerExists(1) == null) {
            log.warn("[TapAnalyticsDemoSeeder.run] WalletDemoSeeder passengers missing (SEED_WALLET_DEMO?). Skip");
            return;
        }
        List<RouteBundle> routes = loadRoutes();
        if (routes.isEmpty()) {
            log.warn("[TapAnalyticsDemoSeeder.run] No city/BRT/metro routes; start network seed first");
            return;
        }
        int deviceId = resolveDeviceId();
        ensureFareMediums();
        LocalDate today = LocalDate.now(clock.withZone(VN));
        Random rng = new Random(20251203L);
        long tapSeq = 1;
        int completed = 0;
        int denied = 0;
        for (int dayOffset = days - 1; dayOffset >= 0; dayOffset--) {
            LocalDate businessDate = today.minusDays(dayOffset);
            int dayPairs = pairsForDay(businessDate, rng);
            for (int pair = 0; pair < dayPairs; pair++) {
                RouteBundle route = pickRoute(routes, businessDate, rng);
                int pax = 1 + rng.nextInt(3);
                UUID medium = fareMediumId(pax);
                UUID transitAccount = WalletDemoSeeder.transitAccountId(pax);
                int hour = pickHour(businessDate, rng);
                int minute = rng.nextInt(60);
                OffsetDateTime boarded = businessDate.atTime(LocalTime.of(hour, minute)).atZone(VN).toOffsetDateTime();
                OdPair od = pickOd(route, businessDate, hour, rng);
                if (rng.nextInt(100) < 7) {
                    insertAttempt(businessDate, deviceId, tapSeq++, boarded, route, od.origin(), medium, transitAccount);
                    denied++;
                    continue;
                }
                insertTap(businessDate, deviceId, tapSeq++, boarded, "IN", route, od.origin(), medium, transitAccount);
                OffsetDateTime alighted = boarded.plusMinutes(8 + rng.nextInt(42));
                insertTap(businessDate, deviceId, tapSeq++, alighted, "OUT", route, od.dest(), medium, transitAccount);
                long fare = fareOf(route, od.originIdx(), od.destIdx());
                insertRide(businessDate, medium, transitAccount, route, od.origin(), od.dest(), boarded, alighted, "COMPLETED", fare);
                completed++;
            }
        }
        int overdue = seedOverdueOpen(routes, today, rng, deviceId, tapSeq);
        tapSeq += overdue;
        int inferred = seedExitInferred(routes, today, rng, deviceId, tapSeq);
        systemLogService.log(
                "TapAnalyticsDemoSeeder",
                "run",
                "INFO",
                "Seeded " + completed + " completed + " + overdue + " overdue + " + inferred
                        + " inferred, " + denied + " denies (" + TRIP_KEY + ")");
        log.info(
                "[TapAnalyticsDemoSeeder.run] Done: completed={} overdue={} inferred={} denied={} days={}",
                completed,
                overdue,
                inferred,
                denied,
                days);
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
                        where r.RouteKind in ('BUS_CITY', 'BUS_BRT', 'METRO_LINE')
                          and r.Status = 'ACTIVE'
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

    /** Weekdays denser; weekend lighter but longer hops later. */
    private int pairsForDay(LocalDate date, Random rng) {
        DayOfWeek dow = date.getDayOfWeek();
        boolean weekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
        int base = weekend ? Math.max(12, pairsPerDay / 2) : pairsPerDay;
        // Mon/Fri busier for charts
        if (dow == DayOfWeek.MONDAY || dow == DayOfWeek.FRIDAY) {
            base = (int) (base * 1.25);
        }
        return base + rng.nextInt(Math.max(1, base / 5));
    }

    private static RouteBundle pickRoute(List<RouteBundle> routes, LocalDate date, Random rng) {
        if (routes.size() == 1) {
            return routes.getFirst();
        }
        // Weekday mornings prefer metro; weekends prefer bus a bit more — visible mode mix by day
        DayOfWeek dow = date.getDayOfWeek();
        boolean weekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
        List<RouteBundle> metro = routes.stream().filter(r -> r.modeId() == 2).toList();
        List<RouteBundle> bus = routes.stream().filter(r -> r.modeId() != 2).toList();
        int roll = rng.nextInt(100);
        if (!weekend && roll < 60 && !metro.isEmpty()) {
            return metro.get(rng.nextInt(metro.size()));
        }
        if (weekend && roll < 55 && !bus.isEmpty()) {
            return bus.get(rng.nextInt(bus.size()));
        }
        return routes.get(rng.nextInt(routes.size()));
    }

    /**
     * Origin ≠ destination always. Weekday+hour patterns so lists/maps differ by day:
     * morning early→late, evening mid→end (or late→mid), weekend long hops, midday short hops.
     * Stops stay in route order (destIdx &gt; originIdx) for distance demo.
     */
    private static OdPair pickOd(RouteBundle route, LocalDate date, int hour, Random rng) {
        int n = route.stops().size();
        DayOfWeek dow = date.getDayOfWeek();
        boolean weekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
        int originIdx;
        int destIdx;
        if (!weekend && hour >= 6 && hour <= 9) {
            originIdx = rng.nextInt(Math.max(1, n / 3));
            int from = Math.max(originIdx + 1, n / 2);
            destIdx = from + rng.nextInt(Math.max(1, n - from));
        } else if (!weekend && hour >= 16 && hour <= 20) {
            // Evening: different OD band than morning (mid → end) so charts shift by daypart
            originIdx = Math.max(0, n / 3 + rng.nextInt(Math.max(1, n / 3)));
            destIdx = Math.min(n - 1, originIdx + 1 + rng.nextInt(Math.max(1, n - originIdx - 1)));
        } else if (weekend) {
            originIdx = rng.nextInt(Math.max(1, n / 2));
            int minSpan = Math.max(2, n / 4);
            destIdx = Math.min(n - 1, originIdx + minSpan + rng.nextInt(Math.max(1, n - originIdx - minSpan)));
        } else if (dow == DayOfWeek.WEDNESDAY || dow == DayOfWeek.THURSDAY) {
            // Mid-week: prefer middle-of-line pairs (different from Mon/Fri peaks)
            originIdx = Math.max(0, n / 4 + rng.nextInt(Math.max(1, n / 4)));
            destIdx = Math.min(n - 1, originIdx + 1 + rng.nextInt(Math.max(1, n / 3)));
        } else {
            originIdx = rng.nextInt(Math.max(1, n - 1));
            destIdx = originIdx + 1 + rng.nextInt(Math.max(1, n - originIdx - 1));
        }
        if (destIdx <= originIdx) {
            destIdx = Math.min(n - 1, originIdx + 1);
        }
        if (originIdx >= n - 1) {
            originIdx = n - 2;
            destIdx = n - 1;
        }
        return new OdPair(originIdx, destIdx, route.stops().get(originIdx), route.stops().get(destIdx));
    }

    private static int pickHour(LocalDate date, Random rng) {
        DayOfWeek dow = date.getDayOfWeek();
        boolean weekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
        int bucket = rng.nextInt(100);
        if (!weekend) {
            if (bucket < 32) {
                return 6 + rng.nextInt(4);
            }
            if (bucket < 58) {
                return 16 + rng.nextInt(5);
            }
            return 9 + rng.nextInt(7);
        }
        if (bucket < 40) {
            return 9 + rng.nextInt(4);
        }
        if (bucket < 75) {
            return 14 + rng.nextInt(5);
        }
        return 8 + rng.nextInt(12);
    }

    private static long fareOf(RouteBundle route, int originIdx, int destIdx) {
        int span = Math.abs(destIdx - originIdx);
        if (route.modeId() == 2) {
            return span <= 1 ? 8_595L : (span <= 4 ? 12_000L : 18_625L);
        }
        return span <= 2 ? 4_000L : 5_700L;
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

    /** Overdue rides: tap-in only, still OPEN, boarded more than 12 hours ago (dashboard exceptions). */
    private int seedOverdueOpen(List<RouteBundle> routes, LocalDate today, Random rng, int deviceId, long tapSeqStart) {
        long tapSeq = tapSeqStart;
        int count = 0;
        // ux_tblride_oneopenpermedium: one OPEN ride per fare medium — demo wallet has three media only.
        for (int pax = 1; pax <= 3; pax++) {
            RouteBundle route = routes.get(rng.nextInt(routes.size()));
            UUID medium = fareMediumId(pax);
            UUID transitAccount = WalletDemoSeeder.transitAccountId(pax);
            int hoursAgo = 14 + rng.nextInt(72);
            OffsetDateTime boarded = OffsetDateTime.now(clock.withZone(VN)).minusHours(hoursAgo);
            LocalDate businessDate = boarded.atZoneSameInstant(VN).toLocalDate();
            OdPair od = pickOd(route, businessDate, 8, rng);
            insertTap(businessDate, deviceId, tapSeq++, boarded, "IN", route, od.origin(), medium, transitAccount);
            insertRide(businessDate, medium, transitAccount, route, od.origin(), null, boarded, null, "OPEN", null, false, "TAP_PAIR");
            count++;
        }
        return count;
    }

    /** System-closed rides without tap-out (EXIT_INFERRED) for the exceptions tab and route totals. */
    private int seedExitInferred(List<RouteBundle> routes, LocalDate today, Random rng, int deviceId, long tapSeqStart) {
        long tapSeq = tapSeqStart;
        int count = 0;
        for (int i = 0; i < 18; i++) {
            LocalDate businessDate = today.minusDays(rng.nextInt(Math.min(60, days)));
            RouteBundle route = routes.get(rng.nextInt(routes.size()));
            int pax = 1 + rng.nextInt(3);
            UUID medium = fareMediumId(pax);
            UUID transitAccount = WalletDemoSeeder.transitAccountId(pax);
            OdPair od = pickOd(route, businessDate, 17, rng);
            OffsetDateTime boarded = businessDate.atTime(16 + rng.nextInt(4), rng.nextInt(60)).atZone(VN).toOffsetDateTime();
            OffsetDateTime alighted = boarded.plusMinutes(25 + rng.nextInt(35));
            insertTap(businessDate, deviceId, tapSeq++, boarded, "IN", route, od.origin(), medium, transitAccount);
            long fare = fareOf(route, od.originIdx(), od.destIdx());
            insertRide(
                    businessDate,
                    medium,
                    transitAccount,
                    route,
                    od.origin(),
                    od.dest(),
                    boarded,
                    alighted,
                    "EXIT_INFERRED",
                    fare,
                    true,
                    "TERMINAL_DEFAULT");
            count++;
        }
        return count;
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
        insertRide(businessDate, medium, transitAccount, route, origin, dest, boarded, alighted, status, fare, false, "TAP_PAIR");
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
            Long fare,
            boolean exitInferred,
            String distanceSource) {
        int distanceM = dest == null ? 0 : Math.max(1000, Math.abs(dest.sequenceNo() - origin.sequenceNo()) * 900);
        jdbcTemplate.update(
                """
                        insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, CoverageType, RouteId, RouteVariantId,
                        OrganizationId, ModeId, OriginStopId, DestinationStopId, BoardedAt, AlightedAt, DistanceM, DistanceSource,
                        ExitInferred, FareAmountVnd, PaymentClass, Status, FareStatus, MatchingVersion)
                        values (?, ?, ?, 'STORED_VALUE', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ELECTRONIC', ?, ?, 1)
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
                distanceM,
                distanceSource,
                exitInferred,
                fare,
                status,
                fare == null ? "PENDING" : "CHARGED");
    }

    private record StopPoint(int stopId, String stopName, int sequenceNo) {}

    private record RouteBundle(
            int routeId, short modeId, String routeCode, int variantId, int organizationId, List<StopPoint> stops) {}

    private record OdPair(int originIdx, int destIdx, StopPoint origin, StopPoint dest) {}
}
