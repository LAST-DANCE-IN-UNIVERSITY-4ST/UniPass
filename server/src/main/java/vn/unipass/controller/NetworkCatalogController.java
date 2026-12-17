package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.network.AfcDeviceResponse;
import vn.unipass.dto.response.network.RouteResponse;
import vn.unipass.dto.response.network.RouteStopSequenceResponse;
import vn.unipass.dto.response.network.StopResponse;
import vn.unipass.service.NetworkCatalogService;

/**
 * Read-only network catalog for the demo gate. Source: UNI-59 Q3 b; no CUD (Q1 a).
 */
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Network", description = "Đo (Measure): seeded routes, stops and AFC devices for the demo")
public class NetworkCatalogController {

    NetworkCatalogService networkCatalogService;

    @GetMapping("/routes")
    @SecurityRequirements
    @Operation(summary = "List routes",
            description = "Returns every seeded route. Source: UNI-59 Q3 b, UP-NET-07.")
    public ResponseEntity<ApiResponse<List<RouteResponse>>> listRoutes() {
        return ResponseEntity.ok(ApiResponse.<List<RouteResponse>>builder()
                .code(200)
                .message(ResponseMessage.LIST_ROUTES_SUCCESS.getMessage())
                .data(networkCatalogService.listRoutes())
                .build());
    }

    @GetMapping("/stops")
    @SecurityRequirements
    @Operation(summary = "List stops",
            description = "Returns every seeded stop with ZoneCode. Source: UNI-59 Q4, UP-NET-02.")
    public ResponseEntity<ApiResponse<List<StopResponse>>> listStops() {
        return ResponseEntity.ok(ApiResponse.<List<StopResponse>>builder()
                .code(200)
                .message(ResponseMessage.LIST_STOPS_SUCCESS.getMessage())
                .data(networkCatalogService.listStops())
                .build());
    }

    @GetMapping("/routes/{routeId}/stop-sequence")
    @SecurityRequirements
    @Operation(summary = "Route stop sequence",
            description = "Ordered stops with segment and cumulative distance (metres) for gate diagram. Demo uses first variant on route.")
    public ResponseEntity<ApiResponse<RouteStopSequenceResponse>> routeStopSequence(
            @PathVariable int routeId,
            @io.swagger.v3.oas.annotations.Parameter(description = "OUT or IN. Omitted: the first variant of the route")
            @org.springframework.web.bind.annotation.RequestParam(required = false) String direction) {
        return ResponseEntity.ok(ApiResponse.<RouteStopSequenceResponse>builder()
                .code(200)
                .message(ResponseMessage.ROUTE_STOP_SEQUENCE_SUCCESS.getMessage())
                .data(networkCatalogService.routeStopSequence(routeId, direction))
                .build());
    }

    @GetMapping("/afc-devices")
    @SecurityRequirements
    @Operation(summary = "List AFC devices",
            description = "Returns every seeded AFC device. Demo bus validator is at BUS_S01 (OUTSIDE). Source: UNI-59 Q4, UNI-58 Q11.")
    public ResponseEntity<ApiResponse<List<AfcDeviceResponse>>> listDevices() {
        return ResponseEntity.ok(ApiResponse.<List<AfcDeviceResponse>>builder()
                .code(200)
                .message(ResponseMessage.LIST_AFC_DEVICES_SUCCESS.getMessage())
                .data(networkCatalogService.listDevices())
                .build());
    }
}
