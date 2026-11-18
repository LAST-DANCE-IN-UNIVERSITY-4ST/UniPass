package vn.unipass.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.ZaloPaySigner;

/**
 * UNI-79 signer checks. The expected hex was produced with openssl dgst -sha256 -hmac on the string the ZaloPay
 * overview documents, not by this class. The mac printed on that page does not match this key, so the openssl value is
 * the oracle. Source: https://developer.zalopay.vn/v2/general/overview.html
 */
class ZaloPaySignerTest {

    private static final String KEY1 = "PcY4iZIKFCIdgZvA6ueMcMHHUbRLYjPL";
    private static final String KEY2 = "kLtgPl8HHhfvMuDHPwKfgfsY4Ydm9eIz";
    // openssl: printf '2553|220817_1660717311101|ZaloPayDemo|10000|1660717311101|{}|[]'
    private static final String CREATE_MAC = "a8c44a03f4a7892c1bf45bb8497e87369eb826033b2dcdf9efd44ce5b0d6f2e5";
    // openssl: printf '2553|220817_1660717311101|PcY4iZIKFCIdgZvA6ueMcMHHUbRLYjPL'
    private static final String QUERY_MAC = "e8bda7561b48d289a7c7d802318ce53fe925a5b4c0a87551f9bc15ba29de44be";

    @Test
    @DisplayName("UNI-79 U7 the create-order MAC matches openssl on the documented field order")
    void u7_createMacMatchesOpenssl() {
        String mac = ZaloPaySigner.createMac(KEY1, "2553", "220817_1660717311101", "ZaloPayDemo", "10000",
                "1660717311101", "{}", "[]");

        assertThat(mac).isEqualTo(CREATE_MAC);
    }

    @Test
    @DisplayName("UNI-79 U7 the query MAC signs app_id|app_trans_id|key1")
    void u7_queryMacMatchesOpenssl() {
        assertThat(ZaloPaySigner.queryMac(KEY1, "2553", "220817_1660717311101")).isEqualTo(QUERY_MAC);
    }

    @Test
    @DisplayName("UNI-79 U8 a callback verifies only when the mac is HMAC of the raw data with key2")
    void u8_callbackRejectsAlteredData() {
        String data = "{\"app_trans_id\":\"220817_1660717311101\",\"amount\":10000}";
        // openssl: printf '{"app_trans_id":"220817_1660717311101","amount":10000}'
        String mac = "3f3e73bd2cf29ba019ab54b00c91a6270d309ce4704e36b4377cccbf124de420";

        assertThat(ZaloPaySigner.callbackValid(KEY2, data, mac)).isTrue();
        assertThat(ZaloPaySigner.callbackValid(KEY2, data.replace("10000", "10001"), mac)).isFalse();
    }

    @Test
    @DisplayName("UNI-79 U8 a callback without a mac never verifies")
    void u8_missingMacIsRejected() {
        assertThat(ZaloPaySigner.callbackValid(KEY2, "{}", " ")).isFalse();
    }
}
