package vn.unipass.dto.request.payment;

/**
 * Body ZaloPay POSTs after a successful payment. data is a JSON string; mac is HMAC-SHA256(key2, data).
 * Source: https://developer.zalopay.vn/v2/general/overview.html#callback
 */
public record ZaloPayCallbackRequest(String data, String mac, Integer type) {
}
