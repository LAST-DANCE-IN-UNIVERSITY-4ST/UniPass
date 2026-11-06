package vn.unipass.service;

import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.ride.RideHistoryResponse;

/**
 * The logged-in passenger's own ride history, read from tblRide (domain 07, module Đo). Added to module Thu's code at
 * the user's request since no screen or endpoint existed yet for it (UNI-75 Q7); ownership of tblRide and the
 * matching/fare logic stays with Đo (docs/report/00-phan-cong.md).
 */
public interface RideHistoryService {

    /** The caller's own rides, newest BoardedAt first, paged. An account with no ride yet answers an empty page. */
    PageResponse<RideHistoryResponse> listMine(int page, int size);
}
