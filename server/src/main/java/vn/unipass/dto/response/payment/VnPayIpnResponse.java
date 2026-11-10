package vn.unipass.dto.response.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/**
 * The answer VNPay expects from the IPN URL: a response code and a message, as plain JSON (not wrapped in ApiResponse).
 * Codes: 00 confirmed, 01 order not found, 02 already confirmed, 04 invalid amount, 97 invalid signature, 99 other.
 * Source: https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html
 */
@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class VnPayIpnResponse {

    @JsonProperty("RspCode")
    @Schema(description = "VNPay response code: 00, 01, 02, 04, 97 or 99.", example = "00")
    String rspCode;

    @JsonProperty("Message")
    @Schema(description = "Short English message.", example = "Confirm Success")
    String message;
}
