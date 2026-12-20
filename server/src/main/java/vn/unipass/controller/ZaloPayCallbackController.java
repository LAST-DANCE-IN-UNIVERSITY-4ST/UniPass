package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.payment.ZaloPayCallbackRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.payment.ZaloPayCallbackResponse;
import vn.unipass.dto.response.wallet.TopUpReturnResponse;
import vn.unipass.service.TopUpPaymentService;

@Tag(name = "Wallet", description = "Thu (Collect): wallet balance and top-up.")
@RestController
@RequestMapping("/payments/zalopay")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ZaloPayCallbackController {

    TopUpPaymentService topUpPaymentService;

    @Operation(summary = "ZaloPay return check",
            description = "Called by the result page after the browser comes back from ZaloPay, with app_trans_id. No session is needed. "
                    + "The payment result is taken from a server-to-server query, never from the redirect. ZaloPay is asked at most once every 10 seconds per order (2 seconds when fresh=true); in between the stored state is answered from the database, so the screen can ask every few seconds. "
                    + "Source: https://developer.zalopay.vn/v2/general/overview.html ; UNI-79 Q23.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Status, amount, order code, expiry and the sandbox flag after the query. No payment id or wallet id."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such top-up request."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The payment gateway is off.")
    })
    @SecurityRequirements
    @GetMapping("/return")
    public ApiResponse<TopUpReturnResponse> zaloPayReturn(@RequestParam("app_trans_id") String appTransId,
            @io.swagger.v3.oas.annotations.Parameter(description = "true when the rider pressed 'I have paid': ZaloPay may be asked again after 2 seconds instead of 10.")
            @RequestParam(value = "fresh", defaultValue = "false") boolean fresh) {
        return ApiResponse.success(ResponseMessage.CONFIRM_TOPUP_RETURN_SUCCESS,
                topUpPaymentService.confirmFromReturn(appTransId, null, fresh));
    }

    @Operation(summary = "ZaloPay callback",
            description = "Called by ZaloPay only after it has collected the money. Public, no session; the HMAC of data with key2 is checked first. "
                    + "Shared sandbox app 553 also requires a paid status query with a matching amount. "
                    + "Answers {return_code, return_message}: 1 accepted (including a request already FAILED, credited once), 2 already handled, 0 retry later, -1 rejected. A repeat never credits the wallet twice. "
                    + "Source: https://developer.zalopay.vn/v2/general/overview.html#callback")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "ZaloPay callback result.")
    })
    @SecurityRequirements
    @PostMapping("/callback")
    public ZaloPayCallbackResponse zaloPayCallback(@RequestBody ZaloPayCallbackRequest body) {
        return topUpPaymentService.confirmFromCallback(body);
    }
}
