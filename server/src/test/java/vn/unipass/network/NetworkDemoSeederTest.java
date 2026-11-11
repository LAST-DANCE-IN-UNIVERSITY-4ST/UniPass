package vn.unipass.network;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Organization;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.database.NetworkDemoSeeder;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.NetworkQuery;

/** UNI-59 T1–T9: seed layout Q4 and NetworkQuery over that seed. */
class NetworkDemoSeederTest extends NetworkScenarioSupport {

    @Autowired
    StopRepository stopRepository;

    @Autowired
    RouteRepository routeRepository;

    @Autowired
    RouteVariantRepository routeVariantRepository;

    @Autowired
    RouteVariantStopRepository routeVariantStopRepository;

    @Autowired
    AfcDeviceRepository afcDeviceRepository;

    @Autowired
    OrganizationRepository organizationRepository;

    @Autowired
    NetworkQuery networkQuery;

    @Autowired
    NetworkDemoSeeder networkDemoSeeder;

    @Test
    @DisplayName("T1 seed has exactly 8 stops with Q4 codes")
    void T1() {
        List<Stop> stops = stopRepository.findAll();
        assertThat(stops).hasSize(8);
        assertThat(stops.stream().map(Stop::getStopCode).collect(Collectors.toSet())).containsExactlyInAnyOrder(
                "BUS_S01", "BUS_S02", "BUS_S03", "STOP_VD1_01", "STOP_VD1_02",
                "METRO_G01", "METRO_G02", "METRO_G12");
    }

    @Test
    @DisplayName("T2 bus OUT cumulative metres and zones match Q4")
    void T2() {
        int busVariantId = busVariantId();
        Map<Short, RouteVariantStop> bySeq = links(busVariantId);
        assertThat(bySeq.get((short) 1).getCumulativeDistanceM()).isEqualTo(0);
        assertThat(bySeq.get((short) 2).getCumulativeDistanceM()).isEqualTo(6000);
        assertThat(bySeq.get((short) 3).getCumulativeDistanceM()).isEqualTo(15000);
        assertThat(bySeq.get((short) 3).getIsTerminal()).isTrue();
        assertThat(bySeq.get((short) 4).getCumulativeDistanceM()).isEqualTo(16000);
        assertThat(bySeq.get((short) 5).getCumulativeDistanceM()).isEqualTo(17000);

        Map<String, Stop> byCode = stopsByCode();
        assertThat(byCode.get("BUS_S01").getZoneCode()).isEqualTo("OUTSIDE");
        assertThat(byCode.get("BUS_S02").getZoneCode()).isEqualTo("OUTSIDE");
        assertThat(byCode.get("BUS_S03").getZoneCode()).isEqualTo("OUTSIDE");
        assertThat(byCode.get("STOP_VD1_01").getZoneCode()).isEqualTo("RING1");
        assertThat(byCode.get("STOP_VD1_02").getZoneCode()).isEqualTo("RING1");
    }

    @Test
    @DisplayName("T3 demo AFC device is fixed at BUS_S01 OUTSIDE")
    void T3() {
        Stop boarding = stopRepository.findByStopCode("BUS_S01").orElseThrow();
        assertThat(boarding.getZoneCode()).isEqualTo("OUTSIDE");
        List<AfcDevice> devices = afcDeviceRepository.findAll();
        assertThat(devices).hasSize(1);
        assertThat(devices.get(0).getStopId()).isEqualTo(boarding.getStopId());
        assertThat(devices.get(0).getDeviceSerial()).isEqualTo("BUS-VAL-DEMO-01");
    }

    @Test
    @DisplayName("T4 distanceMetres bus S01→S02 is 6000")
    void T4() {
        assertThat(networkQuery.distanceMetres(busVariantId(), 1, 2)).isEqualTo(6000);
    }

    @Test
    @DisplayName("T5 distanceToTerminalMetres from S01 is 15000")
    void T5() {
        assertThat(networkQuery.distanceToTerminalMetres(busVariantId(), 1)).isEqualTo(15000);
    }

