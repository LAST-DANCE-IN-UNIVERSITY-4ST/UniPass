package vn.unipass.database;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Organization;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteOperator;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.entity.UserAccount;
import vn.unipass.entity.Vehicle;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.RouteOperatorRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.repository.VehicleRepository;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.GpsStopMatcher;

/**
 * Seeds the real network from the files in seed/, with no flag, so a plain docker compose up -d --build gives the same data:
 * Metro 2A and 3.1 (metro-hanoi-timetable.json), BRT 01 (hanoi-real-network.json) and the seven Transerco bus routes
 * (transerco-route-stops.json, transerco-terminal-timetable.json). A route that already exists is left alone.
 * Distances: Metro 2A takes the cumulative metres of hanoi-real-network.json (station 1 to 2 = 700 m, 1 to 12 = 12,500 m are locked,
 * the rest derived); every other line sums the great-circle metres between consecutive stops, rounded down. These are derived
 * values, not published ones. Each bus gets its two door readers; each metro station and BRT stop gets one gate.
 * Source: .vibe/UNI-90/SPECS.md S1 to S9, R2, R3, U3; docs/database/van-ban-can-cu.md.
 */
@Slf4j
@Component
@Order(40)
@RequiredArgsConstructor
public class RealNetworkSeeder implements ApplicationRunner {

    private static final short MODE_BUS = 1;
    private static final short MODE_METRO = 2;
    // QĐ 3316/QĐ-UBND takes effect on 27/06/2025 (docs/database/can-cu-qd-3316.md §2.9): the fares are valid from then on.
    private static final LocalDate FROM = LocalDate.of(2025, 6, 27);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final RouteRepository routeRepository;
    private final RouteVariantRepository routeVariantRepository;
    private final StopRepository stopRepository;
    private final RouteVariantStopRepository routeVariantStopRepository;
    private final RouteOperatorRepository routeOperatorRepository;
    private final AfcDeviceRepository afcDeviceRepository;
    private final OrganizationRepository organizationRepository;
    private final VehicleRepository vehicleRepository;
    private final SystemLogService systemLogService;

    /** One stop of a line as read from a file, before distances are known. */
    private record StopSpec(String code, String name, String kind, double lat, double lon) {}

