package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import vn.unipass.enums.PaymentStatus;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.dto.request.wallet.CreateTopUpRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;
import vn.unipass.service.TopUpPaymentService;

@Tag(name = "Wallet", description = "Thu (Collect): wallet balance and top-up.")
@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TopUpPaymentController {

    TopUpPaymentService topUpPaymentService;

    @Operation(summary = "Ask to top up a wallet through the payment gateway",
            description = "Needs the WALLET:TOPUP permission and an Idempotency-Key header of 1 to 70 characters. Checks the owner, an ACTIVE wallet "
                    + "and the wallet PIN, then creates a PENDING payment and returns the signed gateway page address in paymentUrl. The wallet is "
                    + "NOT credited here: the money is added only when the gateway confirms the payment (IPN or a status check), within 15 minutes. "
                    + "The same key with the same amount returns the first answer. Source: .vibe/UNI-79/RESEARCH-payment.md §5; "
                    + "docs/database/05-account-wallet.md §4.5; UNI-79 Q11, Q12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The pending top-up request and the gateway address."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, the amount is not a multiple of 1,000 VND between 10,000 and 20,000,000 (INVALID_MONEY_AMOUNT), the PIN is wrong or malformed (WALLET_PIN_INCORRECT, PIN_FORMAT_INVALID), or the Idempotency-Key is missing or too long (IDEMPOTENCY_KEY_INVALID)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks the WALLET:TOPUP permission or does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No wallet exists for this transit account (WALLET_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The key was used with a different amount (IDEMPOTENCY_CONFLICT), no PIN is set (WALLET_PIN_NOT_SET) or the PIN is locked (WALLET_PIN_LOCKED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The transit account is not ACTIVE (WALLET_NOT_ACTIVE)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The payment gateway is off or not configured (PAYMENT_GATEWAY_DISABLED).")
    })
    @PreAuthorize("hasAuthority('WALLET:TOPUP')")
    @PostMapping("/{transitAccountId}/top-up-requests")
    public ApiResponse<TopUpRequestResponse> createTopUp(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Parameter(in = ParameterIn.HEADER, name = "Idempotency-Key", required = true,
                    description = "A key you make up for this request, 1 to 70 characters. Send the same key to retry safely.")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateTopUpRequest request,
            HttpServletRequest http) {
        IdempotentResult<TopUpRequestResponse> result = topUpPaymentService.createTopUp(transitAccountId, request,
                idempotencyKey, clientIp(http));
        return ApiResponse.success(ResponseMessage.CREATE_TOPUP_REQUEST_SUCCESS, result.body());
    }

    @Operation(summary = "List my open top-up requests",
            description = "Returns the caller's own top-up requests that are still PENDING and inside the payment window, newest first, each with "
                    + "the QR link (paymentUrl), appTransId, amount and expiresAt, so a rider who left the QR screen can continue. Only "
                    + "status=PENDING is accepted. A request that is expired, paid or failed is not listed. Source: UNI-83 Q5, Q10.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The open requests; an empty list when there is none."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "status is missing or is not PENDING (INVALID_KEY)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No wallet exists for this transit account (WALLET_NOT_FOUND).")
    })
    @GetMapping("/{transitAccountId}/top-up-requests")
    public ApiResponse<List<TopUpRequestResponse>> listPending(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Parameter(description = "Only PENDING is accepted.") @RequestParam(required = false) PaymentStatus status) {
        return ApiResponse.success(ResponseMessage.LIST_PENDING_TOPUPS_SUCCESS,
                topUpPaymentService.listPending(transitAccountId, status));
    }

    @Operation(summary = "Read one top-up request",
            description = "Returns the status of a top-up request of the caller's own wallet. A request that is still PENDING is first checked "
                    + "with the gateway, and is ended as FAILED when it is older than 15 minutes and was not paid. Source: UNI-79 Q12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The top-up request and its status."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No wallet (WALLET_NOT_FOUND) or no such request for this wallet (TOPUP_REQUEST_NOT_FOUND).")
    })
    @GetMapping("/{transitAccountId}/top-up-requests/{paymentId}")
    public ApiResponse<TopUpRequestResponse> getTopUp(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Parameter(description = "Payment line of the request.") @PathVariable UUID paymentId,
            HttpServletRequest http) {
        return ApiResponse.success(ResponseMessage.GET_TOPUP_REQUEST_SUCCESS,
                topUpPaymentService.getStatus(transitAccountId, paymentId, clientIp(http)));
    }

    // The caller's address as the gateway wants it: the first forwarded address behind a proxy, else the socket peer.
    private static String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return http.getRemoteAddr();
    }
}
