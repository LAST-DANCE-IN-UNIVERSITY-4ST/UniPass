package vn.unipass.service.calculator;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Turns a ZaloPay create-order answer into the ZaloPay-app order link.
 * The scan page is https://qcgateway.zalopay.vn/openinapp?order= plus base64 of {"zptranstoken","appid"}.
 * A VietQR string, and any other sandbox cashier URL, is not that page: opening it draws a NAPAS code the sandbox app
 * cannot pay. Source: https://developer.zalopay.vn/v2/general/overview.html
 */
public final class ZaloPayOrderLink {

    static final String ZALOPAY_SCAN_PAGE = "https://qcgateway.zalopay.vn/openinapp?order=";

    private ZaloPayOrderLink() {
    }

    /**
     * The ZaloPay-app order link. Keeps orderUrl when it is already that page. On the sandbox API, builds the page
     * from the token instead of following another cashier URL. Returns empty when there is nothing the app can open.
     */
    public static String pageUrl(String createUrl, String appId, String orderUrl, String token) {
        if (orderUrl != null && orderUrl.startsWith(ZALOPAY_SCAN_PAGE)) {
            return orderUrl;
        }
        if (ZaloPayEndpoints.sandboxApi(createUrl)) {
            String scanPage = sandboxScanPage(appId, token);
            if (!scanPage.isEmpty()) {
                return scanPage;
            }
        }
        if (orderUrl != null && (orderUrl.startsWith("https://") || orderUrl.startsWith("http://"))) {
            return orderUrl;
        }
        return "";
    }

    private static String sandboxScanPage(String appId, String token) {
        if (appId == null || !appId.matches("\\d+") || token == null || !token.matches("[A-Za-z0-9_-]{8,80}")) {
            return "";
        }
        String json = "{\"zptranstoken\":\"" + token + "\",\"appid\":" + appId + "}";
        String order = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return ZALOPAY_SCAN_PAGE + order;
    }
}
