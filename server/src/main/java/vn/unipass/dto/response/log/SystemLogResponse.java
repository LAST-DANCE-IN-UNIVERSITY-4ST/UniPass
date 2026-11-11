package vn.unipass.dto.response.log;

import java.time.OffsetDateTime;

/** One row of tblSystemLog for the staff log viewer. {@code feature} is derived from ServiceName. */
public record SystemLogResponse(
        Long logId,
        OffsetDateTime createdAt,
        String logLevel,
        String feature,
        String serviceName,
        String methodName,
        String message) {}
