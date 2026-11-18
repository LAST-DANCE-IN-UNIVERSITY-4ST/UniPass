package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.log.SystemLogResponse;
import vn.unipass.service.SystemLogQueryService;

@Tag(name = "SystemLog", description = "Read-only staff view of tblSystemLog. No delete.")
@RestController
@RequestMapping("/system-logs")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SystemLogController {

    SystemLogQueryService systemLogQueryService;

    @Operation(
            summary = "Search system logs",
            description = "Staff session only. Filters by feature (wallet, ticket, ride, gate, clearing, docker, system), "
                    + "level INFO/WARN/ERROR, createdAt range, and a substring of Message. "
                    + "Rows are newest first. This endpoint does not delete or update tblSystemLog.")
    @PreAuthorize("@staffAccess.isStaff()")
    @GetMapping
    public ApiResponse<PageResponse<SystemLogResponse>> search(
            @RequestParam(required = false) String feature,
            @RequestParam(required = false) List<String> level,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ApiResponse.success(
                ResponseMessage.LIST_SYSTEM_LOGS_SUCCESS,
                systemLogQueryService.search(feature, level, from, to, q, page, size));
    }
}
