package vn.unipass.database;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
 * Extra completed rides and entitlements so staff overview shows a mixed concession pie when
 * {@code SEED_ANALYTICS_DEMO=true}. Idempotent via {@code IssuerReference = ANALYTICS_PAXGROUP_V1}. Needs
 * {@link WalletDemoSeeder} and {@link TapAnalyticsDemoSeeder} routes (or any active network).
 */
@Slf4j
@Component
@Order(96)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "unipass.seed.analytics-demo.enabled", havingValue = "true")
public class PassengerGroupAnalyticsDemoSeeder implements ApplicationRunner {

    private static final String MARKER = "ANALYTICS_PAXGROUP_V1";
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final UUID SYSTEM = UserAccount.SYSTEM_ACCOUNT_ID;
    private static final String FARE_MEDIUM = "8005";

    private final JdbcTemplate jdbcTemplate;
    private final SystemLogService systemLogService;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (alreadySeeded()) {
            log.info("[PassengerGroupAnalyticsDemoSeeder] {} already present, skip", MARKER);
            return;
        }
        if (!passengerExists(1)) {
            log.warn("[PassengerGroupAnalyticsDemoSeeder] Wallet demo passengers missing; skip");
            return;
        }
        List<RouteRow> routes = loadRoutes();
        if (routes.isEmpty()) {
            log.warn("[PassengerGroupAnalyticsDemoSeeder] No routes; skip");
            return;
        }
        ensureEntitlements();
        LocalDate today = LocalDate.now(clock.withZone(VN));
        Random rng = new Random(20251206L);
        int inserted = 0;
        inserted += seedGroup(routes, today, rng, null, null, "STORED_VALUE", 22);
        inserted += seedGroup(routes, today, rng, WalletDemoSeeder.passengerId(1), 1, "STORED_VALUE", 16);
        inserted += seedGroup(routes, today, rng, WalletDemoSeeder.passengerId(2), 2, "STORED_VALUE", 12);
        inserted += seedGroup(routes, today, rng, WalletDemoSeeder.passengerId(3), 3, "STORED_VALUE", 14);
        systemLogService.log(
                "PassengerGroupAnalyticsDemoSeeder", "run", "INFO", "Seeded " + inserted + " rides (" + MARKER + ")");
        log.info("[PassengerGroupAnalyticsDemoSeeder] Done rides={}", inserted);
    }

    private boolean alreadySeeded() {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from tblPassengerEntitlement where IssuerReference = ?", Integer.class, MARKER);
        return count != null && count > 0;
    }

    private boolean passengerExists(int pax) {
        List<UUID> ids = jdbcTemplate.queryForList(
                "select PassengerId from tblPassenger where PassengerId = ?",
                UUID.class,
                WalletDemoSeeder.passengerId(pax));
        return !ids.isEmpty();
    }

    private void ensureEntitlements() {
        ensureEntitlement(WalletDemoSeeder.passengerId(1), "FREE_POOR", entitlementId(1));
        ensureEntitlement(WalletDemoSeeder.passengerId(2), "PRIORITY_STUDENT", entitlementId(2));
        ensureEntitlement(WalletDemoSeeder.passengerId(3), "FREE_ELDERLY", entitlementId(3));
    }

    private void ensureEntitlement(UUID passengerId, String code, UUID entitlementId) {
        Short typeId = jdbcTemplate.queryForObject(
                "select EntitlementTypeId from tblEntitlementType where EntitlementCode = ?", Short.class, code);
        if (typeId == null) {
            log.warn("[PassengerGroupAnalyticsDemoSeeder] Missing entitlement type {}", code);
            return;
        }
        if (Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "select exists (select 1 from tblPassengerEntitlement where PassengerEntitlementId = ?)",
                Boolean.class,
                entitlementId))) {
            return;
        }
        jdbcTemplate.update(
                """
                        insert into tblPassengerEntitlement (PassengerEntitlementId, PassengerId, EntitlementTypeId,
                        ApprovalStatus, ValidFrom, ValidTo, SourceChannel, IssuerReference, CreatedBy, UpdatedBy)
                        values (?, ?, ?, 'APPROVED', '2020-01-01', null, 'BULK_IMPORT', ?, ?, ?)
                        """,
                entitlementId,
                passengerId,
                typeId,
                MARKER,
                SYSTEM,
                SYSTEM);
    }

    private static UUID entitlementId(int slot) {
        return UUID.fromString(String.format("00000000-0000-7000-8006-%012d", slot));
    }

    private static UUID fareMediumId(int pax) {
        return UUID.fromString(String.format("00000000-0000-7000-%s-%012d", FARE_MEDIUM, pax));
    }

    private int seedGroup(
            List<RouteRow> routes,
            LocalDate today,
            Random rng,
            UUID passengerId,
            Integer mediumPax,
            String coverageType,
            int count) {
        int inserted = 0;
        for (int i = 0; i < count; i++) {
            LocalDate businessDate = today.minusDays(rng.nextInt(14));
            RouteRow route = routes.get(rng.nextInt(routes.size()));
            UUID medium = mediumPax == null ? fareMediumId(1 + rng.nextInt(3)) : fareMediumId(mediumPax);
            UUID transit = mediumPax == null
                    ? WalletDemoSeeder.transitAccountId(1 + rng.nextInt(3))
                    : WalletDemoSeeder.transitAccountId(mediumPax);
            OffsetDateTime boarded = businessDate.atTime(LocalTime.of(8 + rng.nextInt(10), rng.nextInt(60))).atZone(VN).toOffsetDateTime();
            OffsetDateTime alighted = boarded.plusMinutes(12 + rng.nextInt(30));
            insertRide(businessDate, passengerId, medium, transit, route, boarded, alighted, coverageType);
            inserted++;
        }
        return inserted;
    }

    private void insertRide(
            LocalDate businessDate,
            UUID passengerId,
            UUID medium,
            UUID transitAccount,
            RouteRow route,
            OffsetDateTime boarded,
            OffsetDateTime alighted,
            String coverageType) {
        jdbcTemplate.update(
                """
                        insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, PassengerId, CoverageType, RouteId,
                        RouteVariantId, OrganizationId, ModeId, OriginStopId, DestinationStopId, BoardedAt, AlightedAt,
                        DistanceM, DistanceSource, ExitInferred, FareAmountVnd, PaymentClass, Status, FareStatus, MatchingVersion)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 2400, 'MANUAL', false, 5700, 'ELECTRONIC', 'COMPLETED', 'CHARGED', 1)
                        """,
                businessDate,
                medium,
                transitAccount,
                passengerId,
                coverageType,
                route.routeId(),
                route.variantId(),
                route.organizationId(),
                route.modeId(),
                route.originStopId(),
                route.destStopId(),
                boarded,
                alighted);
    }

    private List<RouteRow> loadRoutes() {
        return jdbcTemplate.query(
                """
                        select r.RouteId, r.ModeId, rv.RouteVariantId, ro.OrganizationId,
                               min(s1.StopId) as origin_stop_id,
                               max(s2.StopId) as dest_stop_id
                        from tblRoute r
                        join tblRouteVariant rv on rv.RouteId = r.RouteId and rv.DirectionCode = 'OUT'
                        join tblRouteOperator ro on ro.RouteId = r.RouteId
                            and ro.ValidFrom <= current_date
                            and (ro.ValidTo is null or ro.ValidTo > current_date)
                        join tblRouteVariantStop s1 on s1.RouteVariantId = rv.RouteVariantId
                        join tblRouteVariantStop s2 on s2.RouteVariantId = rv.RouteVariantId and s2.SeqNo > s1.SeqNo
                        where r.RouteKind in ('BUS_CITY', 'BUS_BRT', 'METRO_LINE') and r.Status = 'ACTIVE'
                        group by r.RouteId, r.ModeId, rv.RouteVariantId, ro.OrganizationId
                        limit 12
                        """,
                (rs, i) -> new RouteRow(
                        rs.getInt("routeid"),
                        rs.getShort("modeid"),
                        rs.getInt("routevariantid"),
                        rs.getInt("organizationid"),
                        rs.getInt("origin_stop_id"),
                        rs.getInt("dest_stop_id")));
    }

    private record RouteRow(
            int routeId, short modeId, int variantId, int organizationId, int originStopId, int destStopId) {}
}