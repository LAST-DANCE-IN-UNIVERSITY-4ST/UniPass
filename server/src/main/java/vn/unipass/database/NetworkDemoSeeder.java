package vn.unipass.database;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.*;
import vn.unipass.repository.*;
import vn.unipass.service.SystemLogService;

/**
 * Seeds a richer demo network for /gate: bus city, BRT, tourist, metro with many stops + validators.
 * Locked distances kept: bus 6 km at BUS_S02; metro G01→G02 = 700 m, G01→G12 = 12_500 m.
 * Every seeded stop gets one ACTIVE AFC device (gate / bus validator).
 * Runs when unipass.seed.network-demo.enabled=true (SEED_NETWORK_DEMO). Source: UNI-59 / UNI-100 gate.
 * UNI-79 (Q18, Q24 to Q26): after the demo lines exist, {@code applyRealNetwork} gives Metro 2A, Metro 3.1 and BRT 01 their
 * real station names, codes and OpenStreetMap coordinates from {@code seed/hanoi-real-network.json}, on a fresh or an
 * already seeded database. Locked distances stay: metro 2A G01→G02 = 700 m, G01→G12 = 12,500 m.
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
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        if (!stopRepository.existsByStopCode("BUS_S01")) {
            seedNetwork(system);
        } else {
            log.info("[NetworkDemoSeeder.run] Network demo already seeded, ensuring AFC devices for every stop");
        }
        // Idempotent: reach 5 bus + 5 metro demo lines (6–9 stops each) without touching locked BUS_01 / METRO_2A figures.
        ensureExtraDemoLines(system);
        ensureReverseVariants(system);
        applyRealNetwork(system);
        correctLegacyDemoNames();
        ensureDeviceOnEveryStop(system);
    }

    /**
     * Ensures every demo route with an OUT variant also has a matching IN (return) variant so passengers can board
     * at any station — including the terminal — and travel in the reverse direction. Leaves BUS_01 and METRO_2A untouched
     * because both already have OUT and IN variants.
     */
    private void ensureReverseVariants(UUID system) {
        for (Route route : routeRepository.findAll()) {
            List<RouteVariant> variants = routeVariantRepository.findByRouteId(route.getRouteId());
            boolean hasIn = variants.stream().anyMatch(v -> "IN".equalsIgnoreCase(v.getDirectionCode()));
            if (hasIn) {
                continue;
            }
            RouteVariant out = variants.stream()
                    .filter(v -> "OUT".equalsIgnoreCase(v.getDirectionCode()))
                    .findFirst()
                    .orElse(null);
            if (out == null) {
                continue;
            }
            List<RouteVariantStop> outStops = routeVariantStopRepository.findByRouteVariantIdOrderBySeqNoAsc(out.getRouteVariantId());
            if (outStops.size() < 2) {
                continue;
            }
            int totalM = outStops.get(outStops.size() - 1).getCumulativeDistanceM();
            RouteVariant inVariant = saveVariant(
                    route.getRouteId(),
                    "IN",
                    route.getRouteName() + " chiều về",
                    out.getVersion() != null ? out.getVersion() : (short) 1,
                    totalM,
                    out.getValidFrom() != null ? out.getValidFrom() : LocalDate.now(clock),
                    system);
            inVariant.setValidTo(out.getValidTo());
            routeVariantRepository.save(inVariant);
            for (int i = 0; i < outStops.size(); i++) {
                RouteVariantStop src = outStops.get(outStops.size() - 1 - i);
                int cumM = Math.max(0, totalM - src.getCumulativeDistanceM());
                link(inVariant.getRouteVariantId(), (short) (i + 1), src.getStopId(), cumM, i == outStops.size() - 1, system);
            }
            log.info("[NetworkDemoSeeder.ensureReverseVariants] Added IN return variant for {}", route.getRouteCode());
        }
    }

    /**
     * Adds BUS_03..05 and METRO_2B / 3A / 3B / N01 when missing so the catalog has 5 bus + 5 metro for passenger search.
     */
    private void ensureExtraDemoLines(UUID system) {
        LocalDate today = LocalDate.now(clock);
        LocalDate validTo = today.plusMonths(6);
        Organization transerco = organizationRepository.findByOrganizationCode("TRANSERCO")
                .orElseThrow(() -> new IllegalStateException("Missing organization TRANSERCO"));
        Organization metroOrg = organizationRepository.findByOrganizationCode("METRO")
                .orElseThrow(() -> new IllegalStateException("Missing organization METRO"));
        int transercoId = transerco.getOrganizationId();
        int metroId = metroOrg.getOrganizationId();

        seedBusLineIfMissing("BUS_03", "Buýt 03 Long Biên–Mỹ Đình", transercoId, today, validTo, system,
                new StopSpec[] {
                        new StopSpec("BUS_03_S01", "Long Biên", "OUTSIDE", 21.0438, 105.8522, 0),
                        new StopSpec("BUS_03_S02", "Hàng Đậu", "RING1", 21.0401, 105.8475, 1200),
                        new StopSpec("BUS_03_S03", "Cửa Nam", "RING1", 21.0289, 105.8412, 2800),
                        new StopSpec("BUS_03_S04", "Kim Mã", "OUTSIDE", 21.0331, 105.8235, 4500),
                        new StopSpec("BUS_03_S05", "Láng Hạ", "OUTSIDE", 21.0202, 105.8118, 6200),
                        new StopSpec("BUS_03_S06", "Thành Công", "OUTSIDE", 21.0165, 105.8150, 7400),
                        new StopSpec("BUS_03_S07", "Mỹ Đình", "OUTSIDE", 21.0284, 105.7660, 11000),
                });
        seedBusLineIfMissing("BUS_04", "Buýt 04 Giáp Bát–Nhổn", transercoId, today, validTo, system,
                new StopSpec[] {
                        new StopSpec("BUS_04_S01", "Giáp Bát", "OUTSIDE", 20.9980, 105.8410, 0),
                        new StopSpec("BUS_04_S02", "Định Công", "OUTSIDE", 20.9905, 105.8350, 1800),
                        new StopSpec("BUS_04_S03", "Thanh Xuân", "OUTSIDE", 20.9958, 105.8155, 3600),
                        new StopSpec("BUS_04_S04", "Nguyễn Trãi", "OUTSIDE", 21.0012, 105.8050, 5200),
                        new StopSpec("BUS_04_S05", "Hà Đông", "OUTSIDE", 20.9710, 105.7770, 8500),
                        new StopSpec("BUS_04_S06", "La Khê", "OUTSIDE", 20.9655, 105.7602, 10200),
                        new StopSpec("BUS_04_S07", "An Khánh", "OUTSIDE", 20.9580, 105.7480, 12100),
                        new StopSpec("BUS_04_S08", "Nhổn", "OUTSIDE", 21.0530, 105.7350, 15800),
                });
        seedBusLineIfMissing("BUS_05", "Buýt 05 Cầu Giấy–Bát Tràng", transercoId, today, validTo, system,
                new StopSpec[] {
                        new StopSpec("BUS_05_S01", "Cầu Giấy", "OUTSIDE", 21.0365, 105.7945, 0),
                        new StopSpec("BUS_05_S02", "Xuân Thủy", "OUTSIDE", 21.0388, 105.7850, 1500),
                        new StopSpec("BUS_05_S03", "Mai Dịch", "OUTSIDE", 21.0402, 105.7755, 2800),
                        new StopSpec("BUS_05_S04", "Phạm Văn Đồng", "OUTSIDE", 21.0550, 105.7858, 4500),
                        new StopSpec("BUS_05_S05", "Cổ Nhuế", "OUTSIDE", 21.0680, 105.7800, 6200),
                        new StopSpec("BUS_05_S06", "Đông Anh", "OUTSIDE", 21.1450, 105.8450, 14500),
                        new StopSpec("BUS_05_S07", "Gia Lâm", "OUTSIDE", 21.0480, 105.8900, 17800),
                        new StopSpec("BUS_05_S08", "Bát Tràng", "OUTSIDE", 21.0005, 105.9155, 20500),
                        new StopSpec("BUS_05_S09", "Bát Tràng chợ gốm", "OUTSIDE", 20.9950, 105.9180, 21200),
                });

        seedMetroLineIfMissing("METRO_2B", "Metro 2 Nam Thăng Long–Trần Hưng Đạo", metroId, today, validTo, system,
                new StopSpec[] {
                        new StopSpec("METRO_2B_G01", "Nam Thăng Long", "OUTSIDE", 21.0780, 105.8000, 0),
                        new StopSpec("METRO_2B_G02", "Ngoại Giao Đoàn", "OUTSIDE", 21.0650, 105.8050, 1600),
                        new StopSpec("METRO_2B_G03", "Cầu Giấy", "OUTSIDE", 21.0365, 105.7945, 4200),
                        new StopSpec("METRO_2B_G04", "Kim Mã", "OUTSIDE", 21.0331, 105.8235, 6100),
                        new StopSpec("METRO_2B_G05", "Cát Linh", "OUTSIDE", 21.0400, 105.8400, 7800),
                        new StopSpec("METRO_2B_G06", "Văn Miếu", "RING1", 21.0285, 105.8355, 9200),
                        new StopSpec("METRO_2B_G07", "Trần Hưng Đạo", "RING1", 21.0240, 105.8500, 10800),
                });
        seedMetroLineIfMissing("METRO_3A", "Metro 3.1 Nhổn–Ga Hà Nội", metroId, today, validTo, system,
                new StopSpec[] {
                        new StopSpec("METRO_3A_G01", "Nhổn", "OUTSIDE", 21.0530, 105.7350, 0),
                        new StopSpec("METRO_3A_G02", "Minh Khai", "OUTSIDE", 21.0480, 105.7500, 2200),
                        new StopSpec("METRO_3A_G03", "Phú Diễn", "OUTSIDE", 21.0450, 105.7650, 4100),
                        new StopSpec("METRO_3A_G04", "Cầu Diễn", "OUTSIDE", 21.0420, 105.7780, 5800),
                        new StopSpec("METRO_3A_G05", "Lê Đức Thọ", "OUTSIDE", 21.0380, 105.7880, 7200),
                        new StopSpec("METRO_3A_G06", "Đại học Quốc gia", "OUTSIDE", 21.0385, 105.7820, 8500),
                        new StopSpec("METRO_3A_G07", "Chùa Hà", "OUTSIDE", 21.0360, 105.8000, 9800),
                        new StopSpec("METRO_3A_G08", "Ga Hà Nội", "RING1", 21.0245, 105.8412, 12500),
                });
        seedMetroLineIfMissing("METRO_3B", "Metro 3 Yên Sở–Hoàng Mai", metroId, today, validTo, system,
                new StopSpec[] {
                        new StopSpec("METRO_3B_G01", "Yên Sở", "OUTSIDE", 20.9650, 105.8600, 0),
                        new StopSpec("METRO_3B_G02", "Vĩnh Hưng", "OUTSIDE", 20.9750, 105.8700, 1900),
                        new StopSpec("METRO_3B_G03", "Thanh Trì", "OUTSIDE", 20.9850, 105.8550, 3500),
                        new StopSpec("METRO_3B_G04", "Giáp Bát", "OUTSIDE", 20.9980, 105.8410, 5200),
                        new StopSpec("METRO_3B_G05", "Kim Đồng", "OUTSIDE", 21.0050, 105.8450, 6400),
                        new StopSpec("METRO_3B_G06", "Hoàng Mai", "OUTSIDE", 20.9830, 105.8555, 8100),
                });
        seedMetroLineIfMissing("METRO_N01", "Metro Gia Lâm–Đông Anh", metroId, today, validTo, system,
                new StopSpec[] {
                        new StopSpec("METRO_N01_G01", "Gia Lâm", "OUTSIDE", 21.0480, 105.8900, 0),
                        new StopSpec("METRO_N01_G02", "Đức Giang", "OUTSIDE", 21.0600, 105.8950, 2100),
                        new StopSpec("METRO_N01_G03", "Thượng Thanh", "OUTSIDE", 21.0750, 105.8880, 3900),
                        new StopSpec("METRO_N01_G04", "Việt Hưng", "OUTSIDE", 21.0900, 105.8800, 5600),
                        new StopSpec("METRO_N01_G05", "Cổ Loa", "OUTSIDE", 21.1150, 105.8700, 8200),
                        new StopSpec("METRO_N01_G06", "Đông Anh", "OUTSIDE", 21.1450, 105.8450, 11200),
                        new StopSpec("METRO_N01_G07", "Tiên Dương", "OUTSIDE", 21.1600, 105.8350, 12800),
                        new StopSpec("METRO_N01_G08", "Vân Trì", "OUTSIDE", 21.1750, 105.8250, 14500),
                        new StopSpec("METRO_N01_G09", "Nội Bài kết nối", "OUTSIDE", 21.2140, 105.8030, 17800),
                });
        log.info("[NetworkDemoSeeder.ensureExtraDemoLines] Ensured extra bus/metro demo lines");
    }

    private void seedBusLineIfMissing(String routeCode, String routeName, int orgId, LocalDate today, LocalDate validTo,
            UUID system, StopSpec[] stops) {
        if (routeRepository.existsByRouteCode(routeCode)) {
            return;
        }
        Route route = saveRoute(routeCode, routeName, MODE_BUS, "BUS_CITY", true, today, system);
        routeOperatorRepository.save(operator(route.getRouteId(), orgId, today, validTo, system));
        int totalM = stops[stops.length - 1].cumulativeM();
        RouteVariant variant = saveVariant(route.getRouteId(), "OUT", routeName + " chiều đi", (short) 1, totalM, today,
                system);
        for (int i = 0; i < stops.length; i++) {
            StopSpec spec = stops[i];
            Stop stop = saveStopIfMissing(spec.code(), spec.name(), "BUS_STOP", spec.zone(), spec.lat(), spec.lon(),
                    system);
            link(variant.getRouteVariantId(), (short) (i + 1), stop.getStopId(), spec.cumulativeM(),
                    i == stops.length - 1, system);
        }
        log.info("[NetworkDemoSeeder.seedBusLineIfMissing] Seeded {}", routeCode);
    }

    private void seedMetroLineIfMissing(String routeCode, String routeName, int orgId, LocalDate today, LocalDate validTo,
            UUID system, StopSpec[] stops) {
        if (routeRepository.existsByRouteCode(routeCode)) {
            return;
        }
        Route route = saveRoute(routeCode, routeName, MODE_METRO, "METRO_LINE", false, today, system);
        routeOperatorRepository.save(operator(route.getRouteId(), orgId, today, validTo, system));
        int totalM = stops[stops.length - 1].cumulativeM();
        RouteVariant variant = saveVariant(route.getRouteId(), "OUT", routeName + " chiều đi", (short) 1, totalM, today,
                system);
        for (int i = 0; i < stops.length; i++) {
            StopSpec spec = stops[i];
            Stop stop = saveStopIfMissing(spec.code(), spec.name(), "METRO_STATION", spec.zone(), spec.lat(), spec.lon(),
                    system);
            link(variant.getRouteVariantId(), (short) (i + 1), stop.getStopId(), spec.cumulativeM(),
                    i == stops.length - 1, system);
        }
        log.info("[NetworkDemoSeeder.seedMetroLineIfMissing] Seeded {}", routeCode);
    }

    private Stop saveStopIfMissing(String code, String name, String kind, String zone, double lat, double lon,
            UUID system) {
        return stopRepository.findByStopCode(code).orElseGet(() -> saveStop(code, name, kind, zone, lat, lon, system));
    }

    private record StopSpec(String code, String name, String zone, double lat, double lon, int cumulativeM) {}


    private void seedNetwork(UUID system) {
        log.info("[NetworkDemoSeeder.run] Seeding expanded network demo for /gate");
        LocalDate today = LocalDate.now(clock);
        LocalDate validTo = today.plusMonths(6);

        Organization transerco = organizationRepository.findByOrganizationCode("TRANSERCO")
                .orElseThrow(() -> new IllegalStateException("Missing organization TRANSERCO"));
        Organization metroOrg = organizationRepository.findByOrganizationCode("METRO")
                .orElseThrow(() -> new IllegalStateException("Missing organization METRO"));
        int transercoId = transerco.getOrganizationId();
        int metroId = metroOrg.getOrganizationId();

        Route bus01 = saveRoute("BUS_01", "Buýt 01 Bến xe Gia Lâm–Bến xe Yên Nghĩa", MODE_BUS, "BUS_CITY", true, today, system);
        Route bus02 = saveRoute("BUS_02", "Buýt 02 Bác Cổ–Bến xe Yên Nghĩa", MODE_BUS, "BUS_CITY", true, today, system);
        Route brt01 = saveRoute("BRT_01", "BRT 01 Bến xe Yên Nghĩa–Bến xe Kim Mã", MODE_BUS, "BUS_BRT", true, today, system);
        Route tour = saveRoute("BUS_TOUR_01", "Buýt du lịch Hồ Gươm (không miễn RING1)", MODE_BUS, "BUS_TOURIST", false, today,
                system);
        Route metro = saveRoute("METRO_2A", "Metro 2A Cát Linh–Yên Nghĩa", MODE_METRO, "METRO_LINE", false, today,
                system);

        for (Route r : new Route[] {bus01, bus02, brt01, tour}) {
            routeOperatorRepository.save(operator(r.getRouteId(), transercoId, today, validTo, system));
        }
        routeOperatorRepository.save(operator(metro.getRouteId(), metroId, today, validTo, system));

        RouteVariant bus01Out = saveVariant(bus01.getRouteId(), "OUT", "Buýt 01 chiều đi", (short) 1, 17000, today, system);
        RouteVariant bus01In = saveVariant(bus01.getRouteId(), "IN", "Buýt 01 chiều về", (short) 1, 17000, today, system);
        Stop busS01 = saveStop("BUS_S01", "Trần Nhật Duật", "BUS_STOP", "OUTSIDE", 21.028000, 105.850000, system);
        Stop busS02 = saveStop("BUS_S02", "Buýt điểm xuống 6 km", "BUS_STOP", "OUTSIDE", 21.030000, 105.852000, system);
        Stop busS03 = saveStop("BUS_S03", "Buýt cuối tuyến", "BUS_STOP", "OUTSIDE", 21.035000, 105.855000, system);
        Stop vd101 = saveStop("STOP_VD1_01", "Vành đai 1 điểm A", "BUS_STOP", "RING1", 21.027000, 105.849000, system);
        Stop vd102 = saveStop("STOP_VD1_02", "Vành đai 1 điểm B", "BUS_STOP", "RING1", 21.026000, 105.848000, system);
        link(bus01Out.getRouteVariantId(), (short) 1, busS01.getStopId(), 0, false, system);
        link(bus01Out.getRouteVariantId(), (short) 2, busS02.getStopId(), 6000, false, system);
        link(bus01Out.getRouteVariantId(), (short) 3, busS03.getStopId(), 15000, true, system);
        link(bus01Out.getRouteVariantId(), (short) 4, vd101.getStopId(), 16000, false, system);
        link(bus01Out.getRouteVariantId(), (short) 5, vd102.getStopId(), 17000, false, system);
        link(bus01In.getRouteVariantId(), (short) 1, vd102.getStopId(), 0, false, system);
        link(bus01In.getRouteVariantId(), (short) 2, vd101.getStopId(), 1000, false, system);
        link(bus01In.getRouteVariantId(), (short) 3, busS03.getStopId(), 2000, false, system);
        link(bus01In.getRouteVariantId(), (short) 4, busS02.getStopId(), 11000, false, system);
        link(bus01In.getRouteVariantId(), (short) 5, busS01.getStopId(), 17000, true, system);

        RouteVariant bus02Out = saveVariant(bus02.getRouteId(), "OUT", "Buýt 02 chiều đi", (short) 1, 12000, today, system);
        Stop b2s1 = saveStop("BUS_02_S01", "Kim Mã", "BUS_STOP", "OUTSIDE", 21.033200, 105.823400, system);
        Stop b2s2 = saveStop("BUS_02_S02", "Nguyễn Chí Thanh", "BUS_STOP", "OUTSIDE", 21.028500, 105.812000, system);
        Stop b2s3 = saveStop("BUS_02_S03", "Láng Hạ", "BUS_STOP", "RING1", 21.020100, 105.811500, system);
        Stop b2s4 = saveStop("BUS_02_S04", "Thái Hà", "BUS_STOP", "OUTSIDE", 21.015800, 105.820200, system);
        Stop b2s5 = saveStop("BUS_02_S05", "Giáp Bát", "BUS_STOP", "OUTSIDE", 20.998000, 105.841000, system);
        link(bus02Out.getRouteVariantId(), (short) 1, b2s1.getStopId(), 0, false, system);
        link(bus02Out.getRouteVariantId(), (short) 2, b2s2.getStopId(), 2500, false, system);
        link(bus02Out.getRouteVariantId(), (short) 3, b2s3.getStopId(), 4800, false, system);
        link(bus02Out.getRouteVariantId(), (short) 4, b2s4.getStopId(), 7200, false, system);
        link(bus02Out.getRouteVariantId(), (short) 5, b2s5.getStopId(), 12000, true, system);

        RouteVariant brtOut = saveVariant(brt01.getRouteId(), "OUT", "BRT chiều đi", (short) 1, 14000, today, system);
        Stop brt1 = saveStop("BRT_S01", "Yên Nghĩa BRT", "BUS_STOP", "OUTSIDE", 20.953000, 105.745000, system);
        Stop brt2 = saveStop("BRT_S02", "Hà Đông BRT", "BUS_STOP", "OUTSIDE", 20.971000, 105.777000, system);
        Stop brt3 = saveStop("BRT_S03", "La Thành BRT", "BUS_STOP", "OUTSIDE", 21.018000, 105.810000, system);
        Stop brt4 = saveStop("BRT_S04", "Kim Mã BRT", "BUS_STOP", "OUTSIDE", 21.033000, 105.823000, system);
        link(brtOut.getRouteVariantId(), (short) 1, brt1.getStopId(), 0, false, system);
        link(brtOut.getRouteVariantId(), (short) 2, brt2.getStopId(), 4500, false, system);
        link(brtOut.getRouteVariantId(), (short) 3, brt3.getStopId(), 10000, false, system);
        link(brtOut.getRouteVariantId(), (short) 4, brt4.getStopId(), 14000, true, system);

        RouteVariant tourOut = saveVariant(tour.getRouteId(), "OUT", "Tour chiều đi", (short) 1, 5000, today, system);
        Stop t1 = saveStop("TOUR_S01", "Hồ Gươm (tour)", "BUS_STOP", "RING1", 21.028500, 105.852000, system);
        Stop t2 = saveStop("TOUR_S02", "Nhà hát Lớn (tour)", "BUS_STOP", "RING1", 21.024200, 105.857800, system);
        Stop t3 = saveStop("TOUR_S03", "Lăng Bác (tour)", "BUS_STOP", "OUTSIDE", 21.036800, 105.834600, system);
        link(tourOut.getRouteVariantId(), (short) 1, t1.getStopId(), 0, false, system);
        link(tourOut.getRouteVariantId(), (short) 2, t2.getStopId(), 1800, false, system);
        link(tourOut.getRouteVariantId(), (short) 3, t3.getStopId(), 5000, true, system);

        RouteVariant metroOut = saveVariant(metro.getRouteId(), "OUT", "Metro 2A chiều đi", (short) 1, 12500, today, system);
        RouteVariant metroIn = saveVariant(metro.getRouteId(), "IN", "Metro 2A chiều về", (short) 1, 12500, today, system);
        Stop m01 = saveStop("METRO_G01", "Metro ga 1 Cát Linh", "METRO_STATION", "OUTSIDE", 21.040000, 105.840000, system);
        Stop m02 = saveStop("METRO_G02", "Metro ga 2 La Thành", "METRO_STATION", "OUTSIDE", 21.041000, 105.841000, system);
        Stop m03 = saveStop("METRO_G03", "Metro ga 3 Thái Hà", "METRO_STATION", "OUTSIDE", 21.042500, 105.842500, system);
        Stop m04 = saveStop("METRO_G04", "Metro ga 4 Láng", "METRO_STATION", "OUTSIDE", 21.044000, 105.844000, system);
        Stop m05 = saveStop("METRO_G05", "Metro ga 5 Nguyễn Trãi", "METRO_STATION", "OUTSIDE", 21.045500, 105.845500, system);
        Stop m06 = saveStop("METRO_G06", "Metro ga 6 Hà Đông", "METRO_STATION", "OUTSIDE", 21.047000, 105.847000, system);
        Stop m12 = saveStop("METRO_G12", "Metro ga 12 Yên Nghĩa", "METRO_STATION", "OUTSIDE", 21.050000, 105.850000, system);
        link(metroOut.getRouteVariantId(), (short) 1, m01.getStopId(), 0, false, system);
        link(metroOut.getRouteVariantId(), (short) 2, m02.getStopId(), 700, false, system);
        link(metroOut.getRouteVariantId(), (short) 3, m03.getStopId(), 2200, false, system);
        link(metroOut.getRouteVariantId(), (short) 4, m04.getStopId(), 4500, false, system);
        link(metroOut.getRouteVariantId(), (short) 5, m05.getStopId(), 7800, false, system);
        link(metroOut.getRouteVariantId(), (short) 6, m06.getStopId(), 10200, false, system);
        link(metroOut.getRouteVariantId(), (short) 7, m12.getStopId(), 12500, true, system);
        link(metroIn.getRouteVariantId(), (short) 1, m12.getStopId(), 0, false, system);
        link(metroIn.getRouteVariantId(), (short) 2, m06.getStopId(), 2300, false, system);
        link(metroIn.getRouteVariantId(), (short) 3, m05.getStopId(), 4700, false, system);
        link(metroIn.getRouteVariantId(), (short) 4, m04.getStopId(), 8000, false, system);
        link(metroIn.getRouteVariantId(), (short) 5, m03.getStopId(), 10300, false, system);
        link(metroIn.getRouteVariantId(), (short) 6, m02.getStopId(), 11800, false, system);
        link(metroIn.getRouteVariantId(), (short) 7, m01.getStopId(), 12500, true, system);

        log.info("[NetworkDemoSeeder.run] Seeded 5 routes and stops; devices filled by ensureDeviceOnEveryStop");
        systemLogService.log("NetworkDemoSeeder", "run", "INFO", "Expanded network demo seeded for /gate");
    }


    private static final ObjectMapper JSON = new ObjectMapper();

    // Route codes stay (rides and the 6 km fare case point at them). Only the display name drops the word "demo".
    // Bus 01 and 02 names: Transerco, compiled by the Vietnam National Administration of Tourism and BNEWS (2025).
    private void correctLegacyDemoNames() {
        renameRoute("BUS_01", "Buýt 01 Bến xe Gia Lâm–Bến xe Yên Nghĩa");
        renameRoute("BUS_02", "Buýt 02 Bác Cổ–Bến xe Yên Nghĩa");
        renameRoute("METRO_2B", "Metro 2 Nam Thăng Long–Trần Hưng Đạo");
        renameRoute("METRO_3B", "Metro 3 Yên Sở–Hoàng Mai");
        renameRoute("METRO_N01", "Metro Gia Lâm–Đông Anh");
        stopRepository.findByStopCode("BUS_S01").ifPresent(stop -> {
            if (stop.getStopName().toLowerCase().contains("demo")) {
                stop.setStopName("Trần Nhật Duật");
                stopRepository.save(stop);
            }
        });
    }

    private void renameRoute(String code, String name) {
        routeRepository.findByRouteCode(code).ifPresent(route -> {
            if (!name.equals(route.getRouteName())) {
                route.setRouteName(name);
                routeRepository.save(route);
            }
            for (RouteVariant variant : routeVariantRepository.findByRouteId(route.getRouteId())) {
                if (variant.getVariantName() == null || !variant.getVariantName().toLowerCase().contains("demo")) {
                    continue;
                }
                boolean back = "IN".equals(variant.getDirectionCode());
                variant.setVariantName(name + (back ? " chiều về" : " chiều đi"));
                routeVariantRepository.save(variant);
            }
        });
    }

    // Reads the real-network file and applies each line; safe to run again (UNI-79 Q18).
    private void applyRealNetwork(UUID system) {
        JsonNode root;
        try (InputStream in = new ClassPathResource("seed/hanoi-real-network.json").getInputStream()) {
            root = JSON.readTree(in);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read seed/hanoi-real-network.json", ex);
        }
        for (JsonNode line : root.path("lines")) {
            applyRealLine(line, system);
        }
    }

    // One line: station names, codes and coordinates are updated in place (same StopId), missing stations are created, and
    // the stop order of each direction is rebuilt when it differs. Cumulative distances come from the file (UNI-79 Q26).
    private void applyRealLine(JsonNode line, UUID system) {
        String routeCode = line.path("routeCode").asText();
        Route route = routeRepository.findByRouteCode(routeCode).orElse(null);
        if (route == null) {
            log.info("[NetworkDemoSeeder.applyRealLine] Route {} is not seeded, skipped", routeCode);
            return;
        }
        route.setRouteName(line.path("routeName").asText());
        routeRepository.save(route);

        String kind = line.path("kind").asText();
        List<Stop> stops = new java.util.ArrayList<>();
        List<Integer> cumulative = new java.util.ArrayList<>();
        for (JsonNode node : line.path("stops")) {
            String code = node.path("code").asText();
            Stop stop = stopRepository.findByStopCode(code).orElse(null);
            if (stop == null && node.hasNonNull("legacyCode")) {
                stop = stopRepository.findByStopCode(node.path("legacyCode").asText()).orElse(null);
            }
            if (stop == null) {
                stop = saveStop(code, node.path("name").asText(), kind, "OUTSIDE", node.path("latitude").asDouble(),
                        node.path("longitude").asDouble(), system);
            }
            stop.setStopCode(code);
            stop.setStopName(node.path("name").asText());
            stop.setLatitude(BigDecimal.valueOf(node.path("latitude").asDouble()));
            stop.setLongitude(BigDecimal.valueOf(node.path("longitude").asDouble()));
            stops.add(stopRepository.save(stop));
            cumulative.add(node.path("cumulativeM").asInt());
        }
        int total = cumulative.get(cumulative.size() - 1);

        for (RouteVariant variant : routeVariantRepository.findByRouteId(route.getRouteId())) {
            boolean back = "IN".equals(variant.getDirectionCode());
            List<RouteVariantStop> existing = routeVariantStopRepository
                    .findByRouteVariantIdOrderBySeqNoAsc(variant.getRouteVariantId());
            boolean same = existing.size() == stops.size();
            for (int i = 0; same && i < stops.size(); i++) {
                int at = back ? stops.size() - 1 - i : i;
                same = existing.get(i).getStopId().equals(stops.get(at).getStopId())
                        && existing.get(i).getCumulativeDistanceM() == (back ? total - cumulative.get(at) : cumulative.get(at));
            }
            variant.setVariantName(route.getRouteName() + (back ? " chiều về" : " chiều đi"));
            variant.setTotalDistanceM(total);
            routeVariantRepository.save(variant);
            if (same) {
                continue;
            }
            routeVariantStopRepository.deleteAll(existing);
            routeVariantStopRepository.flush();
            for (int i = 0; i < stops.size(); i++) {
                int at = back ? stops.size() - 1 - i : i;
                link(variant.getRouteVariantId(), (short) (i + 1), stops.get(at).getStopId(),
                        back ? total - cumulative.get(at) : cumulative.get(at), i == stops.size() - 1, system);
            }
        }
        log.info("[NetworkDemoSeeder.applyRealLine] Applied {} real stations to {}", stops.size(), routeCode);
        systemLogService.log("NetworkDemoSeeder", "applyRealLine", "INFO",
                "Applied " + stops.size() + " real stations to " + routeCode);
    }

    /**
     * Idempotent: one ACTIVE device per stop (metro GATE / bus BUS_VALIDATOR). Safe on re-run.
     */
    private void ensureDeviceOnEveryStop(UUID system) {
        Organization transerco = organizationRepository.findByOrganizationCode("TRANSERCO")
                .orElseThrow(() -> new IllegalStateException("Missing organization TRANSERCO"));
        Organization metroOrg = organizationRepository.findByOrganizationCode("METRO")
                .orElseThrow(() -> new IllegalStateException("Missing organization METRO"));
        int transercoId = transerco.getOrganizationId();
        int metroId = metroOrg.getOrganizationId();

        List<Stop> stops = stopRepository.findAll();
        int created = 0;
        for (Stop stop : stops) {
            if (afcDeviceRepository.existsByStopId(stop.getStopId())) {
                continue;
            }
            boolean metro = "METRO_STATION".equals(stop.getStopKind());
            String serial = (metro ? "METRO-GATE-" : "BUS-VAL-") + stop.getStopCode();
            if (afcDeviceRepository.existsByDeviceSerial(serial)) {
                serial = serial + "-" + stop.getStopId();
            }
            saveDevice(serial, metro ? "GATE" : "BUS_VALIDATOR", metro ? metroId : transercoId, stop.getStopId(),
                    system);
            created++;
        }
        log.info("[NetworkDemoSeeder.ensureDeviceOnEveryStop] stops={} createdDevices={}", stops.size(), created);
        systemLogService.log("NetworkDemoSeeder", "ensureDeviceOnEveryStop", "INFO",
                "stops=" + stops.size() + " created=" + created);
    }

    private void saveDevice(String serial, String type, int orgId, int stopId, UUID system) {
        afcDeviceRepository.save(AfcDevice.builder()
                .deviceSerial(serial)
                .deviceType(type)
                .organizationId(orgId)
                .stopId(stopId)
                .clockOffsetSeconds(0)
                .status("ACTIVE")
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());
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
