package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.clearing.SettlementTaskResponse;
import vn.unipass.service.SettlementTaskService;

@Tag(name = "SettlementTask", description = "Chia & Duyệt (Clearing): the work waiting for the caller, by role.")
@RestController
@RequestMapping("/settlement-tasks")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SettlementTaskController {

    SettlementTaskService settlementTaskService;

    @Operation(summary = "List the caller's pending work",
            description = "Needs STATEMENT:CONFIRM, SETTLEMENT:RUN or SETTLEMENT:APPROVE. Returns the work for the permissions the caller holds: "
                    + "an operator's accountant sees the statements of their own organization to confirm or dispute, with the deadline; the maker "
                    + "sees runs to calculate, recalculate or submit; an approver sees runs waiting at their level, with the statements the system "
                    + "auto-confirmed. Read-only: nothing is sent to anyone. Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §8, §13.1 mục 6.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The pending work, empty when there is none."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller holds none of the three permissions.")
    })
    @PreAuthorize("hasAnyAuthority('STATEMENT:CONFIRM', 'SETTLEMENT:RUN', 'SETTLEMENT:APPROVE')")
    @GetMapping
    public ApiResponse<List<SettlementTaskResponse>> listTasks() {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_TASK_LIST_SUCCESS, settlementTaskService.listTasks());
    }
}
