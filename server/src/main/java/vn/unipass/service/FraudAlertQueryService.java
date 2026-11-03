package vn.unipass.service;

import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.fraud.FraudAlertResponse;

public interface FraudAlertQueryService {

    PageResponse<FraudAlertResponse> listNewestFirst(int page, int size);
}