    @Test
    @DisplayName("T6 reverse seq throws INVALID_STOP_SEQUENCE")
    void T6() {
        assertThatThrownBy(() -> networkQuery.distanceMetres(busVariantId(), 3, 1))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STOP_SEQUENCE);
    }

    @Test
    @DisplayName("T7 zoneCode BUS_S01 OUTSIDE and STOP_VD1_01 RING1")
    void T7() {
        Map<String, Stop> byCode = stopsByCode();
        assertThat(networkQuery.zoneCode(byCode.get("BUS_S01").getStopId())).isEqualTo("OUTSIDE");
        assertThat(networkQuery.zoneCode(byCode.get("STOP_VD1_01").getStopId())).isEqualTo("RING1");
    }

    @Test
    @DisplayName("T8 operatorOrganizationId bus=Transerco metro=Metro on seed date")
    void T8() {
        Organization transerco = organizationRepository.findByOrganizationCode("TRANSERCO").orElseThrow();
        Organization metro = organizationRepository.findByOrganizationCode("METRO").orElseThrow();
        LocalDate today = LocalDate.now(clock);
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        Route metroRoute = routeRepository.findByRouteCode("METRO_2A").orElseThrow();
        assertThat(networkQuery.operatorOrganizationId(bus.getRouteId(), today))
                .isEqualTo(transerco.getOrganizationId());
        assertThat(networkQuery.operatorOrganizationId(metroRoute.getRouteId(), today))
                .isEqualTo(metro.getOrganizationId());
    }

    @Test
    @DisplayName("T9 metro G01→G02 is 700 and G01→G12 is 12500")
    void T9() {
        int metroVariantId = metroVariantId();
        assertThat(networkQuery.distanceMetres(metroVariantId, 1, 2)).isEqualTo(700);
        assertThat(networkQuery.distanceMetres(metroVariantId, 1, 3)).isEqualTo(12500);
    }

    // The real stations of Metro 2A as the OSM-based seed file lists them (UNI-79 Q24, Q26); the file is the oracle.
    private JsonNode metro2aLine() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/seed/hanoi-real-network.json")) {
            for (JsonNode line : new ObjectMapper().readTree(in).path("lines")) {
                if ("METRO_2A".equals(line.path("routeCode").asText())) {
                    return line;
                }
            }
        }
        throw new IllegalStateException("METRO_2A is not in the seed file");
    }

    @Test
    @DisplayName("UNI-79 T17 every Metro 2A station has the name and coordinates of the OSM seed file")
    void uni79_t17_metro2aStationsMatchSeedFile() throws Exception {
        Map<String, Stop> byCode = stopsByCode();
        JsonNode stations = metro2aLine().path("stops");
        assertThat(stations.size()).isEqualTo(12);
        for (JsonNode station : stations) {
            Stop stop = byCode.get(station.path("code").asText());
            assertThat(stop).as(station.path("code").asText()).isNotNull();
            assertThat(stop.getStopName()).isEqualTo(station.path("name").asText());
            assertThat(stop.getLatitude()).isEqualByComparingTo(station.path("latitude").asText());
            assertThat(stop.getLongitude()).isEqualByComparingTo(station.path("longitude").asText());
        }
    }

    @Test
    @DisplayName("UNI-79 T16 running the seed again changes no id and adds no row; the locked 700 m and 12,500 m stay")
    void uni79_t16_seedAgainIsIdempotentAndKeepsLockedDistances() throws Exception {
        int stopsBefore = stopRepository.findAll().size();
        int catLinhId = stopRepository.findByStopCode("METRO_2A_CAT_LINH").orElseThrow().getStopId();
        int variantId = routeVariantRepository.findByRouteId(routeRepository.findByRouteCode("METRO_2A").orElseThrow().getRouteId())
                .stream().filter(v -> "OUT".equals(v.getDirectionCode())).findFirst().orElseThrow().getRouteVariantId();
        int linksBefore = routeVariantStopRepository.findByRouteVariantIdOrderBySeqNoAsc(variantId).size();

        networkDemoSeeder.run(null);

        assertThat(stopRepository.findAll()).hasSize(stopsBefore);
        assertThat(stopRepository.findByStopCode("METRO_2A_CAT_LINH").orElseThrow().getStopId()).isEqualTo(catLinhId);
        Map<Short, RouteVariantStop> bySeq = links(variantId);
        assertThat(bySeq).hasSize(linksBefore).hasSize(12);
        // Spec locked: station 1 to 2 = 700 m (8,595 VND) and station 1 to 12 = 12,500 m (18,625 VND).
        assertThat(bySeq.get((short) 1).getCumulativeDistanceM()).isEqualTo(0);
        assertThat(bySeq.get((short) 2).getCumulativeDistanceM()).isEqualTo(700);
        assertThat(bySeq.get((short) 12).getCumulativeDistanceM()).isEqualTo(12500);
    }

    private int busVariantId() {
        Route bus = routeRepository.findByRouteCode("BUS_01").orElseThrow();
        return routeVariantRepository.findByRouteId(bus.getRouteId()).get(0).getRouteVariantId();
    }

    private int metroVariantId() {
        Route metro = routeRepository.findByRouteCode("METRO_2A").orElseThrow();
        return routeVariantRepository.findByRouteId(metro.getRouteId()).get(0).getRouteVariantId();
    }

    private Map<Short, RouteVariantStop> links(int variantId) {
        return routeVariantStopRepository.findByRouteVariantIdOrderBySeqNoAsc(variantId).stream()
                .collect(Collectors.toMap(RouteVariantStop::getSeqNo, Function.identity()));
    }

    private Map<String, Stop> stopsByCode() {
        return stopRepository.findAll().stream()
                .collect(Collectors.toMap(Stop::getStopCode, Function.identity()));
    }
}