    // Seeds every line that is missing. Source: UNI-90 S1 to S9.
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        Ring1Zones zones = Ring1Zones.load(JSON);
        Organization transerco = organizationRepository.findByOrganizationCode("TRANSERCO")
                .orElseThrow(() -> new IllegalStateException("Missing organization TRANSERCO"));
        Organization metro = organizationRepository.findByOrganizationCode("METRO")
                .orElseThrow(() -> new IllegalStateException("Missing organization METRO"));
        JsonNode realNetwork = read("seed/hanoi-real-network.json");
        int before = (int) routeRepository.count();
        seedMetro(read("seed/metro-hanoi-timetable.json"), realNetwork, metro.getOrganizationId(), zones, system);
        seedBrt(realNetwork, transerco.getOrganizationId(), zones, system);
        seedBuses(read("seed/transerco-route-stops.json"), read("seed/transerco-terminal-timetable.json"),
                transerco.getOrganizationId(), zones, system);
        int added = (int) routeRepository.count() - before;
        log.info("[RealNetworkSeeder.run] Routes before={} added={}", before, added);
        systemLogService.log("RealNetworkSeeder", "run", "INFO", "routes added=" + added);
    }

    // Metro lines from the published timetable: 2A (12 stations) and 3.1 (8 stations). Source: UNI-90 S6.
    private void seedMetro(JsonNode timetable, JsonNode realNetwork, int orgId, Ring1Zones zones, UUID system) {
        for (JsonNode line : timetable.path("lines")) {
            String lineCode = line.path("code").asText();
            String routeCode = "METRO_" + lineCode.replace('.', '_');
            if (routeRepository.existsByRouteCode(routeCode)) {
                continue;
            }
            List<StopSpec> stops = new ArrayList<>();
            for (JsonNode station : line.path("stations")) {
                stops.add(new StopSpec("METRO_" + lineCode + "_" + station.path("slug").asText(), station.path("name").asText(),
                        "METRO_STATION", station.path("latitude").asDouble(), station.path("longitude").asDouble()));
            }
            int[] cumulative = "2A".equals(lineCode) ? lockedMetro2A(realNetwork, stops.size()) : greatCircle(stops);
            String routeName = "Metro " + lineCode + " " + line.path("name").asText();
            saveLine(routeCode, routeName, MODE_METRO, "METRO_LINE", false, orgId, stops, cumulative, zones, system);
            gatesOnEveryStop(stops, orgId, "METRO", system);
        }
    }

    // BRT 01 keeps the cumulative metres of hanoi-real-network.json (route geometry of OpenStreetMap relation 12031903). Source: UNI-90 S6.
    private void seedBrt(JsonNode realNetwork, int orgId, Ring1Zones zones, UUID system) {
        for (JsonNode line : realNetwork.path("lines")) {
            if (!"BRT_01".equals(line.path("routeCode").asText()) || routeRepository.existsByRouteCode("BRT_01")) {
                continue;
            }
            List<StopSpec> stops = new ArrayList<>();
            int[] cumulative = new int[line.path("stops").size()];
            int i = 0;
            for (JsonNode stop : line.path("stops")) {
                stops.add(new StopSpec(stop.path("code").asText(), stop.path("name").asText(), "BUS_STOP",
                        stop.path("latitude").asDouble(), stop.path("longitude").asDouble()));
                cumulative[i++] = stop.path("cumulativeM").asInt();
            }
            saveLine("BRT_01", line.path("routeName").asText(), MODE_BUS, "BUS_BRT", true, orgId, stops, cumulative, zones, system);
            gatesOnEveryStop(stops, orgId, "BRT", system);
        }
    }

    // The seven Transerco routes: one variant per direction (A = OUT, B = IN), real platforms and coordinates, vehicles from the
    // published vehicle count and two door readers each. Source: UNI-90 S3, S4, U3, R3.
    private void seedBuses(JsonNode routeStops, JsonNode timetable, int orgId, Ring1Zones zones, UUID system) {
        for (JsonNode route : routeStops.path("routes")) {
            String code = route.path("routeCode").asText();
            if (routeRepository.existsByRouteCode(code)) {
                continue;
            }
            JsonNode window = windowOf(timetable, code);
            String routeName = "Buýt " + code + " " + window.path("routeName").asText();
            Route saved = routeRepository.save(newRoute(code, routeName, MODE_BUS, "BUS_CITY", true, system));
            routeOperatorRepository.save(operator(saved.getRouteId(), orgId, system));
            for (JsonNode direction : route.path("directions")) {
                String dir = direction.path("direction").asText();
                String directionCode = "A".equals(dir) ? "OUT" : "IN";
                List<StopSpec> stops = new ArrayList<>();
                int n = 1;
                for (JsonNode stop : direction.path("stops")) {
                    stops.add(new StopSpec(String.format("BUS_%s_%s_%02d", code, dir, n++), stop.path("stopName").asText(), "BUS_STOP",
                            stop.path("latitude").asDouble(), stop.path("longitude").asDouble()));
                }
                saveVariantWithStops(saved, directionCode, routeName + ("OUT".equals(directionCode) ? " chiều đi" : " chiều về"),
                        stops, greatCircle(stops), zones, system);
            }
            seedVehicles(code, window.path("vehicleCount").asInt(), orgId, system);
        }
    }

    // One bus = one Vehicle (a demo label, not a real plate) with a boarding reader and an alighting reader. Source: UNI-90 U3.
    private void seedVehicles(String routeCode, int count, int orgId, UUID system) {
        for (int i = 1; i <= count; i++) {
            String label = String.format("Xe %s-%02d", routeCode, i);
            Vehicle vehicle = vehicleRepository.save(Vehicle.builder().plateNo(label).organizationId(orgId).modeId(MODE_BUS)
                    .status("ACTIVE").createdBy(system).updatedBy(system).rowVersion(null).build());
            reader(String.format("XE-%s-%02d-LEN", routeCode, i), vehicle.getVehicleId(), "BOARDING", orgId, system);
            reader(String.format("XE-%s-%02d-XUONG", routeCode, i), vehicle.getVehicleId(), "ALIGHTING", orgId, system);
        }
    }

    private void reader(String serial, int vehicleId, String door, int orgId, UUID system) {
        afcDeviceRepository.save(AfcDevice.builder().deviceSerial(serial).deviceType("VALIDATOR").organizationId(orgId)
                .vehicleId(vehicleId).doorRole(door).clockOffsetSeconds(0).status("ACTIVE").createdBy(system).updatedBy(system)
                .rowVersion(null).build());
    }

    // One gate per metro station and BRT shelter: those are closed stations with fixed gates. Source: UNI-90 S7, U3.
    private void gatesOnEveryStop(List<StopSpec> stops, int orgId, String prefix, UUID system) {
        for (StopSpec spec : stops) {
            Stop stop = stopRepository.findByStopCode(spec.code()).orElseThrow();
            afcDeviceRepository.save(AfcDevice.builder().deviceSerial(prefix + "-GATE-" + stop.getStopId()).deviceType("GATE")
                    .organizationId(orgId).stopId(stop.getStopId()).clockOffsetSeconds(0).status("ACTIVE").createdBy(system)
                    .updatedBy(system).rowVersion(null).build());
        }
    }

    // A route with an OUT variant and its mirrored IN variant, an operator, and the stops linked in order. Source: UNI-90 S3.
    private void saveLine(String routeCode, String routeName, short modeId, String kind, boolean subsidized, int orgId,
            List<StopSpec> stops, int[] cumulative, Ring1Zones zones, UUID system) {
        Route route = routeRepository.save(newRoute(routeCode, routeName, modeId, kind, subsidized, system));
        routeOperatorRepository.save(operator(route.getRouteId(), orgId, system));
        saveVariantWithStops(route, "OUT", routeName + " chiều đi", stops, cumulative, zones, system);
        List<StopSpec> reversed = new ArrayList<>(stops);
        java.util.Collections.reverse(reversed);
        int total = cumulative[cumulative.length - 1];
        int[] back = new int[cumulative.length];
        for (int i = 0; i < back.length; i++) {
            back[i] = total - cumulative[cumulative.length - 1 - i];
        }
        saveVariantWithStops(route, "IN", routeName + " chiều về", reversed, back, zones, system);
    }

    private void saveVariantWithStops(Route route, String directionCode, String name, List<StopSpec> stops, int[] cumulative,
            Ring1Zones zones, UUID system) {
        int total = cumulative[cumulative.length - 1];
        RouteVariant variant = routeVariantRepository.save(RouteVariant.builder().routeId(route.getRouteId())
                .directionCode(directionCode).variantName(name).version((short) 1).totalDistanceM(total).validFrom(FROM)
                .createdBy(system).updatedBy(system).rowVersion(null).build());
        for (int i = 0; i < stops.size(); i++) {
            StopSpec spec = stops.get(i);
            Stop stop = stopRepository.findByStopCode(spec.code())
                    .orElseGet(() -> stopRepository.save(Stop.builder().stopCode(spec.code()).stopName(spec.name())
                            .stopKind(spec.kind()).latitude(BigDecimal.valueOf(spec.lat())).longitude(BigDecimal.valueOf(spec.lon()))
                            .zoneCode(zones.zoneOf(spec.lat(), spec.lon())).status("ACTIVE").createdBy(system).updatedBy(system)
                            .rowVersion(null).build()));
            routeVariantStopRepository.save(RouteVariantStop.builder().routeVariantId(variant.getRouteVariantId())
                    .seqNo((short) (i + 1)).stopId(stop.getStopId()).cumulativeDistanceM(cumulative[i])
                    .isTerminal(i == stops.size() - 1).createdBy(system).updatedBy(system).rowVersion(null).build());
        }
    }

    private Route newRoute(String code, String name, short modeId, String kind, boolean subsidized, UUID system) {
        return Route.builder().routeCode(code).routeName(name).modeId(modeId).routeKind(kind).isSubsidized(subsidized)
                .openedDate(FROM).status("ACTIVE").createdBy(system).updatedBy(system).rowVersion(null).build();
    }

    private RouteOperator operator(int routeId, int orgId, UUID system) {
        return RouteOperator.builder().routeId(routeId).organizationId(orgId).validFrom(FROM).shareRatio(new BigDecimal("1.0000"))
                .operatorRole("PRIMARY").createdBy(system).updatedBy(system).rowVersion(null).build();
    }

    // Metro 2A metres: station 1 to 2 = 700 and 1 to 12 = 12,500 are locked in CLAUDE.md; the rest are read from the file (UNI-90 S5).
    private int[] lockedMetro2A(JsonNode realNetwork, int stations) {
        for (JsonNode line : realNetwork.path("lines")) {
            if ("METRO_2A".equals(line.path("routeCode").asText()) && line.path("stops").size() == stations) {
                int[] cumulative = new int[stations];
                int i = 0;
                for (JsonNode stop : line.path("stops")) {
                    cumulative[i++] = stop.path("cumulativeM").asInt();
                }
                return cumulative;
            }
        }
        throw new IllegalStateException("seed/hanoi-real-network.json holds no METRO_2A with " + stations + " stops");
    }

    // Great-circle metres between consecutive stops added up, each leg rounded down (UNI-90 S4). Derived, never shown to riders.
    private int[] greatCircle(List<StopSpec> stops) {
        int[] cumulative = new int[stops.size()];
        for (int i = 1; i < stops.size(); i++) {
            StopSpec a = stops.get(i - 1);
            StopSpec b = stops.get(i);
            cumulative[i] = cumulative[i - 1] + GpsStopMatcher.haversineMetres(a.lat(), a.lon(), b.lat(), b.lon());
        }
        return cumulative;
    }

    private JsonNode windowOf(JsonNode timetable, String code) {
        for (JsonNode route : timetable.path("routes")) {
            if (code.equals(route.path("routeCode").asText())) {
                return route;
            }
        }
        throw new IllegalStateException("seed/transerco-terminal-timetable.json holds no route " + code);
    }

    private JsonNode read(String path) {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return JSON.readTree(in);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read " + path, ex);
        }
    }
}
