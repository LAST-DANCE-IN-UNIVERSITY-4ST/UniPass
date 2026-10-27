package vn.unipass.service;

import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.network.AfcDeviceResponse;
import vn.unipass.dto.response.network.RouteResponse;
import vn.unipass.dto.response.network.RouteVariantStopResponse;
import vn.unipass.dto.response.network.StopResponse;
import vn.unipass.enums.DirectionCode;

public interface NetworkCatalogService {

    PageResponse<RouteResponse> listRoutes(String q, int page, int size);

    RouteResponse getRouteByCode(String routeCode);

    PageResponse<StopResponse> listStops(String q, int page, int size);

    StopResponse getStopByCode(String stopCode);

    PageResponse<RouteVariantStopResponse> listVariantStops(
            String routeCode, DirectionCode directionCode, String q, int page, int size);

    PageResponse<AfcDeviceResponse> listDevices(String q, int page, int size);
}
