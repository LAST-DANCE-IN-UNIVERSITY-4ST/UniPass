package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
import vn.unipass.service.FraudAlertQueryService;

@Tag(name = "Fraud", description = "Đo (Measure): fraud alerts from tap rules (UNI-100 Q2 a). Staff FRAUD:VIEW only.")
@RestController
@RequestMapping("/fraud-alerts")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudAlertController {

    FraudAlertQueryService fraudAlertQueryService;

    @Operation(summary = "List fraud alerts", description = "Newest first, paged. Requires FRAUD:VIEW.")
    @PreAuthorize("hasAuthority('FRAUD:VIEW')")
    @GetMapping
    public ApiResponse<PageResponse<FraudAlertResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(
                ResponseMessage.LIST_FRAUD_ALERTS_SUCCESS,
                fraudAlertQueryService.listNewestFirst(page, size));
    }
}
