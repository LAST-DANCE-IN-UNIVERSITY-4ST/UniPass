package vn.unipass.service;

import vn.unipass.domain.ride.RideHistoryFilter;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.ride.RideHistoryResponse;

/**
 * The logged-in passenger's own ride history, read from tblRide (domain 07, module Đo). Added to module Thu's code at
 * the user's request since no screen or endpoint existed yet for it (UNI-75 Q7); ownership of tblRide and the
 * matching/fare logic stays with Đo (docs/report/00-phan-cong.md).
 */
public interface RideHistoryService {

    /**
     * The caller's own rides that match the filter, newest BoardedAt first, paged. An account with no matching ride answers
     * an empty page. from after to, or a text shorter than 2 or longer than 100 characters, is a 400 (UNI-80 Q8, G1, G3).
     */
    PageResponse<RideHistoryResponse> listMine(RideHistoryFilter filter, int page, int size);
}
