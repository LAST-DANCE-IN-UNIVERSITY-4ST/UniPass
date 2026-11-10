package vn.unipass.service.calculator;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * The signing rules of the VNPay gateway as pure functions: parameter sorting, the HMAC-SHA512 signature and the VND
 * amount scale. It calls no clock, no network and no repository (UNI-79 Q14: JDK only, no SDK).
 * Source: https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html and /truy-van-hoan-tien/querydr&refund.html
 */
public final class VnPaySigner {

    public static final String HASH_FIELD = "vnp_SecureHash";
    public static final String HASH_TYPE_FIELD = "vnp_SecureHashType";

    private VnPaySigner() {
    }

    // VNPay carries the amount multiplied by 100 so it has no decimals; exact long maths, never a float.
    public static long toVnpAmount(long amountVnd) {
        return Math.multiplyExact(amountVnd, 100L);
    }

    // The signed payment URL: parameters sorted by name, values URL-encoded, then the HMAC of that same string.
    public static String signedQuery(Map<String, String> params, String secret) {
        String data = canonical(params);
        return data + "&" + HASH_FIELD + "=" + hmacSha512Hex(secret, data);
    }

    // Checks the signature of a Return URL or IPN call: the hash field itself is left out of the signed string.
    public static boolean verify(Map<String, String> received, String secret) {
        String given = received.get(HASH_FIELD);
        if (given == null || given.isBlank()) {
            return false;
        }
        Map<String, String> rest = new HashMap<>(received);
        rest.remove(HASH_FIELD);
        rest.remove(HASH_TYPE_FIELD);
        String expected = hmacSha512Hex(secret, canonical(rest));
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                given.toLowerCase().getBytes(StandardCharsets.US_ASCII));
    }

    // QueryDr and refund sign a "|"-joined list of fields in a fixed order instead of a query string.
    public static String signPipeFields(String secret, String... fields) {
        return hmacSha512Hex(secret, String.join("|", fields));
    }

    // Sorted "name=encodedValue" pairs joined by "&"; empty and null values are not signed.
    static String canonical(Map<String, String> params) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, String> e : new TreeMap<>(params).entrySet()) {
            String value = e.getValue();
            if (value == null || value.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append('&');
            }
            out.append(e.getKey()).append('=').append(URLEncoder.encode(value, StandardCharsets.US_ASCII));
        }
        return out.toString();
    }

    static String hmacSha512Hex(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA512 is not available", e);
        }
    }
}
