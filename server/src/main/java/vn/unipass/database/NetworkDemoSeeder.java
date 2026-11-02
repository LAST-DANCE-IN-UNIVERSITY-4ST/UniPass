package vn.unipass.database;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.*;
import vn.unipass.repository.*;
import vn.unipass.service.SystemLogService;

/**
 * Seeds 1 bus + 1 metro, 8 stops (Q4), RouteOperator windows (Q5), and a bus validator at BUS_S01 OUTSIDE.
 * Runs only when unipass.seed.network-demo.enabled=true (SEED_NETWORK_DEMO). Source: UNI-59 SPECS.
 */
@Component
@Order(40)
@Slf4j
@ConditionalOnProperty(name = "unipass.seed.network-demo.enabled", havingValue = "true")
public class NetworkDemoSeeder implements ApplicationRunner {

    private static final short MODE_BUS = 1;
    private static final short MODE_METRO = 2;

    private final RouteRepository routeRepository;
    private final RouteVariantRepository routeVariantRepository;
    private final StopRepository stopRepository;
    private final RouteVariantStopRepository routeVariantStopRepository;
    private final RouteOperatorRepository routeOperatorRepository;
    private final AfcDeviceRepository afcDeviceRepository;
    private final OrganizationRepository organizationRepository;
    private final SystemLogService systemLogService;
    private final Clock clock;

    public NetworkDemoSeeder(RouteRepository routeRepository, RouteVariantRepository routeVariantRepository,
            StopRepository stopRepository, RouteVariantStopRepository routeVariantStopRepository,
            RouteOperatorRepository routeOperatorRepository, AfcDeviceRepository afcDeviceRepository,
            OrganizationRepository organizationRepository, SystemLogService systemLogService, Clock clock) {
        this.routeRepository = routeRepository;
        this.routeVariantRepository = routeVariantRepository;
        this.stopRepository = stopRepository;
        this.routeVariantStopRepository = routeVariantStopRepository;
        this.routeOperatorRepository = routeOperatorRepository;
        this.afcDeviceRepository = afcDeviceRepository;
        this.organizationRepository = organizationRepository;
        this.systemLogService = systemLogService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (stopRepository.existsByStopCode("BUS_S01")) {
            log.info("[NetworkDemoSeeder.run] Network demo already seeded, nothing to do");
            return;
        }
        log.info("[NetworkDemoSeeder.run] Seeding network demo (UNI-59 Q4)");
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        LocalDate today = LocalDate.now(clock);
        LocalDate validTo = today.plusMonths(6);

        Organization transerco = organizationRepository.findByOrganizationCode("TRANSERCO")
                .orElseThrow(() -> new IllegalStateException("Missing organization TRANSERCO"));
        Organization metroOrg = organizationRepository.findByOrganizationCode("METRO")
                .orElseThrow(() -> new IllegalStateException("Missing organization METRO"));

        Route bus = saveRoute("BUS_01", "Buýt demo 01", MODE_BUS, "BUS_CITY", true, today, system);
        Route metro = saveRoute("METRO_2A", "Metro demo 2A", MODE_METRO, "METRO_LINE", false, today, system);

        routeOperatorRepository.save(operator(bus.getRouteId(), transerco.getOrganizationId(), today, validTo, system));
        routeOperatorRepository.save(operator(metro.getRouteId(), metroOrg.getOrganizationId(), today, validTo, system));

        RouteVariant busOut = saveVariant(bus.getRouteId(), "OUT", "Buýt OUT", (short) 1, 17000, today, system);
        RouteVariant metroOut = saveVariant(metro.getRouteId(), "OUT", "Metro OUT", (short) 1, 12500, today, system);

        Stop busS01 = saveStop("BUS_S01", "Buýt điểm lên demo", "BUS_STOP", "OUTSIDE", 21.028000, 105.850000, system);
        Stop busS02 = saveStop("BUS_S02", "Buýt điểm xuống 6 km", "BUS_STOP", "OUTSIDE", 21.030000, 105.852000, system);
        Stop busS03 = saveStop("BUS_S03", "Buýt cuối tuyến", "BUS_STOP", "OUTSIDE", 21.035000, 105.855000, system);
        Stop vd101 = saveStop("STOP_VD1_01", "Vành đai 1 điểm A", "BUS_STOP", "RING1", 21.027000, 105.849000, system);
        Stop vd102 = saveStop("STOP_VD1_02", "Vành đai 1 điểm B", "BUS_STOP", "RING1", 21.026000, 105.848000, system);
        Stop m01 = saveStop("METRO_G01", "Metro ga 1", "METRO_STATION", "OUTSIDE", 21.040000, 105.840000, system);
        Stop m02 = saveStop("METRO_G02", "Metro ga 2", "METRO_STATION", "OUTSIDE", 21.041000, 105.841000, system);
        Stop m12 = saveStop("METRO_G12", "Metro ga 12", "METRO_STATION", "OUTSIDE", 21.050000, 105.850000, system);

        link(busOut.getRouteVariantId(), (short) 1, busS01.getStopId(), 0, false, system);
        link(busOut.getRouteVariantId(), (short) 2, busS02.getStopId(), 6000, false, system);
        link(busOut.getRouteVariantId(), (short) 3, busS03.getStopId(), 15000, true, system);
        link(busOut.getRouteVariantId(), (short) 4, vd101.getStopId(), 16000, false, system);
        link(busOut.getRouteVariantId(), (short) 5, vd102.getStopId(), 17000, false, system);

        link(metroOut.getRouteVariantId(), (short) 1, m01.getStopId(), 0, false, system);
        link(metroOut.getRouteVariantId(), (short) 2, m02.getStopId(), 700, false, system);
        link(metroOut.getRouteVariantId(), (short) 3, m12.getStopId(), 12500, true, system);

        afcDeviceRepository.save(AfcDevice.builder()
                .deviceSerial("BUS-VAL-DEMO-01")
                .deviceType("BUS_VALIDATOR")
                .organizationId(transerco.getOrganizationId())
                .stopId(busS01.getStopId())
                .clockOffsetSeconds(0)
                .status("ACTIVE")
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());

        log.info("[NetworkDemoSeeder.run] Seeded 2 routes, 8 stops, operators, 1 device");
        systemLogService.log("NetworkDemoSeeder", "run", "INFO", "Network demo seeded");
    }

