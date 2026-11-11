package vn.unipass.enums;

/**
 * How a top-up reaches the wallet right now, so the screen can say so before the rider types an amount (UNI-80 Q18).
 * GATEWAY_SANDBOX and GATEWAY_LIVE go through ZaloPay; DIRECT_DEMO credits at once with no gateway (demo only);
 * NONE means no top-up is possible.
 */
public enum TopUpChannel {
    GATEWAY_SANDBOX,
    GATEWAY_LIVE,
    DIRECT_DEMO,
    NONE;

    /** The gateway wins when it is configured; otherwise the direct demo credit when its switch is on. */
    public static TopUpChannel choose(boolean gatewayConfigured, boolean gatewaySandbox, boolean directTopUpEnabled) {
        if (gatewayConfigured) {
            return gatewaySandbox ? GATEWAY_SANDBOX : GATEWAY_LIVE;
        }
        return directTopUpEnabled ? DIRECT_DEMO : NONE;
    }
}
