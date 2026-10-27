package vn.unipass.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import vn.unipass.constant.NetworkSeedConstants;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Organization;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.Stop;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.DirectionCode;
import vn.unipass.enums.UserType;
import vn.unipass.enums.ZoneCode;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.service.NetworkQuery;

@SpringBootTest
@AutoConfigureMockMvc
class NetworkSeedIT {

    @Autowired
    UserAccountRepository userAccountRepository;
    @Autowired
    OrganizationRepository organizationRepository;
    @Autowired
    RouteRepository routeRepository;
    @Autowired
    RouteVariantRepository routeVariantRepository;
    @Autowired
    StopRepository stopRepository;
    @Autowired
    RouteVariantStopRepository routeVariantStopRepository;
    @Autowired
    AfcDeviceRepository afcDeviceRepository;
    @Autowired
    NetworkQuery networkQuery;
    @Autowired
    MockMvc mockMvc;

    @Test
    void t1_seedHasBusAndMetroRoutes() {
        assertTrue(routeRepository.existsByRouteCode(NetworkSeedConstants.ROUTE_BUS_01));
        assertTrue(routeRepository.existsByRouteCode(NetworkSeedConstants.ROUTE_METRO_2A));
    }

    @Test
    void t2_seedHasEighteenStops() {
        assertEquals(18, stopRepository.count());
    }

    @Test
    void t3_ring1StopsReadable() {
        assertEquals(ZoneCode.RING1, stopRepository.findByStopCode("M2A_01").orElseThrow().getZoneCode());
        assertEquals(ZoneCode.RING1, stopRepository.findByStopCode("BUS01_01").orElseThrow().getZoneCode());
    }

    @Test
    void t4_t5_t6_networkQueryDistances() {
        Route metro = routeRepository.findByRouteCode(NetworkSeedConstants.ROUTE_METRO_2A).orElseThrow();
        RouteVariant metroOut = routeVariantRepository
                .findByRouteIdAndDirectionCodeAndVersion(metro.getRouteId(), DirectionCode.OUT, (short) 1)
                .orElseThrow();
        int m01 = stopRepository.findByStopCode("M2A_01").orElseThrow().getStopId();
        int m02 = stopRepository.findByStopCode("M2A_02").orElseThrow().getStopId();
        int m12 = stopRepository.findByStopCode("M2A_12").orElseThrow().getStopId();
        // Oracle: Q-SEED2 / 04 §1
        assertEquals(700, networkQuery.distanceMetres(metroOut.getRouteVariantId(), m01, m02));
        assertEquals(12_500, networkQuery.distanceMetres(metroOut.getRouteVariantId(), m01, m12));

        Route bus = routeRepository.findByRouteCode(NetworkSeedConstants.ROUTE_BUS_01).orElseThrow();
        RouteVariant busOut = routeVariantRepository
                .findByRouteIdAndDirectionCodeAndVersion(bus.getRouteId(), DirectionCode.OUT, (short) 1)
                .orElseThrow();
        int b01 = stopRepository.findByStopCode("BUS01_01").orElseThrow().getStopId();
        int b04 = stopRepository.findByStopCode("BUS01_04").orElseThrow().getStopId();
        assertEquals(6_000, networkQuery.distanceMetres(busOut.getRouteVariantId(), b01, b04));
    }

    @Test
    void t7_t8_routeOrganizations() {
        Route bus = routeRepository.findByRouteCode(NetworkSeedConstants.ROUTE_BUS_01).orElseThrow();
        Route metro = routeRepository.findByRouteCode(NetworkSeedConstants.ROUTE_METRO_2A).orElseThrow();
        Organization transerco =
                organizationRepository.findByOrganizationCode(NetworkSeedConstants.ORG_TRANSERCO).orElseThrow();
        Organization metroOrg =
                organizationRepository.findByOrganizationCode(NetworkSeedConstants.ORG_METRO_HN).orElseThrow();
        assertEquals(transerco.getOrganizationId(), networkQuery.organizationIdOfRoute(bus.getRouteId()));
        assertEquals(metroOrg.getOrganizationId(), networkQuery.organizationIdOfRoute(metro.getRouteId()));
    }

    @Test
    void t9_fiveOrganizationsNoSystemOrg() {
        assertEquals(5, organizationRepository.count());
        assertTrue(organizationRepository.existsByOrganizationCode(NetworkSeedConstants.ORG_FMC));
        assertTrue(organizationRepository.existsByOrganizationCode(NetworkSeedConstants.ORG_SOXD));
        assertTrue(organizationRepository.existsByOrganizationCode(NetworkSeedConstants.ORG_STC));
        assertTrue(organizationRepository.existsByOrganizationCode(NetworkSeedConstants.ORG_TRANSERCO));
        assertTrue(organizationRepository.existsByOrganizationCode(NetworkSeedConstants.ORG_METRO_HN));
        assertFalse(organizationRepository.existsByOrganizationCode("SYSTEM"));
    }

    @Test
    void t10_systemUserSeeded() {
        UserAccount system = userAccountRepository.findById(NetworkSeedConstants.SYSTEM_USER_ID).orElseThrow();
        assertEquals(UserType.SERVICE, system.getUserType());
        assertNull(system.getPasswordHash());
    }

    @Test
    void t11_devicesSeeded() {
        AfcDevice demo = afcDeviceRepository.findByDeviceSerial(NetworkSeedConstants.DEVICE_GATE_DEMO).orElseThrow();
        Organization metro =
                organizationRepository.findByOrganizationCode(NetworkSeedConstants.ORG_METRO_HN).orElseThrow();
        Stop m2a01 = stopRepository.findByStopCode("M2A_01").orElseThrow();
        assertEquals(metro.getOrganizationId(), demo.getOrganizationId());
        assertEquals(m2a01.getStopId(), demo.getStopId());

        AfcDevice busVal =
                afcDeviceRepository.findByDeviceSerial(NetworkSeedConstants.DEVICE_BUS_VAL_01).orElseThrow();
        Stop bus01 = stopRepository.findByStopCode("BUS01_01").orElseThrow();
        assertEquals(bus01.getStopId(), busVal.getStopId());
        assertTrue(afcDeviceRepository.existsByDeviceSerial(NetworkSeedConstants.DEVICE_GATE_M2A_01));
        assertTrue(afcDeviceRepository.existsByDeviceSerial(NetworkSeedConstants.DEVICE_GATE_M2A_12));
    }

    @Test
    void t12_variantsOutVersion1() {
        Route bus = routeRepository.findByRouteCode(NetworkSeedConstants.ROUTE_BUS_01).orElseThrow();
        Route metro = routeRepository.findByRouteCode(NetworkSeedConstants.ROUTE_METRO_2A).orElseThrow();
        RouteVariant busOut = routeVariantRepository
                .findByRouteIdAndDirectionCodeAndVersion(bus.getRouteId(), DirectionCode.OUT, (short) 1)
                .orElseThrow();
        RouteVariant metroOut = routeVariantRepository
                .findByRouteIdAndDirectionCodeAndVersion(metro.getRouteId(), DirectionCode.OUT, (short) 1)
                .orElseThrow();
        assertEquals(12_000, busOut.getTotalDistanceM());
        assertEquals(12_500, metroOut.getTotalDistanceM());
    }

    @Test
    void t13_routesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/routes")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void t14_getStopReturnsRing1() throws Exception {
        mockMvc.perform(get("/api/v1/stops/M2A_02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.zoneCode").value("RING1"));
    }
}
