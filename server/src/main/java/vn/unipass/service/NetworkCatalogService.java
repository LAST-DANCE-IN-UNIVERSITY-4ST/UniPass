package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.network.AfcDeviceResponse;
import vn.unipass.dto.response.network.RouteResponse;
import vn.unipass.dto.response.network.RouteStopSequenceResponse;
import vn.unipass.dto.response.network.StopResponse;

/** Read-only network catalog for the demo gate (UNI-59 Q3 b). */
public interface NetworkCatalogService {

    List<RouteResponse> listRoutes();

    List<StopResponse> listStops();

    List<AfcDeviceResponse> listDevices();

    /** Ordered stops with cumulative metres for demo gate diagram. Source: tblRouteVariantStop, UNI-59. */
    RouteStopSequenceResponse routeStopSequence(int routeId);

    /** The stops of the variant that runs in the given direction (OUT or IN); the first variant when direction is null. Source: UNI-90 U5. */
    RouteStopSequenceResponse routeStopSequence(int routeId, String directionCode);
}
