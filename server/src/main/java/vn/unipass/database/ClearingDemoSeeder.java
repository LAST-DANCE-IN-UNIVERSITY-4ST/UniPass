package vn.unipass.database;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.UserAccount;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.DtiAllocationCalculator;
import vn.unipass.service.calculator.DtiAllocationCalculator.RouteShare;
import vn.unipass.service.calculator.DtiAllocationCalculator.RouteWeight;

/**
 * Temporary input of the settlement run until module Thu and module Đo ship theirs (srs-08 §3.1, Q89–Q91; UNI-66 Q12, Q15):
 * one bus and one metro route, one demo passenger without a login and a wallet, two month passes, and the allocations of the
 * 300,000 and 500,000 VND cases exactly as docs/database/08-revenue-clearing.md §7 writes them. Nothing is computed here.
 * Runs only when unipass.seed.clearing-demo.enabled=true (SEED_CLEARING_DEMO), never in a migration. No ride is written
 * (Q90) and no run is opened (Q14 B). Existing data is never touched. Tell Bảo (tblRoute, tblPassenger) and Tuấn Anh
 * (tblTransitAccount, tblPassengerTicket, tblPassAllocation) before they ship theirs.
 *
 * <pre>
 * Ids (group = table: 8101 ticket, 8102 allocation, 8103 transit account, 8104 passenger): 00000000-0000-7000-&lt;group&gt;-00000000000N
 * Case     Ticket         Window          Metro line (METRO)                    Bus line (TRANSERCO)
 * 300K (1) DEMO-CLR-300K  01/10-30/10     44 boardings, 352,000 m -> 216,585    44 boardings, 264,000 m -> 83,415
 * 500K (2) DEMO-CLR-500K  01/10-30/10     10 boardings,  40,000 m -> 290,076    20 boardings,  50,000 m -> 209,924
 * </pre>
 *
 * Revenue mix (October and November 2026, only under Spring, see {@code revenueMix}): so every revenue column of the settlement
 * run has a value, it also writes day, week and month passes as finished allocations (the input the run takes) and the finished
 * rides of free-card riders and month-pass riders (which the monthly free-ticket calculation reads). Per month: 6 day passes x
 * 50,000, 3 week passes x 200,000, 2 month passes (500,000 standard, 250,000 priority), 2 free-card riders and 2 month-pass riders
 * (one bus, one metro each). The free-ticket amount is not written; the run calculates it. Its own ids: tickets 101.. (Oct) and
 * 201.. (Nov), holders 11..15, fare media group 8105. Tests build this class by hand and so never get the mix.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "unipass.seed.clearing-demo.enabled", havingValue = "true")
public class ClearingDemoSeeder implements CommandLineRunner {

    // Table groups of the fixed ids (the fourth part of the UUID).
    private static final String TICKET = "8101";
    private static final String ALLOCATION = "8102";
    private static final String TRANSIT_ACCOUNT = "8103";
    private static final String PASSENGER = "8104";
    private static final String FARE_MEDIUM = "8105";

    public static final String BUS_ROUTE_CODE = "01";
    public static final String METRO_ROUTE_CODE = "METRO_2A";

    // Transport modes of V18 and the flag fall / price per km of the electronic fare rules (V18; 08 §7).
    private static final short BUS = 1;
    private static final short METRO = 2;
    private static final int BUS_BASE_FARE_VND = 3_000;
    private static final int BUS_PER_KM_VND = 450;
    private static final int METRO_BASE_FARE_VND = 8_000;
    private static final int METRO_PER_KM_VND = 850;

    // Both passes are activated on 01/10/2026 and valid 30 days; one window, 01/10 to 30/10/2026 (Q12 (d)).
    private static final OffsetDateTime ACTIVATED_AT = OffsetDateTime.parse("2026-10-01T00:00:00+07:00");
    private static final OffsetDateTime VALID_TO = OffsetDateTime.parse("2026-10-30T23:59:59+07:00");
    private static final LocalDate WINDOW_START = LocalDate.parse("2026-10-01");
    private static final LocalDate WINDOW_END = LocalDate.parse("2026-10-30");
    private static final String FORMULA_VERSION = "DTI_QD3316_2025_v1";

    // The two locked cases of 08 §7 (00-danh-gia-va-pham-vi.md §5; srs-08 Q17). Remainder rank 1 = the line that got the 1 VND.
    private static final List<SeedCase> CASES = List.of(
            new SeedCase(1, "DEMO-CLR-300K", 300_000L, 902_000_000L,
                    new SeedLine(METRO_ROUTE_CODE, "METRO", METRO, 44, 352_000L, 651_200_000L, 216_585L, null),
                    new SeedLine(BUS_ROUTE_CODE, "TRANSERCO", BUS, 44, 264_000L, 250_800_000L, 83_415L, (short) 1)),
            new SeedCase(2, "DEMO-CLR-500K", 500_000L, 196_500_000L,
                    new SeedLine(BUS_ROUTE_CODE, "TRANSERCO", BUS, 20, 50_000L, 82_500_000L, 209_924L, (short) 1),
                    new SeedLine(METRO_ROUTE_CODE, "METRO", METRO, 10, 40_000L, 114_000_000L, 290_076L, null)));

    // Revenue mix of October and November 2026. Spring injects true; a test that builds the class by hand leaves it false.
    @Value("${unipass.seed.clearing-demo.revenue-mix:true}")
    private boolean revenueMix;

    private final JdbcTemplate jdbcTemplate;
    private final SystemLogService systemLogService;
    private final Clock clock;

    public ClearingDemoSeeder(JdbcTemplate jdbcTemplate, SystemLogService systemLogService, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.systemLogService = systemLogService;
        this.clock = clock;
    }

    /** Fixed id of one demo row: the table group in the fourth part, the number in the last. */
    public static UUID demoId(String tableGroup, int number) {
        return UUID.fromString(String.format("00000000-0000-7000-%s-%012d", tableGroup, number));
    }

    // Id of demo pass 1 (300K) or 2 (500K) in tblPassengerTicket (Q12 (c)).
    public static UUID ticketId(int number) {
        return demoId(TICKET, number);
    }

    // Id of the October window of demo pass 1 or 2 in tblPassAllocation (Q12 (e)).
    public static UUID allocationId(int number) {
        return demoId(ALLOCATION, number);
    }

    // Id of the one demo wallet that holds both passes (Q15).
    public static UUID transitAccountId() {
        return demoId(TRANSIT_ACCOUNT, 1);
    }

    // Id of the one demo passenger without a login (Q15).
    public static UUID passengerId() {
        return demoId(PASSENGER, 1);
    }

    // Seeds everything once; a second run finds the first ticket and does nothing (srs-08 §3.1). The revenue mix has its own check,
    // so a database that already holds the two locked cases still gets it.
    @Override
    @Transactional
    public void run(String... args) {
        log.info("[ClearingDemoSeeder.run] Checking the clearing demo data");
        if (!exists(ticketId(1))) {
            Map<String, Integer> routeIds = Map.of(
                    BUS_ROUTE_CODE, realRouteId(BUS_ROUTE_CODE),
                    METRO_ROUTE_CODE, realRouteId(METRO_ROUTE_CODE));
            createHolder();
            int productId = jdbcTemplate.queryForObject("select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_MONTH'",
                    Integer.class);
            CASES.forEach(seed -> createCase(seed, productId, routeIds));
            log.info("[ClearingDemoSeeder.run] Created {} demo tickets with their allocations", CASES.size());
            systemLogService.log("ClearingDemoSeeder", "run", "INFO", "Clearing demo data created: " + CASES.size() + " tickets");
        } else {
            log.info("[ClearingDemoSeeder.run] Clearing demo data already exists, nothing to do");
        }
        if (revenueMix) {
            seedRevenueMix();
        }
    }

    private boolean exists(UUID ticketId) {
        Integer count = jdbcTemplate.queryForObject("select count(*) from tblPassengerTicket where PassengerTicketId = ?",
                Integer.class, ticketId);
        return count != null && count > 0;
    }

    // A real route of the seeded network (Transerco 01, Metro 2A) found by its code; RealNetworkSeeder runs first (UNI-90 S2).
    private int realRouteId(String routeCode) {
        List<Integer> ids = jdbcTemplate.queryForList("select RouteId from tblRoute where RouteCode = ?", Integer.class, routeCode);
        if (ids.isEmpty()) {
            throw new IllegalStateException("Route " + routeCode + " is not seeded; RealNetworkSeeder must run before ClearingDemoSeeder");
        }
        return ids.get(0);
    }

    // The holder the month pass requires: a passenger without a login and a stored-value wallet (V08 trigger; Q15).
    private void createHolder() {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        jdbcTemplate.update("insert into tblPassenger (PassengerId, FullName, VerificationLevel, Status, PreferredLanguage, "
                + "CreatedBy, UpdatedBy) values (?, 'Hành khách đối soát', 'NONE', 'ACTIVE', 'vi', ?, ?)",
                passengerId(), system, system);
        jdbcTemplate.update("insert into tblTransitAccount (TransitAccountId, PassengerId, AccountType, Status, OpenedAt, "
                + "CreatedBy, UpdatedBy) values (?, ?, 'STORED_VALUE', 'ACTIVE', ?, ?, ?)",
                transitAccountId(), passengerId(), ACTIVATED_AT, system, system);
    }

    // One case: the expired month pass, its single October window and its two route lines (Q12 (c)–(e)).
    private void createCase(SeedCase seed, int productId, Map<String, Integer> routeIds) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        UUID ticketId = ticketId(seed.number());
        UUID allocationId = allocationId(seed.number());
        jdbcTemplate.update("insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketProductId, TransitAccountId, "
                        + "PassengerId, RiderClassApplied, PricePaidVnd, Status, PurchasedAt, ActivatedAt, ValidFrom, ValidTo, "
                        + "AllocationStatus, AllocationWindowStart, AllocationWindowEnd, CreatedBy, UpdatedBy) "
                        + "values (?, ?, ?, ?, ?, 'STANDARD', ?, 'EXPIRED', ?, ?, ?, ?, 'FINALIZED', ?, ?, ?, ?)",
                ticketId, seed.ticketNo(), productId, transitAccountId(), passengerId(), seed.pricePaidVnd(),
                ACTIVATED_AT, ACTIVATED_AT, ACTIVATED_AT, VALID_TO, WINDOW_START, WINDOW_END, system, system);
        jdbcTemplate.update("insert into tblPassAllocation (PassAllocationId, PassengerTicketId, WindowStart, WindowEnd, "
                        + "IsProvisional, PricePaidVnd, TotalWeightMilli, FormulaVersion, AllocationBucket, Status, CalculatedAt, "
                        + "CreatedBy, UpdatedBy) values (?, ?, ?, ?, false, ?, ?, ?, 'ROUTE_PRORATA', 'CALCULATED', ?, ?, ?)",
                allocationId, ticketId, WINDOW_START, WINDOW_END, seed.pricePaidVnd(), seed.totalWeightMilli(), FORMULA_VERSION,
                OffsetDateTime.now(clock), system, system);
        for (SeedLine line : List.of(seed.first(), seed.second())) {
            boolean bus = line.modeId() == BUS;
            jdbcTemplate.update("insert into tblPassAllocationLine (PassAllocationId, RouteId, OrganizationId, ModeId, BoardingsCount, "
                            + "TotalDistanceM, BaseFareVndUsed, PerKmVndUsed, WeightMilli, AllocatedAmountVnd, RemainderRank) "
                            + "values (?, ?, (select OrganizationId from tblOrganization where OrganizationCode = ?), ?, ?, ?, ?, ?, ?, ?, ?)",
                    allocationId, routeIds.get(line.routeCode()), line.organizationCode(), line.modeId(), line.boardingsCount(),
                    line.totalDistanceM(), bus ? BUS_BASE_FARE_VND : METRO_BASE_FARE_VND, bus ? BUS_PER_KM_VND : METRO_PER_KM_VND,
                    line.weightMilli(), line.allocatedAmountVnd(), line.remainderRank());
        }
        log.info("[ClearingDemoSeeder.createCase] Seeded {} with allocation {}", seed.ticketNo(), allocationId);
    }

    // ---- Revenue mix: day, week, month passes and free-card rides for October and November 2026 ----

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final List<YearMonth> MIX_MONTHS = List.of(YearMonth.of(2026, 10), YearMonth.of(2026, 11));
    // Holders: 11 day and week passes, 12 and 13 month passes (bus, metro rider), 14 and 15 free-card riders (bus, metro).
    private static final int HOLDER_DAY_WEEK = 11;
    private static final int HOLDER_MONTH_BUS = 12;
    private static final int HOLDER_MONTH_METRO = 13;
    private static final int HOLDER_FREE_BUS = 14;
    private static final int HOLDER_FREE_METRO = 15;
    private static final int[] DAY_PASS_DAYS = {5, 8, 12, 15, 20, 25};

    private record MixLine(int routeId, int organizationId, short modeId) {}

    private void seedRevenueMix() {
        if (exists(ticketId(101))) {
            log.info("[ClearingDemoSeeder.seedRevenueMix] Revenue mix already exists, nothing to do");
            return;
        }
        MixLine bus = mixLine(BUS_ROUTE_CODE, "TRANSERCO", BUS);
        MixLine metro = mixLine(METRO_ROUTE_CODE, "METRO", METRO);
        Map<String, Integer> products = jdbcTemplate.query("select ProductCode, TicketProductId from tblTicketProduct "
                + "where ProductCode in ('MULTI_DAY', 'MULTI_WEEK', 'MULTI_MONTH')", rs -> {
                    Map<String, Integer> result = new java.util.HashMap<>();
                    while (rs.next()) {
                        result.put(rs.getString(1), rs.getInt(2));
                    }
                    return result;
                });
        if (bus == null || metro == null || products.size() < 3) {
            log.warn("[ClearingDemoSeeder.seedRevenueMix] Routes, organizations or the day, week and month products are missing; skipped");
            return;
        }
        for (int holder = HOLDER_DAY_WEEK; holder <= HOLDER_FREE_METRO; holder++) {
            createMixHolder(holder);
        }
        int tickets = 0;
        int rides = 0;
        for (int monthIndex = 0; monthIndex < MIX_MONTHS.size(); monthIndex++) {
            YearMonth month = MIX_MONTHS.get(monthIndex);
            int base = (monthIndex + 1) * 100;
            for (int i = 0; i < DAY_PASS_DAYS.length; i++) {
                LocalDate day = month.atDay(DAY_PASS_DAYS[i]);
                createMixPass(base + 1 + i, "D" + (i + 1), month, products.get("MULTI_DAY"), HOLDER_DAY_WEEK, "STANDARD", 50_000L,
                        day, day, bus, metro, 4 + i % 3 + monthIndex, 2 + i % 2 + monthIndex);
                tickets++;
            }
            for (int i = 0; i < 3; i++) {
                LocalDate start = month.atDay(2 + i * 7);
                createMixPass(base + 11 + i, "W" + (i + 1), month, products.get("MULTI_WEEK"), HOLDER_DAY_WEEK, "STANDARD", 200_000L,
                        start, start.plusDays(6), bus, metro, 12 + i * 2 + monthIndex, 6 + i + monthIndex);
                tickets++;
            }
            createMixPass(base + 21, "M1", month, products.get("MULTI_MONTH"), HOLDER_MONTH_BUS, "STANDARD", 500_000L,
                    month.atDay(1), month.atDay(30), bus, metro, 30 + monthIndex, 14 + monthIndex);
            createMixPass(base + 22, "M2", month, products.get("MULTI_MONTH"), HOLDER_MONTH_METRO, "PRIORITY", 250_000L,
                    month.atDay(1), month.atDay(30), bus, metro, 16 + monthIndex, 26 + monthIndex);
            tickets += 2;
            int freeRides = 12 + 2 * monthIndex;
            int passRides = 10 + monthIndex;
            rides += insertMixRides(month, HOLDER_FREE_BUS, null, bus, freeRides, 9_000, "FREE_ENTITLEMENT", "COVERED_BY_FREE");
            rides += insertMixRides(month, HOLDER_FREE_METRO, null, metro, freeRides, 11_000, "FREE_ENTITLEMENT", "COVERED_BY_FREE");
            rides += insertMixRides(month, HOLDER_MONTH_BUS, ticketId(base + 21), bus, passRides, 11_000, "TIME_PASS", "COVERED_BY_PASS");
            rides += insertMixRides(month, HOLDER_MONTH_METRO, ticketId(base + 22), metro, passRides, 11_000, "TIME_PASS",
                    "COVERED_BY_PASS");
        }
        log.info("[ClearingDemoSeeder.seedRevenueMix] Created {} passes with allocations and {} rides", tickets, rides);
        systemLogService.log("ClearingDemoSeeder", "seedRevenueMix", "INFO",
                "Revenue mix created: " + tickets + " passes, " + rides + " rides");
    }

    // The route and the organization that runs it, by their codes; null when either is not seeded.
    private MixLine mixLine(String routeCode, String organizationCode, short modeId) {
        List<Integer> routes = jdbcTemplate.queryForList("select RouteId from tblRoute where RouteCode = ?", Integer.class, routeCode);
        List<Integer> organizations = jdbcTemplate.queryForList("select OrganizationId from tblOrganization where OrganizationCode = ?",
                Integer.class, organizationCode);
        return routes.isEmpty() || organizations.isEmpty() ? null : new MixLine(routes.get(0), organizations.get(0), modeId);
    }

    // A passenger without a login, its wallet and an app QR medium: a pass needs a holder and a ride needs a medium.
    private void createMixHolder(int number) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        jdbcTemplate.update("insert into tblPassenger (PassengerId, FullName, VerificationLevel, Status, PreferredLanguage, "
                + "CreatedBy, UpdatedBy) values (?, ?, 'NONE', 'ACTIVE', 'vi', ?, ?)",
                demoId(PASSENGER, number), "Hành khách doanh thu " + (number - 10), system, system);
        jdbcTemplate.update("insert into tblTransitAccount (TransitAccountId, PassengerId, AccountType, Status, OpenedAt, "
                + "CreatedBy, UpdatedBy) values (?, ?, 'STORED_VALUE', 'ACTIVE', ?, ?, ?)",
                demoId(TRANSIT_ACCOUNT, number), demoId(PASSENGER, number), ACTIVATED_AT, system, system);
        byte[] tokenHash = new byte[32];
        new Random(8105L * 1000 + number).nextBytes(tokenHash);
        jdbcTemplate.update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, "
                + "CreatedBy, UpdatedBy) values (?, ?, 'APP_QR', ?, 'ACTIVE', ?, ?, ?)",
                demoId(FARE_MEDIUM, number), demoId(TRANSIT_ACCOUNT, number), tokenHash, ACTIVATED_AT, system, system);
    }

    // One expired pass whose single window lies inside the month, its allocation and the two route lines. The window equals the one
    // the allocation job would derive from the activation day and the validity, so that job never adds a second one.
    private void createMixPass(int number, String label, YearMonth month, int productId, int holder, String riderClass, long price,
            LocalDate windowStart, LocalDate windowEnd, MixLine bus, MixLine metro, int busBoardings, int metroBoardings) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        UUID ticketId = ticketId(number);
        UUID allocationId = allocationId(number);
        OffsetDateTime from = windowStart.atStartOfDay(VN).toOffsetDateTime();
        OffsetDateTime to = windowEnd.atTime(23, 59, 59).atZone(VN).toOffsetDateTime();
        String ticketNo = String.format("DEMO-MIX-%d%02d-%s", month.getYear(), month.getMonthValue(), label);
        jdbcTemplate.update("insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketProductId, TransitAccountId, "
                        + "PassengerId, RiderClassApplied, PricePaidVnd, Status, PurchasedAt, ActivatedAt, ValidFrom, ValidTo, "
                        + "AllocationStatus, AllocationWindowStart, AllocationWindowEnd, CreatedBy, UpdatedBy) "
                        + "values (?, ?, ?, ?, ?, ?, ?, 'EXPIRED', ?, ?, ?, ?, 'FINALIZED', ?, ?, ?, ?)",
                ticketId, ticketNo, productId, demoId(TRANSIT_ACCOUNT, holder), demoId(PASSENGER, holder), riderClass, price,
                from, from, from, to, windowStart, windowEnd, system, system);
        long busDistance = busBoardings * 5_000L;
        long metroDistance = metroBoardings * 6_000L;
        long busWeight = DtiAllocationCalculator.weightMilli(busBoardings, busDistance, BUS_BASE_FARE_VND, BUS_PER_KM_VND);
        long metroWeight = DtiAllocationCalculator.weightMilli(metroBoardings, metroDistance, METRO_BASE_FARE_VND, METRO_PER_KM_VND);
        Map<Integer, Long> shares = DtiAllocationCalculator
                .splitByWeight(price, List.of(new RouteWeight(bus.routeId(), busWeight), new RouteWeight(metro.routeId(), metroWeight)))
                .stream().collect(Collectors.toMap(RouteShare::routeId, RouteShare::amountVnd));
        jdbcTemplate.update("insert into tblPassAllocation (PassAllocationId, PassengerTicketId, WindowStart, WindowEnd, "
                        + "IsProvisional, PricePaidVnd, TotalWeightMilli, FormulaVersion, AllocationBucket, Status, CalculatedAt, "
                        + "CreatedBy, UpdatedBy) values (?, ?, ?, ?, false, ?, ?, ?, 'ROUTE_PRORATA', 'CALCULATED', ?, ?, ?)",
                allocationId, ticketId, windowStart, windowEnd, price, busWeight + metroWeight, FORMULA_VERSION,
                OffsetDateTime.now(clock), system, system);
        insertMixAllocationLine(allocationId, bus, busBoardings, busDistance, BUS_BASE_FARE_VND, BUS_PER_KM_VND, busWeight,
                shares.get(bus.routeId()));
        insertMixAllocationLine(allocationId, metro, metroBoardings, metroDistance, METRO_BASE_FARE_VND, METRO_PER_KM_VND, metroWeight,
                shares.get(metro.routeId()));
    }

    private void insertMixAllocationLine(UUID allocationId, MixLine line, int boardings, long distanceM, int baseFare, int perKm,
            long weight, long amount) {
        jdbcTemplate.update("insert into tblPassAllocationLine (PassAllocationId, RouteId, OrganizationId, ModeId, BoardingsCount, "
                        + "TotalDistanceM, BaseFareVndUsed, PerKmVndUsed, WeightMilli, AllocatedAmountVnd) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                allocationId, line.routeId(), line.organizationId(), line.modeId(), boardings, distanceM, baseFare, perKm, weight, amount);
    }

    // Finished rides that the monthly free-ticket calculation reads: free-card riders and, as the comparison group, month-pass riders.
    private int insertMixRides(YearMonth month, int holder, UUID ticketId, MixLine line, int count, int distanceM, String coverage,
            String fareStatus) {
        boolean isBus = line.modeId() == BUS;
        int baseFare = isBus ? BUS_BASE_FARE_VND : METRO_BASE_FARE_VND;
        int perKm = isBus ? BUS_PER_KM_VND : METRO_PER_KM_VND;
        long weight = DtiAllocationCalculator.weightMilli(1, distanceM, baseFare, perKm);
        for (int i = 0; i < count; i++) {
            LocalDate businessDate = month.atDay(1 + (i * 2) % 28);
            OffsetDateTime boarded = businessDate.atTime(7 + i % 10, 15).atZone(VN).toOffsetDateTime();
            jdbcTemplate.update("insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, PassengerId, PassengerTicketId, "
                            + "CoverageType, RouteId, OrganizationId, ModeId, BoardedAt, AlightedAt, DistanceM, DistanceSource, "
                            + "ExitInferred, BaseFareVnd, PerKmVnd, PaymentClass, FareAmountVnd, FareWeightMilli, Status, FareStatus, "
                            + "MatchingVersion) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'MANUAL', false, ?, ?, 'ELECTRONIC', 0, ?, "
                            + "'COMPLETED', ?, 1)",
                    businessDate, demoId(FARE_MEDIUM, holder), demoId(TRANSIT_ACCOUNT, holder), demoId(PASSENGER, holder), ticketId,
                    coverage, line.routeId(), line.organizationId(), line.modeId(), boarded, boarded.plusMinutes(25), distanceM,
                    baseFare, perKm, weight, fareStatus);
        }
        return count;
    }

    private record SeedCase(int number, String ticketNo, long pricePaidVnd, long totalWeightMilli, SeedLine first, SeedLine second) {}

    private record SeedLine(String routeCode, String organizationCode, short modeId, int boardingsCount, long totalDistanceM,
            long weightMilli, long allocatedAmountVnd, Short remainderRank) {}
}
