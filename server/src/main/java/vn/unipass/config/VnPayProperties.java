package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Keys of the VNPay Sandbox payment gateway, read from .env (UNI-79 Q10, Q23). The merchant code and the hash secret are
 * issued by VNPay when the team registers a sandbox merchant; the secret never appears in source or in logs.
 * Source: https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html
 *
 * @param enabled       false keeps the gateway off, a top-up request is then refused with PAYMENT_GATEWAY_DISABLED
 * @param tmnCode       vnp_TmnCode, the merchant code of the sandbox website
 * @param hashSecret    vnp_HashSecret, the HMAC-SHA512 key
 * @param payUrl        the VNPay payment page the browser is sent to
 * @param apiUrl        the VNPay QueryDr/refund web API, POST JSON
 * @param returnUrl     the page the browser comes back to (the frontend result page, no secret in it)
 * @param expireMinutes minutes a top-up request stays open (UNI-79 Q12: 15)
 */
@ConfigurationProperties(prefix = "unipass.vnpay")
public record VnPayProperties(boolean enabled, String tmnCode, String hashSecret, String payUrl, String apiUrl,
        String returnUrl, int expireMinutes) {
}
