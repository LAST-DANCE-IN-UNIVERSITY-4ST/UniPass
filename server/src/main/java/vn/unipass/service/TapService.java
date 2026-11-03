package vn.unipass.service;

import vn.unipass.dto.request.tap.TapRequest;
import vn.unipass.dto.response.tap.TapResponse;

/** Processes one gate tap into tblTapEvent and tblRide. Source: srs-07 UP-RIDE-01..09. */
public interface TapService {

    TapResponse processTap(TapRequest request);
}
