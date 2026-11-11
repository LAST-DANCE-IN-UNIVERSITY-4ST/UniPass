package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import vn.unipass.service.calculator.ZaloPayEndpoints;

/**
 * ZaloPay Sandbox keys, read from .env. App id, key1 and key2 are issued for the sandbox app.
 * The public sandbox sample is on the ZaloPay FAQ; a real merchant replaces them. Secrets are never logged.
 * Source: https://developer.zalopay.vn/v2/general/overview.html and /v2/reference/faq/overview.html
 *
 * @param enabled        false refuses a gateway top-up with PAYMENT_GATEWAY_DISABLED
 * @param appId          app_id of the ZaloPay app
 * @param key1           MAC key for create and query
 * @param key2           MAC key for the callback
 * @param createUrl      POST /v2/create
 * @param queryUrl       POST /v2/query
 * @param redirectUrl    page the browser returns to, placed in embed_data.redirecturl
 * @param callbackUrl    public URL ZaloPay calls after a successful payment; empty on a machine with no public URL
 * @param expireMinutes    minutes a top-up stays open (UNI-79 Q12: 15)
 * @param allowProduction  true is the only way a host other than sb-openapi.zalopay.vn may start
 */
@ConfigurationProperties(prefix = "unipass.zalopay")
public record ZaloPayProperties(boolean enabled, String appId, String key1, String key2, String createUrl,
        String queryUrl, String redirectUrl, String callbackUrl, int expireMinutes, boolean allowProduction) {

    public ZaloPayProperties {
        ZaloPayEndpoints.refuseRealMoneyWithoutFlag(enabled, allowProduction, createUrl, queryUrl);
    }

    /** True when the three credentials needed to sign a request are present. */
    public boolean configured() {
        return enabled && appId != null && !appId.isBlank() && key1 != null && !key1.isBlank()
                && key2 != null && !key2.isBlank();
    }

    /** True when both API hosts are the public sandbox, so the screen must say the money is simulated. */
    public boolean sandbox() {
        return ZaloPayEndpoints.sandboxApi(createUrl) && ZaloPayEndpoints.sandboxApi(queryUrl);
    }
}
