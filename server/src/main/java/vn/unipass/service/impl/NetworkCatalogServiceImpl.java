package vn.unipass.service.impl;

import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import vn.unipass.enums.DirectionCode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.NetworkCatalogService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.CatalogPageSupport;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NetworkCatalogServiceImpl implements NetworkCatalogService {

    RouteRepository routeRepository;
    StopRepository stopRepository;
    RouteVariantRepository routeVariantRepository;
    RouteVariantStopRepository routeVariantStopRepository;
    AfcDeviceRepository afcDeviceRepository;
    OrganizationRepository organizationRepository;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RouteResponse> listRoutes(String q, int page, int size) {
        log.info("NetworkCatalog.listRoutes q={} page={} size={}", q, page, size);
        CatalogPageSupport.validatePageSize(page, size);
        List<RouteResponse> filtered = routeRepository.findAll().stream()
                .map(this::toRouteResponse)
                .filter(row -> CatalogPageSupport.matchesQuery(q, row.getRouteCode(), row.getRouteName()))
                .toList();
        PageResponse<RouteResponse> result = CatalogPageSupport.slice(filtered, page, size);
        systemLogService.log("NetworkCatalogService", "listRoutes", "INFO",
                "q=" + q + " total=" + result.getTotalElements());
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public RouteResponse getRouteByCode(String routeCode) {
        log.info("NetworkCatalog.getRouteByCode code={}", routeCode);
        Route route = routeRepository.findByRouteCode(routeCode)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        return toRouteResponse(route);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StopResponse> listStops(String q, int page, int size) {
        log.info("NetworkCatalog.listStops q={} page={} size={}", q, page, size);
        CatalogPageSupport.validatePageSize(page, size);
        List<StopResponse> filtered = stopRepository.findAll().stream()
                .map(this::toStopResponse)
                .filter(row -> CatalogPageSupport.matchesQuery(q, row.getStopCode(), row.getStopName()))
                .toList();
        PageResponse<StopResponse> result = CatalogPageSupport.slice(filtered, page, size);
        systemLogService.log("NetworkCatalogService", "listStops", "INFO",
                "q=" + q + " total=" + result.getTotalElements());
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public StopResponse getStopByCode(String stopCode) {
        log.info("NetworkCatalog.getStopByCode code={}", stopCode);
        Stop stop = stopRepository.findByStopCode(stopCode)
                .orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
        return toStopResponse(stop);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RouteVariantStopResponse> listVariantStops(
            String routeCode, DirectionCode directionCode, String q, int page, int size) {
        log.info("NetworkCatalog.listVariantStops route={} direction={} q={} page={} size={}",
                routeCode, directionCode, q, page, size);
        CatalogPageSupport.validatePageSize(page, size);
        Route route = routeRepository.findByRouteCode(routeCode)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        RouteVariant variant = routeVariantRepository
                .findByRouteIdAndDirectionCodeAndVersion(route.getRouteId(), directionCode, (short) 1)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        List<RouteVariantStopResponse> filtered = routeVariantStopRepository
                .findByRouteVariantIdOrderBySeqNoAsc(variant.getRouteVariantId())
                .stream()
                .map(this::toVariantStopResponse)
                .filter(row -> CatalogPageSupport.matchesQuery(q, row.getStopCode(), row.getStopName()))
                .toList();
        return CatalogPageSupport.slice(filtered, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AfcDeviceResponse> listDevices(String q, int page, int size) {
        log.info("NetworkCatalog.listDevices q={} page={} size={}", q, page, size);
        CatalogPageSupport.validatePageSize(page, size);
        List<AfcDeviceResponse> filtered = afcDeviceRepository.findAll().stream()
                .map(this::toDeviceResponse)
                .filter(row -> CatalogPageSupport.matchesQuery(q, row.getDeviceSerial()))
                .toList();
        PageResponse<AfcDeviceResponse> result = CatalogPageSupport.slice(filtered, page, size);
        systemLogService.log("NetworkCatalogService", "listDevices", "INFO",
                "q=" + q + " total=" + result.getTotalElements());
        return result;
    }

    private RouteResponse toRouteResponse(Route route) {
        String orgCode = organizationRepository.findById(route.getOrganizationId())
                .map(Organization::getOrganizationCode)
                .orElse(null);
        return RouteResponse.builder()
                .routeId(route.getRouteId())
                .routeCode(route.getRouteCode())
                .routeName(route.getRouteName())
                .modeId(route.getModeId())
                .organizationId(route.getOrganizationId())
                .organizationCode(orgCode)
                .isSubsidized(route.getIsSubsidized())
                .status(route.getStatus().name())
                .build();
    }

    private StopResponse toStopResponse(Stop stop) {
        return StopResponse.builder()
                .stopId(stop.getStopId())
                .stopCode(stop.getStopCode())
                .stopName(stop.getStopName())
                .zoneCode(stop.getZoneCode().name())
                .status(stop.getStatus().name())
                .build();
    }

    private RouteVariantStopResponse toVariantStopResponse(RouteVariantStop row) {
        Stop stop = stopRepository.findById(row.getStopId())
                .orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
        return RouteVariantStopResponse.builder()
                .seqNo(row.getSeqNo())
                .stopId(row.getStopId())
                .stopCode(stop.getStopCode())
                .stopName(stop.getStopName())
                .cumulativeDistanceM(row.getCumulativeDistanceM())
                .zoneCode(stop.getZoneCode().name())
                .build();
    }

    private AfcDeviceResponse toDeviceResponse(AfcDevice device) {
        String orgCode = organizationRepository.findById(device.getOrganizationId())
                .map(Organization::getOrganizationCode)
                .orElse(null);
        String stopCode = null;
        if (device.getStopId() != null) {
            stopCode = stopRepository.findById(device.getStopId()).map(Stop::getStopCode).orElse(null);
        }
        return AfcDeviceResponse.builder()
                .deviceId(device.getDeviceId())
                .deviceSerial(device.getDeviceSerial())
                .deviceType(device.getDeviceType().name())
                .organizationId(device.getOrganizationId())
                .organizationCode(orgCode)
                .stopId(device.getStopId())
                .stopCode(stopCode)
                .status(device.getStatus().name())
                .build();
    }
}
