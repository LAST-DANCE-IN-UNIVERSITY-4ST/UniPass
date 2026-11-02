package vn.unipass.service.impl;

import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.network.AfcDeviceResponse;
import vn.unipass.dto.response.network.RouteResponse;
import vn.unipass.dto.response.network.RouteStopOnRouteResponse;
import vn.unipass.dto.response.network.RouteStopSequenceResponse;
import vn.unipass.dto.response.network.StopResponse;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.NetworkCatalogService;
import vn.unipass.service.SystemLogService;

/** Lists seeded routes, stops and devices. Source: UNI-59 Q3 b. */
@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NetworkCatalogServiceImpl implements NetworkCatalogService {

    RouteRepository routeRepository;
    RouteVariantRepository routeVariantRepository;
    RouteVariantStopRepository routeVariantStopRepository;
    StopRepository stopRepository;
    AfcDeviceRepository afcDeviceRepository;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public List<RouteResponse> listRoutes() {
        log.info("[NetworkCatalog.listRoutes]");
        List<RouteResponse> list = routeRepository.findAll().stream()
                .map(r -> RouteResponse.builder()
                        .routeId(r.getRouteId())
                        .routeCode(r.getRouteCode())
                        .routeName(r.getRouteName())
                        .modeId(r.getModeId())
                        .routeKind(r.getRouteKind())
                        .isSubsidized(r.getIsSubsidized())
                        .status(r.getStatus())
                        .build())
                .toList();
        systemLogService.log("NetworkCatalog", "listRoutes", "INFO", "count=" + list.size());
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StopResponse> listStops() {
        log.info("[NetworkCatalog.listStops]");
        List<StopResponse> list = stopRepository.findAll().stream()
                .map(s -> StopResponse.builder()
                        .stopId(s.getStopId())
                        .stopCode(s.getStopCode())
                        .stopName(s.getStopName())
                        .stopKind(s.getStopKind())
                        .zoneCode(s.getZoneCode())
                        .status(s.getStatus())
                        .build())
                .toList();
        systemLogService.log("NetworkCatalog", "listStops", "INFO", "count=" + list.size());
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AfcDeviceResponse> listDevices() {
        log.info("[NetworkCatalog.listDevices]");
        List<AfcDeviceResponse> list = afcDeviceRepository.findAll().stream()
                .map(d -> AfcDeviceResponse.builder()
                        .deviceId(d.getDeviceId())
                        .deviceSerial(d.getDeviceSerial())
                        .deviceType(d.getDeviceType())
                        .organizationId(d.getOrganizationId())
                        .stopId(d.getStopId())
                        .status(d.getStatus())
                        .build())
                .toList();
        systemLogService.log("NetworkCatalog", "listDevices", "INFO", "count=" + list.size());
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public RouteStopSequenceResponse routeStopSequence(int routeId) {
        log.info("[NetworkCatalog.routeStopSequence] routeId={}", routeId);
        Route route = routeRepository.findById(routeId).orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        RouteVariant variant = routeVariantRepository.findByRouteId(routeId).stream()
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND));
        var links = routeVariantStopRepository.findByRouteVariantIdOrderBySeqNoAsc(variant.getRouteVariantId());
        if (links.isEmpty()) {
            throw new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND);
        }
        int prevCumulative = 0;
        var stops = new java.util.ArrayList<RouteStopOnRouteResponse>();
        for (RouteVariantStop link : links) {
            Stop stop = stopRepository.findById(link.getStopId())
                    .orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
            int cumulative = link.getCumulativeDistanceM();
            stops.add(RouteStopOnRouteResponse.builder()
                    .seqNo(link.getSeqNo())
                    .stopId(stop.getStopId())
                    .stopCode(stop.getStopCode())
                    .stopName(stop.getStopName())
                    .zoneCode(stop.getZoneCode())
                    .cumulativeDistanceM(cumulative)
                    .segmentDistanceM(cumulative - prevCumulative)
                    .latitude(stop.getLatitude().doubleValue())
                    .longitude(stop.getLongitude().doubleValue())
                    .terminal(link.getIsTerminal())
                    .build());
            prevCumulative = cumulative;
        }
        systemLogService.log("NetworkCatalog", "routeStopSequence", "INFO",
                "routeId=" + routeId + " stops=" + stops.size());
        return RouteStopSequenceResponse.builder()
                .routeId(route.getRouteId())
                .routeCode(route.getRouteCode())
                .routeName(route.getRouteName())
                .routeVariantId(variant.getRouteVariantId())
                .directionCode(variant.getDirectionCode())
                .stops(stops)
                .build();
    }
}
