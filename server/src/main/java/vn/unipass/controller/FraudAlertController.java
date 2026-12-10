package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.guard.DismissFraudAlertsRequest;
import vn.unipass.dto.request.guard.ReviewFraudAlertRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.fraud.FraudAlertDetailResponse;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
import vn.unipass.service.FraudAlertQueryService;
import vn.unipass.service.FraudAlertReviewService;

@Tag(name = "Fraud", description = "Fraud alerts of the AI Guard and the tap rules: list, detail and the staff decision (UNI-100, UNI-97). Staff only; "
        + "a decision never blocks a card and never touches money.")
@RestController
@RequestMapping("/fraud-alerts")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudAlertController {

    FraudAlertQueryService fraudAlertQueryService;
    FraudAlertReviewService fraudAlertReviewService;

    @Operation(summary = "List fraud alerts", description = "Newest first, paged, optionally one status. Requires FRAUD:VIEW or AI:FRAUD_REVIEW.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "A page of alerts."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller holds neither permission.")})
    @PreAuthorize("hasAnyAuthority('FRAUD:VIEW', 'AI:FRAUD_REVIEW')")
    @GetMapping
    public ApiResponse<PageResponse<FraudAlertResponse>> list(
            @Parameter(description = "NEW, UNDER_REVIEW, CONFIRMED, FALSE_POSITIVE or DISMISSED; omit for all.") @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.LIST_FRAUD_ALERTS_SUCCESS, fraudAlertQueryService.list(status, page, size));
    }

    @Operation(summary = "One fraud alert", description = "The alert with its reasons, the seven features in the explanation, the evidence rides "
            + "(route and the two stops) and the card's taps in the previous 24 hours. Requires FRAUD:VIEW or AI:FRAUD_REVIEW.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller holds neither permission."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No alert with this id.")})
    @PreAuthorize("hasAnyAuthority('FRAUD:VIEW', 'AI:FRAUD_REVIEW')")
    @GetMapping("/{alertId}")
    public ApiResponse<FraudAlertDetailResponse> detail(@PathVariable UUID alertId) {
        return ApiResponse.success(ResponseMessage.FRAUD_ALERT_DETAIL_SUCCESS, fraudAlertQueryService.detail(alertId));
    }

    @Operation(summary = "Decide on an alert",
            description = "Moves the alert to UNDER_REVIEW, CONFIRMED, FALSE_POSITIVE or DISMISSED. A final status never changes again. CONFIRMED "
                    + "and FALSE_POSITIVE also make a training label (1 and 0). No card is blocked. Requires AI:FRAUD_REVIEW.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:FRAUD_REVIEW."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No alert with this id."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "FRAUD_ALERT_STATUS_INVALID: the move is not allowed.")})
    @PreAuthorize("hasAuthority('AI:FRAUD_REVIEW')")
    @PutMapping("/{alertId}/review")
    public ApiResponse<FraudAlertResponse> review(@PathVariable UUID alertId, @Valid @RequestBody ReviewFraudAlertRequest request) {
        return ApiResponse.success(ResponseMessage.FRAUD_ALERT_REVIEWED, fraudAlertReviewService.review(alertId, request.getStatus()));
    }

    @Operation(summary = "Dismiss many alerts",
            description = "Closes the chosen alerts as DISMISSED in one step, all or none. DISMISSED makes no training label. Requires AI:FRAUD_REVIEW.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:FRAUD_REVIEW."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "One of the alerts does not exist."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "One of the alerts is already in a final status.")})
    @PreAuthorize("hasAuthority('AI:FRAUD_REVIEW')")
    @PostMapping("/dismiss")
    public ApiResponse<List<FraudAlertResponse>> dismiss(@Valid @RequestBody DismissFraudAlertsRequest request) {
        return ApiResponse.success(ResponseMessage.FRAUD_ALERTS_DISMISSED, fraudAlertReviewService.dismissBatch(request.getAlertIds()));
    }
}
