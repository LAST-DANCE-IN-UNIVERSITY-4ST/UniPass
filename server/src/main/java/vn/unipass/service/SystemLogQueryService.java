package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.List;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.log.SystemLogResponse;

public interface SystemLogQueryService {

    PageResponse<SystemLogResponse> search(
            String feature,
            List<String> levels,
            OffsetDateTime from,
            OffsetDateTime to,
            String query,
            int page,
            int size);
}
