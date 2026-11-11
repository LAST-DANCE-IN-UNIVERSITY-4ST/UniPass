package vn.unipass.service.calculator;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Turns a ZaloPay create-order answer into a page the browser can open.
 * Sandbox app 553 puts a VietQR payload in order_url, not an https address. The gateway page is the same shape as the
 * sample on the overview: https://qcgateway.zalopay.vn/openinapp?order= plus base64 of {"zptranstoken","appid"}.
 * Source: https://developer.zalopay.vn/v2/general/overview.html
 */
public final class ZaloPayOrderLink {

    private static final String SANDBOX_PAGE = "https://qcgateway.zalopay.vn/openinapp?order=";

    private ZaloPayOrderLink() {
    }

    /**
     * The https page to open. Uses orderUrl when ZaloPay already returned one. Otherwise builds the sandbox gateway
     * page from the token. Returns empty when there is nothing the browser can open.
     */
    public static String pageUrl(String createUrl, String appId, String orderUrl, String token) {
        if (orderUrl != null && (orderUrl.startsWith("https://") || orderUrl.startsWith("http://"))) {
            return orderUrl;
        }
        if (!ZaloPayEndpoints.sandboxApi(createUrl)) {
            return "";
        }
        if (appId == null || !appId.matches("\\d+") || token == null || !token.matches("[A-Za-z0-9_-]{8,80}")) {
            return "";
        }
        String json = "{\"zptranstoken\":\"" + token + "\",\"appid\":" + appId + "}";
        String order = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return SANDBOX_PAGE + order;
    }
}
