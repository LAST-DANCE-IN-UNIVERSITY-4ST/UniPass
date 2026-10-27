package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.enums.ZoneCode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.NetworkQuery;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.CumulativeDistanceCalculator;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NetworkQueryImpl implements NetworkQuery {

    RouteVariantStopRepository routeVariantStopRepository;
    StopRepository stopRepository;
    RouteRepository routeRepository;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public int distanceMetres(int routeVariantId, int originStopId, int destinationStopId) {
        log.info("NetworkQuery.distanceMetres variant={} origin={} destination={}",
                routeVariantId, originStopId, destinationStopId);
        int originCum = cumulativeOnVariant(routeVariantId, originStopId);
        int destinationCum = cumulativeOnVariant(routeVariantId, destinationStopId);
        int metres = CumulativeDistanceCalculator.metresBetween(originCum, destinationCum);
        systemLogService.log("NetworkQuery", "distanceMetres", "INFO",
                "variant=" + routeVariantId + " metres=" + metres);
        return metres;
    }

    @Override
    @Transactional(readOnly = true)
    public ZoneCode zoneCode(int stopId) {
        log.info("NetworkQuery.zoneCode stopId={}", stopId);
        Stop stop = stopRepository.findById(stopId)
                .orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
        return stop.getZoneCode();
    }

    @Override
    @Transactional(readOnly = true)
    public int organizationIdOfRoute(int routeId) {
        log.info("NetworkQuery.organizationIdOfRoute routeId={}", routeId);
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        return route.getOrganizationId();
    }

    private int cumulativeOnVariant(int routeVariantId, int stopId) {
        RouteVariantStop row = routeVariantStopRepository
                .findByRouteVariantIdAndStopId(routeVariantId, stopId)
                .orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
        return row.getCumulativeDistanceM();
    }
}
