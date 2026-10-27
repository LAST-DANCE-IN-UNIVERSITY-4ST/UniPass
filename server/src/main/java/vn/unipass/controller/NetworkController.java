package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.network.AfcDeviceResponse;
import vn.unipass.dto.response.network.RouteResponse;
import vn.unipass.dto.response.network.RouteVariantStopResponse;
import vn.unipass.dto.response.network.StopResponse;
import vn.unipass.enums.DirectionCode;
import vn.unipass.service.NetworkCatalogService;
import vn.unipass.service.calculator.CatalogPageSupport;

@Tag(name = "Network", description = "Đo (Measure): read-only organization network catalog (routes, stops, devices).")
@RestController
@RequestMapping
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NetworkController {

    NetworkCatalogService networkCatalogService;

    @Operation(summary = "List routes (paged)",
            description = "Paged catalog of seeded routes. Optional q matches routeCode or routeName. "
                    + "Source: docs/database/02-organization-network.md; UNI-51 Q1–Q3.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "Paged routes."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400", description = "page or size out of range (INVALID_KEY).")
    })
    @GetMapping("/routes")
    public ApiResponse<PageResponse<RouteResponse>> listRoutes(
            @Parameter(description = "Optional contains filter on routeCode or routeName")
            @RequestParam(required = false) String q,
            @Parameter(description = "1-based page index")
            @RequestParam(defaultValue = "" + CatalogPageSupport.DEFAULT_PAGE) int page,
            @Parameter(description = "Page size (1..50)")
            @RequestParam(defaultValue = "" + CatalogPageSupport.DEFAULT_SIZE) int size) {
        return ApiResponse.success(ResponseMessage.NETWORK_CATALOG_SUCCESS,
                networkCatalogService.listRoutes(q, page, size));
    }

    @Operation(summary = "Get route by code",
            description = "Returns one route including organizationId. Business error: ROUTE_NOT_FOUND.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404", description = "Route code is unknown (ROUTE_NOT_FOUND).")
    })
    @GetMapping("/routes/{routeCode}")
    public ApiResponse<RouteResponse> getRoute(
            @Parameter(description = "Route code, for example BUS_01 or METRO_2A") @PathVariable String routeCode) {
        return ApiResponse.success(ResponseMessage.NETWORK_CATALOG_SUCCESS,
                networkCatalogService.getRouteByCode(routeCode));
    }

    @Operation(summary = "List stops on a route variant (paged)",
            description = "Ordered SeqNo with CumulativeDistanceM for direction Version 1. "
                    + "Optional q matches stopCode or stopName. Source: 02 §4.8; UNI-51 Q7.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "Paged variant stops."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400", description = "page or size out of range (INVALID_KEY)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404", description = "Route or variant is unknown (ROUTE_NOT_FOUND).")
    })
    @GetMapping("/routes/{routeCode}/variants/{directionCode}/stops")
    public ApiResponse<PageResponse<RouteVariantStopResponse>> listVariantStops(
            @PathVariable String routeCode,
            @Parameter(description = "OUT, IN, or LOOP") @PathVariable DirectionCode directionCode,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "" + CatalogPageSupport.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = "" + CatalogPageSupport.DEFAULT_SIZE) int size) {
        return ApiResponse.success(ResponseMessage.NETWORK_CATALOG_SUCCESS,
                networkCatalogService.listVariantStops(routeCode, directionCode, q, page, size));
    }

    @Operation(summary = "List stops (paged)",
            description = "Paged stops with ZoneCode. Optional q matches stopCode or stopName. UNI-51 Q3.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "Paged stops."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400", description = "page or size out of range (INVALID_KEY).")
    })
    @GetMapping("/stops")
    public ApiResponse<PageResponse<StopResponse>> listStops(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "" + CatalogPageSupport.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = "" + CatalogPageSupport.DEFAULT_SIZE) int size) {
        return ApiResponse.success(ResponseMessage.NETWORK_CATALOG_SUCCESS,
                networkCatalogService.listStops(q, page, size));
    }

    @Operation(summary = "Get stop by code",
            description = "Returns one stop including ZoneCode. Business error: STOP_NOT_FOUND.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404", description = "Stop code is unknown (STOP_NOT_FOUND).")
    })
    @GetMapping("/stops/{stopCode}")
    public ApiResponse<StopResponse> getStop(
            @Parameter(description = "Stop code, for example M2A_01") @PathVariable String stopCode) {
        return ApiResponse.success(ResponseMessage.NETWORK_CATALOG_SUCCESS,
                networkCatalogService.getStopByCode(stopCode));
    }

    @Operation(summary = "List AFC devices (paged)",
            description = "Paged seeded devices. Optional q matches deviceSerial. UNI-51 Q3.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "Paged devices."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400", description = "page or size out of range (INVALID_KEY).")
    })
    @GetMapping("/afc-devices")
    public ApiResponse<PageResponse<AfcDeviceResponse>> listDevices(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "" + CatalogPageSupport.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = "" + CatalogPageSupport.DEFAULT_SIZE) int size) {
        return ApiResponse.success(ResponseMessage.NETWORK_CATALOG_SUCCESS,
                networkCatalogService.listDevices(q, page, size));
    }
}
