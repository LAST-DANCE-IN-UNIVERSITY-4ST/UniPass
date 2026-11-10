package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.payment.VnPayIpnResponse;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;
import vn.unipass.service.TopUpPaymentService;

@Tag(name = "Wallet", description = "Thu (Collect): wallet balance and top-up.")
@RestController
@RequestMapping("/payments/vnpay")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class VnPayCallbackController {

    TopUpPaymentService topUpPaymentService;

    @Operation(summary = "VNPay return page check",
            description = "Called by the result page after the browser comes back from VNPay, with the query string VNPay added. No session is needed; "
                    + "the call is protected by VNPay's HMAC signature. The signature only proves the data came from VNPay: the payment result is "
                    + "taken from a server-to-server status check, never from the URL. Source: https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html; UNI-79 Q23.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The top-up request and its status after the check."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "The signature is not valid (PAYMENT_SIGNATURE_INVALID)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such top-up request (TOPUP_REQUEST_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The payment gateway is off (PAYMENT_GATEWAY_DISABLED).")
    })
    @SecurityRequirements
    @GetMapping("/return")
    public ApiResponse<TopUpRequestResponse> vnPayReturn(@RequestParam Map<String, String> params, HttpServletRequest http) {
        return ApiResponse.success(ResponseMessage.CONFIRM_TOPUP_RETURN_SUCCESS,
                topUpPaymentService.confirmFromReturn(params, clientIp(http)));
    }

    @Operation(summary = "VNPay IPN (server-to-server)",
            description = "Called by VNPay when a payment ends. Public address, no session; the HMAC signature is checked first. Answers plain JSON "
                    + "{RspCode, Message} as VNPay requires, not the ApiResponse wrapper: 00 confirmed, 01 order not found, 02 already confirmed, "
                    + "04 invalid amount, 97 invalid signature, 99 gateway off. A repeated call never credits the wallet twice. "
                    + "Source: https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html; UNI-79 Q12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "VNPay's response code and message.")
    })
    @SecurityRequirements
    @GetMapping("/ipn")
    public VnPayIpnResponse vnPayIpn(@RequestParam Map<String, String> params) {
        return topUpPaymentService.confirmFromIpn(params);
    }

    private static String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return http.getRemoteAddr();
    }
}
