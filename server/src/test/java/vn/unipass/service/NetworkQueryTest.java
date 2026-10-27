package vn.unipass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.enums.ZoneCode;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.impl.NetworkQueryImpl;
import vn.unipass.service.SystemLogService;

@ExtendWith(MockitoExtension.class)
class NetworkQueryTest {

    @Mock
    RouteVariantStopRepository routeVariantStopRepository;
    @Mock
    StopRepository stopRepository;
    @Mock
    RouteRepository routeRepository;
    @Mock
    SystemLogService systemLogService;

    @InjectMocks
    NetworkQueryImpl networkQuery;

    @Test
    void u5_zoneCode_returnsRing1WhenSeeded() {
        // Oracle: SPECS §1.2 UP-NET-02
        Stop stop = Stop.builder().stopId(1).zoneCode(ZoneCode.RING1).build();
        when(stopRepository.findById(1)).thenReturn(Optional.of(stop));
        assertEquals(ZoneCode.RING1, networkQuery.zoneCode(1));
    }

    @Test
    void u6_organizationIdOfRoute_returnsTransercoIdForBus() {
        // Oracle: Q58 BUS_01 → TRANSERCO
        Route route = Route.builder().routeId(10).organizationId(42).build();
        when(routeRepository.findById(10)).thenReturn(Optional.of(route));
        assertEquals(42, networkQuery.organizationIdOfRoute(10));
    }

    @Test
    void t4_distanceMetres_metroAdjacent_is700() {
        // Oracle: Q-SEED2 / 04 §1 — 700 m
        when(routeVariantStopRepository.findByRouteVariantIdAndStopId(5, 1))
                .thenReturn(Optional.of(RouteVariantStop.builder().cumulativeDistanceM(0).build()));
        when(routeVariantStopRepository.findByRouteVariantIdAndStopId(5, 2))
                .thenReturn(Optional.of(RouteVariantStop.builder().cumulativeDistanceM(700).build()));
        assertEquals(700, networkQuery.distanceMetres(5, 1, 2));
    }

    @Test
    void t5_distanceMetres_metroEnd_is12500() {
        // Oracle: Q-SEED2 / 04 §1 — 12_500 m
        when(routeVariantStopRepository.findByRouteVariantIdAndStopId(5, 1))
                .thenReturn(Optional.of(RouteVariantStop.builder().cumulativeDistanceM(0).build()));
        when(routeVariantStopRepository.findByRouteVariantIdAndStopId(5, 12))
                .thenReturn(Optional.of(RouteVariantStop.builder().cumulativeDistanceM(12_500).build()));
        assertEquals(12_500, networkQuery.distanceMetres(5, 1, 12));
    }
}
