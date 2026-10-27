package vn.unipass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.network.AfcDeviceResponse;
import vn.unipass.dto.response.network.RouteResponse;
import vn.unipass.dto.response.network.RouteVariantStopResponse;
import vn.unipass.dto.response.network.StopResponse;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Organization;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.enums.DeviceStatus;
import vn.unipass.enums.DeviceType;
import vn.unipass.enums.DirectionCode;
import vn.unipass.enums.OrganizationType;
import vn.unipass.enums.RouteStatus;
import vn.unipass.enums.StopStatus;
import vn.unipass.enums.ZoneCode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.impl.NetworkCatalogServiceImpl;

@ExtendWith(MockitoExtension.class)
class NetworkCatalogPagingTest {

    @Mock RouteRepository routeRepository;
    @Mock StopRepository stopRepository;
    @Mock RouteVariantRepository routeVariantRepository;
    @Mock RouteVariantStopRepository routeVariantStopRepository;
    @Mock AfcDeviceRepository afcDeviceRepository;
    @Mock OrganizationRepository organizationRepository;
    @Mock SystemLogService systemLogService;

    NetworkCatalogServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NetworkCatalogServiceImpl(
                routeRepository,
                stopRepository,
                routeVariantRepository,
                routeVariantStopRepository,
                afcDeviceRepository,
                organizationRepository,
                systemLogService);
    }

    @Test
    void T1_listRoutes_defaultPage() {
        // UNI-51 T1
        stubTwoRoutes();
        PageResponse<RouteResponse> page = service.listRoutes("", 1, 10);
        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
        assertEquals(2, page.getTotalElements());
        assertTrue(page.getItems().size() <= 10);
    }

    @Test
    void T2_listRoutes_qMetro() {
        // UNI-51 T2
        stubTwoRoutes();
        PageResponse<RouteResponse> page = service.listRoutes("METRO", 1, 10);
        assertEquals(1, page.getTotalElements());
        assertEquals("METRO_2A", page.getItems().getFirst().getRouteCode());
    }

    @Test
    void T3_listStops_qCode() {
        // UNI-51 T3
        Stop stop = stop(2, "M2A_02", "La Thành", ZoneCode.RING1);
        when(stopRepository.findAll()).thenReturn(List.of(stop));
        PageResponse<StopResponse> page = service.listStops("M2A_02", 1, 10);
        assertEquals(1, page.getTotalElements());
        assertEquals("RING1", page.getItems().getFirst().getZoneCode());
    }

    @Test
    void T4_listDevices_qGate() {
        // UNI-51 T4
        AfcDevice device = device(1, "GATE-M2A-01");
        when(afcDeviceRepository.findAll()).thenReturn(List.of(device));
        when(organizationRepository.findById(5)).thenReturn(Optional.of(org(5, "METRO_HN")));
        PageResponse<AfcDeviceResponse> page = service.listDevices("GATE", 1, 10);
        assertEquals(1, page.getTotalElements());
        assertEquals("GATE-M2A-01", page.getItems().getFirst().getDeviceSerial());
    }

    @Test
    void T5_listVariantStops_qLa() {
        // UNI-51 T5 / Q7 a
        Route route = route(2, "METRO_2A", "Cat Linh – Ha Dong", 2);
        RouteVariant variant = RouteVariant.builder()
                .routeVariantId(20)
                .routeId(2)
                .directionCode(DirectionCode.OUT)
                .version((short) 1)
                .build();
        Stop stop = stop(2, "M2A_02", "La Thành", ZoneCode.RING1);
        RouteVariantStop rvs = RouteVariantStop.builder()
                .routeVariantId(20)
                .stopId(2)
                .seqNo((short) 2)
                .cumulativeDistanceM(700)
                .build();
        when(routeRepository.findByRouteCode("METRO_2A")).thenReturn(Optional.of(route));
        when(routeVariantRepository.findByRouteIdAndDirectionCodeAndVersion(2, DirectionCode.OUT, (short) 1))
                .thenReturn(Optional.of(variant));
        when(routeVariantStopRepository.findByRouteVariantIdOrderBySeqNoAsc(20)).thenReturn(List.of(rvs));
        when(stopRepository.findById(2)).thenReturn(Optional.of(stop));

        PageResponse<RouteVariantStopResponse> page =
                service.listVariantStops("METRO_2A", DirectionCode.OUT, "La", 1, 10);
        assertEquals(1, page.getTotalElements());
        assertEquals(700, page.getItems().getFirst().getCumulativeDistanceM());
    }

    @Test
    void T6_size51_rejected() {
        // UNI-51 T6
        AppException ex = assertThrows(AppException.class, () -> service.listRoutes("", 1, 51));
        assertEquals(ErrorCode.INVALID_KEY, ex.getErrorCode());
    }

    @Test
    void T7_page0_rejected() {
        // UNI-51 T7
        AppException ex = assertThrows(AppException.class, () -> service.listStops("", 0, 10));
        assertEquals(ErrorCode.INVALID_KEY, ex.getErrorCode());
    }

    private void stubTwoRoutes() {
        when(routeRepository.findAll()).thenReturn(List.of(
                route(1, "BUS_01", "Bus demo", 1),
                route(2, "METRO_2A", "Cat Linh – Ha Dong", 2)));
        when(organizationRepository.findById(4)).thenReturn(Optional.of(org(4, "TRANSERCO")));
        when(organizationRepository.findById(5)).thenReturn(Optional.of(org(5, "METRO_HN")));
    }

    private static Route route(int id, String code, String name, int mode) {
        return Route.builder()
                .routeId(id)
                .routeCode(code)
                .routeName(name)
                .modeId((short) mode)
                .organizationId(mode == 1 ? 4 : 5)
                .isSubsidized(mode == 1)
                .status(RouteStatus.ACTIVE)
                .build();
    }

    private static Stop stop(int id, String code, String name, ZoneCode zone) {
        return Stop.builder()
                .stopId(id)
                .stopCode(code)
                .stopName(name)
                .zoneCode(zone)
                .status(StopStatus.ACTIVE)
                .build();
    }

    private static AfcDevice device(int id, String serial) {
        return AfcDevice.builder()
                .deviceId(id)
                .deviceSerial(serial)
                .deviceType(DeviceType.GATE)
                .organizationId(5)
                .stopId(1)
                .status(DeviceStatus.ACTIVE)
                .build();
    }

    private static Organization org(int id, String code) {
        return Organization.builder()
                .organizationId(id)
                .organizationCode(code)
                .organizationName(code)
                .organizationType(OrganizationType.METRO_OPERATOR)
                .isSettlementParty(true)
                .isActive(true)
                .build();
    }
}
