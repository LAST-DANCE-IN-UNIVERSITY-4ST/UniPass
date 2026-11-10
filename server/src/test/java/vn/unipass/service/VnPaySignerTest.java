package vn.unipass.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.VnPaySigner;

/**
 * UNI-79 TEST.md U7 to U9. The expected signatures were produced with `openssl dgst -sha512 -hmac` on the exact strings
 * VNPay documents (sorted "name=encodedValue" pairs joined by "&", and the "|"-joined QueryDr fields), not by this class.
 * Source: https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html
 */
class VnPaySignerTest {

    private static final String SECRET = "test-secret-not-real";
    // openssl: printf 'vnp_Amount=10000000&vnp_Command=pay&vnp_OrderInfo=Nap+vi+UniPass&vnp_TmnCode=TESTTMN&vnp_TxnRef=abc123'
    private static final String PAY_SIGNATURE = "441422f2658d13059382120b6d4c31fa274ee8b6ce40384a4687c869ccdb2bc1d4d87f58f4dec266e1e37f1de53396d0e6d2875e1e81e6b7b225565f8cf76d20";
    // openssl: printf 'req1|2.1.0|querydr|TESTTMN|abc123|20261110100000|20261110101000|127.0.0.1|Query abc123'
    private static final String QUERY_SIGNATURE = "a7a4930cf69c8f975230b26833e9aabcfaf4e72e82732f51ddc2c327c25cc02fb6b3ed7648fd986116609d4825eb8411cce869fc062980be06ad4222bebdda82";

    private static Map<String, String> payParams() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_TxnRef", "abc123");
        params.put("vnp_TmnCode", "TESTTMN");
        params.put("vnp_Command", "pay");
        params.put("vnp_OrderInfo", "Nap vi UniPass");
        params.put("vnp_Amount", "10000000");
        return params;
    }

    @Test
    @DisplayName("UNI-79 U7 the signed query sorts the parameters and carries the independently computed HMAC-SHA512")
    void u7_signedQueryMatchesOpensslSignature() {
        String query = VnPaySigner.signedQuery(payParams(), SECRET);

        assertThat(query).isEqualTo("vnp_Amount=10000000&vnp_Command=pay&vnp_OrderInfo=Nap+vi+UniPass&vnp_TmnCode=TESTTMN&vnp_TxnRef=abc123"
                + "&vnp_SecureHash=" + PAY_SIGNATURE);
    }

    @Test
    @DisplayName("UNI-79 U7 the QueryDr signature signs the pipe-joined fields in the documented order")
    void u7_queryDrPipeSignatureMatchesOpenssl() {
        String signature = VnPaySigner.signPipeFields(SECRET, "req1", "2.1.0", "querydr", "TESTTMN", "abc123",
                "20261110100000", "20261110101000", "127.0.0.1", "Query abc123");

        assertThat(signature).isEqualTo(QUERY_SIGNATURE);
    }

    @Test
    @DisplayName("UNI-79 U8 a callback with the right signature verifies, and changing one parameter makes it fail")
    void u8_verifyRejectsAlteredParameter() {
        Map<String, String> received = payParams();
        received.put(VnPaySigner.HASH_FIELD, PAY_SIGNATURE);
        assertThat(VnPaySigner.verify(received, SECRET)).isTrue();

        received.put("vnp_Amount", "10000001");
        assertThat(VnPaySigner.verify(received, SECRET)).isFalse();
    }

    @Test
    @DisplayName("UNI-79 U8 a callback without a signature never verifies")
    void u8_missingSignatureIsRejected() {
        assertThat(VnPaySigner.verify(payParams(), SECRET)).isFalse();
    }

    @Test
    @DisplayName("UNI-79 U9 100,000 VND becomes 10000000 as an exact long (VNPay multiplies by 100)")
    void u9_amountIsScaledByOneHundred() {
        assertThat(VnPaySigner.toVnpAmount(100_000L)).isEqualTo(10_000_000L);
    }
}
