package vn.unipass.service.calculator;

import java.net.URI;

/**
 * Decides whether a ZaloPay URL is the public sandbox API.
 * A host other than sb-openapi.zalopay.vn can take real money, so the process refuses to start unless
 * ZALOPAY_ALLOW_PRODUCTION is set. The sandbox label uses the same check, so a URL that only contains the
 * name as a substring is not treated as sandbox.
 * Source: https://developer.zalopay.vn/v2/general/overview.html
 */
public final class ZaloPayEndpoints {

    public static final String SANDBOX_HOST = "sb-openapi.zalopay.vn";
    /** Overview: expire_duration_seconds minimum. */
    public static final long MIN_EXPIRE_SECONDS = 300L;
    /** Overview: expire_duration_seconds maximum. */
    public static final long MAX_EXPIRE_SECONDS = 2_592_000L;

    private ZaloPayEndpoints() {
    }

    /** True only for https://sb-openapi.zalopay.vn with no user-info. */
    public static boolean sandboxApi(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        URI uri;
        try {
            uri = URI.create(url.trim());
        } catch (IllegalArgumentException ex) {
            return false;
        }
        return "https".equalsIgnoreCase(uri.getScheme())
                && uri.getUserInfo() == null
                && SANDBOX_HOST.equalsIgnoreCase(uri.getHost());
    }

    /**
     * Seconds sent as expire_duration_seconds. One minute past this service's own window, so a payment at the
     * edge can still complete and the callback can credit a request this service already closed.
     * Clamped to the range on the overview (300 to 2,592,000).
     */
    public static long orderLifetimeSeconds(int expireMinutes) {
        long seconds = expireMinutes * 60L + 60L;
        if (seconds < MIN_EXPIRE_SECONDS) {
            return MIN_EXPIRE_SECONDS;
        }
        if (seconds > MAX_EXPIRE_SECONDS) {
            return MAX_EXPIRE_SECONDS;
        }
        return seconds;
    }

    /**
     * Fails startup when the gateway is on and either URL is not the sandbox host, unless production was
     * asked for explicitly. A disabled gateway does not call ZaloPay, so a leftover URL does not block startup.
     */
    public static void refuseRealMoneyWithoutFlag(boolean enabled, boolean allowProduction, String createUrl, String queryUrl) {
        if (!enabled || allowProduction) {
            return;
        }
        if (sandboxApi(createUrl) && sandboxApi(queryUrl)) {
            return;
        }
        throw new IllegalStateException(
                "ZaloPay create and query hosts must be sb-openapi.zalopay.vn. "
                        + "Set ZALOPAY_ALLOW_PRODUCTION=true only when this process should take real money.");
    }
}
