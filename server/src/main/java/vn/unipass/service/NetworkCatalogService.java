package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.network.AfcDeviceResponse;
import vn.unipass.dto.response.network.RouteResponse;
import vn.unipass.dto.response.network.StopResponse;

/** Read-only network catalog for the demo gate (UNI-59 Q3 b). */
public interface NetworkCatalogService {

    List<RouteResponse> listRoutes();

    List<StopResponse> listStops();

    List<AfcDeviceResponse> listDevices();
}
