package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.fraud.FraudAlertResponse;

public interface FraudAlertQueryService {

    List<FraudAlertResponse> listNewestFirst();
}
