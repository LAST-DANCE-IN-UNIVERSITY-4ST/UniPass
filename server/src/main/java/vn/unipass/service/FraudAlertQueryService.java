package vn.unipass.service;

import java.util.UUID;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.fraud.FraudAlertDetailResponse;
import vn.unipass.dto.response.fraud.FraudAlertResponse;

public interface FraudAlertQueryService {

    PageResponse<FraudAlertResponse> listNewestFirst(int page, int size);

    /** Alerts newest first, optionally only one status (NEW, UNDER_REVIEW, CONFIRMED, FALSE_POSITIVE, DISMISSED). Source: UP-AI-01. */
    PageResponse<FraudAlertResponse> list(String status, int page, int size);

    /** One alert with its evidence rides. Source: docs/database/10-ai.md §4.3, §4.4. */
    FraudAlertDetailResponse detail(UUID alertId);
}