    private Route saveRoute(String code, String name, short modeId, String kind, boolean subsidized,
            LocalDate opened, UUID system) {
        return routeRepository.save(Route.builder()
                .routeCode(code)
                .routeName(name)
                .modeId(modeId)
                .routeKind(kind)
                .isSubsidized(subsidized)
                .openedDate(opened)
                .status("ACTIVE")
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());
    }

    private RouteVariant saveVariant(int routeId, String direction, String name, short version, int totalM,
            LocalDate from, UUID system) {
        return routeVariantRepository.save(RouteVariant.builder()
                .routeId(routeId)
                .directionCode(direction)
                .variantName(name)
                .version(version)
                .totalDistanceM(totalM)
                .validFrom(from)
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());
    }

    private Stop saveStop(String code, String name, String kind, String zone, double lat, double lon, UUID system) {
        return stopRepository.save(Stop.builder()
                .stopCode(code)
                .stopName(name)
                .stopKind(kind)
                .latitude(BigDecimal.valueOf(lat))
                .longitude(BigDecimal.valueOf(lon))
                .zoneCode(zone)
                .status("ACTIVE")
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());
    }

    private void link(int variantId, short seq, int stopId, int metres, boolean terminal, UUID system) {
        routeVariantStopRepository.save(RouteVariantStop.builder()
                .routeVariantId(variantId)
                .seqNo(seq)
                .stopId(stopId)
                .cumulativeDistanceM(metres)
                .isTerminal(terminal)
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());
    }

    private RouteOperator operator(int routeId, int orgId, LocalDate from, LocalDate to, UUID system) {
        return RouteOperator.builder()
                .routeId(routeId)
                .organizationId(orgId)
                .validFrom(from)
                .validTo(to)
                .shareRatio(new BigDecimal("1.0000"))
                .operatorRole("PRIMARY")
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build();
    }
}
