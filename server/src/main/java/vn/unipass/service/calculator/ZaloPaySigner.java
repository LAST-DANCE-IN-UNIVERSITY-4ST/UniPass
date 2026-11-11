package vn.unipass.service.calculator;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * ZaloPay v2 signatures as pure functions: HMAC-SHA256, no clock and no network.
 * Create order signs app_id|app_trans_id|app_user|amount|app_time|embed_data|item with key1.
 * Query signs app_id|app_trans_id|key1 with key1. Callback signs the raw data string with key2.
 * Source: https://developer.zalopay.vn/v2/general/overview.html
 */
public final class ZaloPaySigner {

    private ZaloPaySigner() {
    }

    /** MAC of a create-order request. Amount is VND, not scaled. */
    public static String createMac(String key1, String appId, String appTransId, String appUser, String amount,
            String appTime, String embedData, String item) {
        return hmacSha256Hex(key1, appId + "|" + appTransId + "|" + appUser + "|" + amount + "|" + appTime + "|"
                + embedData + "|" + item);
    }

    /** MAC of a status query. Source: overview, "Truy vấn trạng thái thanh toán". */
    public static String queryMac(String key1, String appId, String appTransId) {
        return hmacSha256Hex(key1, appId + "|" + appTransId + "|" + key1);
    }

    /** True when the callback mac equals HMAC-SHA256(key2, data). */
    public static boolean callbackValid(String key2, String data, String mac) {
        if (data == null || mac == null || mac.isBlank()) {
            return false;
        }
        String expected = hmacSha256Hex(key2, data);
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                mac.toLowerCase().getBytes(StandardCharsets.US_ASCII));
    }

    static String hmacSha256Hex(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
