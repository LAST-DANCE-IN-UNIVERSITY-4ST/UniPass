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
import vn.unipass.mapper.NetworkCatalogMapper;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.repository.VehicleRepository;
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
    VehicleRepository vehicleRepository;
    NetworkCatalogMapper networkCatalogMapper;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public List<RouteResponse> listRoutes() {
        log.info("[NetworkCatalog.listRoutes]");
        List<RouteResponse> list = routeRepository.findAll().stream()
                .map(networkCatalogMapper::toRouteResponse)
                .toList();
        systemLogService.log("NetworkCatalog", "listRoutes", "INFO", "count=" + list.size());
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StopResponse> listStops() {
        log.info("[NetworkCatalog.listStops]");
        List<StopResponse> list = stopRepository.findAll().stream()
                .map(networkCatalogMapper::toStopResponse)
                .toList();
        systemLogService.log("NetworkCatalog", "listStops", "INFO", "count=" + list.size());
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AfcDeviceResponse> listDevices() {
        log.info("[NetworkCatalog.listDevices]");
        java.util.Map<Integer, String> plates = new java.util.HashMap<>();
        vehicleRepository.findAll().forEach(vehicle -> plates.put(vehicle.getVehicleId(), vehicle.getPlateNo()));
        List<AfcDeviceResponse> list = afcDeviceRepository.findAll().stream()
                .map(device -> {
                    AfcDeviceResponse response = networkCatalogMapper.toDeviceResponse(device);
                    response.setVehiclePlate(device.getVehicleId() == null ? null : plates.get(device.getVehicleId()));
                    return response;
                })
                .toList();
        systemLogService.log("NetworkCatalog", "listDevices", "INFO", "count=" + list.size());
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public RouteStopSequenceResponse routeStopSequence(int routeId) {
        return routeStopSequence(routeId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public RouteStopSequenceResponse routeStopSequence(int routeId, String directionCode) {
        log.info("[NetworkCatalog.routeStopSequence] routeId={} direction={}", routeId, directionCode);
        Route route = routeRepository.findById(routeId).orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        RouteVariant variant = routeVariantRepository.findByRouteId(routeId).stream()
                .filter(v -> directionCode == null || directionCode.equalsIgnoreCase(v.getDirectionCode()))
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
            stops.add(networkCatalogMapper.toStopOnRoute(link, stop, cumulative - prevCumulative));
            prevCumulative = cumulative;
        }
        systemLogService.log("NetworkCatalog", "routeStopSequence", "INFO",
                "routeId=" + routeId + " stops=" + stops.size());
        return networkCatalogMapper.toSequenceResponse(route, variant, stops);
    }
}
