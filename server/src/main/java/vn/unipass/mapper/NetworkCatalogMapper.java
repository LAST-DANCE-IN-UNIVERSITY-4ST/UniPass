package vn.unipass.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.network.AfcDeviceResponse;
import vn.unipass.dto.response.network.RouteResponse;
import vn.unipass.dto.response.network.RouteStopOnRouteResponse;
import vn.unipass.dto.response.network.RouteStopSequenceResponse;
import vn.unipass.dto.response.network.StopResponse;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;

/** Entity → network catalog DTOs. Source: unipass-spring-boot MapStruct rule; UNI-59 / UNI-100. */
@Mapper(componentModel = "spring")
public interface NetworkCatalogMapper {

    RouteResponse toRouteResponse(Route route);

    StopResponse toStopResponse(Stop stop);

    @Mapping(target = "vehiclePlate", ignore = true)
    AfcDeviceResponse toDeviceResponse(AfcDevice device);

    @Mapping(target = "seqNo", source = "link.seqNo")
    @Mapping(target = "stopId", source = "stop.stopId")
    @Mapping(target = "stopCode", source = "stop.stopCode")
    @Mapping(target = "stopName", source = "stop.stopName")
    @Mapping(target = "zoneCode", source = "stop.zoneCode")
    @Mapping(target = "cumulativeDistanceM", source = "link.cumulativeDistanceM")
    @Mapping(target = "segmentDistanceM", source = "segmentDistanceM")
    @Mapping(target = "latitude", expression = "java(stop.getLatitude().doubleValue())")
    @Mapping(target = "longitude", expression = "java(stop.getLongitude().doubleValue())")
    @Mapping(target = "terminal", source = "link.isTerminal")
    RouteStopOnRouteResponse toStopOnRoute(RouteVariantStop link, Stop stop, int segmentDistanceM);

    @Mapping(target = "routeId", source = "route.routeId")
    @Mapping(target = "routeCode", source = "route.routeCode")
    @Mapping(target = "routeName", source = "route.routeName")
    @Mapping(target = "routeVariantId", source = "variant.routeVariantId")
    @Mapping(target = "directionCode", source = "variant.directionCode")
    @Mapping(target = "stops", source = "stops")
    RouteStopSequenceResponse toSequenceResponse(Route route, RouteVariant variant, List<RouteStopOnRouteResponse> stops);
}
