package vn.unipass.database;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.UserAccount;
import vn.unipass.service.SystemLogService;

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

    public static final String BUS_ROUTE_CODE = "DEMO-BUS-01";
    public static final String METRO_ROUTE_CODE = "DEMO-METRO-01";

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

    // Seeds everything once; a second run finds the first ticket and does nothing (srs-08 §3.1).
    @Override
    @Transactional
    public void run(String... args) {
        log.info("[ClearingDemoSeeder.run] Checking the clearing demo data");
        Integer existing = jdbcTemplate.queryForObject("select count(*) from tblPassengerTicket where PassengerTicketId = ?",
                Integer.class, ticketId(1));
        if (existing != null && existing > 0) {
            log.info("[ClearingDemoSeeder.run] Clearing demo data already exists, nothing to do");
            return;
        }
        Map<String, Integer> routeIds = Map.of(
                BUS_ROUTE_CODE, ensureRoute(BUS_ROUTE_CODE, "Tuyến buýt tạm (demo bù trừ)", BUS, "BUS_CITY"),
                METRO_ROUTE_CODE, ensureRoute(METRO_ROUTE_CODE, "Tuyến metro tạm (demo bù trừ)", METRO, "METRO_LINE"));
        createHolder();
        int productId = jdbcTemplate.queryForObject("select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_MONTH'",
                Integer.class);
        CASES.forEach(seed -> createCase(seed, productId, routeIds));
        log.info("[ClearingDemoSeeder.run] Created {} demo tickets with their allocations", CASES.size());
        systemLogService.log("ClearingDemoSeeder", "run", "INFO", "Clearing demo data created: " + CASES.size() + " tickets");
    }

    // A temporary route found by its fixed code; RouteId is an identity column, so it is never forced (Q12 (b)).
    private int ensureRoute(String routeCode, String routeName, short modeId, String routeKind) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        jdbcTemplate.update("insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, "
                + "CreatedBy, UpdatedBy) values (?, ?, ?, ?, false, ?, 'ACTIVE', ?, ?) on conflict (RouteCode) do nothing",
                routeCode, routeName, modeId, routeKind, WINDOW_START, system, system);
        return jdbcTemplate.queryForObject("select RouteId from tblRoute where RouteCode = ?", Integer.class, routeCode);
    }

    // The holder the month pass requires: a passenger without a login and a stored-value wallet (V08 trigger; Q15).
    private void createHolder() {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        jdbcTemplate.update("insert into tblPassenger (PassengerId, FullName, VerificationLevel, Status, PreferredLanguage, "
                + "CreatedBy, UpdatedBy) values (?, 'Hành khách demo bù trừ', 'NONE', 'ACTIVE', 'vi', ?, ?)",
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

    private record SeedCase(int number, String ticketNo, long pricePaidVnd, long totalWeightMilli, SeedLine first, SeedLine second) {}

    private record SeedLine(String routeCode, String organizationCode, short modeId, int boardingsCount, long totalDistanceM,
            long weightMilli, long allocatedAmountVnd, Short remainderRank) {}
}
