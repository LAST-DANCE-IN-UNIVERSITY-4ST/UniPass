package vn.unipass.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.ZaloPayOrderLink;

/**
 * The expected URL is the order_url printed on the ZaloPay overview for this token, not a value this class printed.
 * Source: https://developer.zalopay.vn/v2/general/overview.html
 */
class ZaloPayOrderLinkTest {

    private static final String CREATE = "https://sb-openapi.zalopay.vn/v2/create";
    private static final String SAMPLE = "https://qcgateway.zalopay.vn/openinapp?order="
            + "eyJ6cHRyYW5zdG9rZW4iOiJBQ1NNQVJsYlhrSXpjU0NOSERXQ181akEiLCJhcHBpZCI6MTI0NzA1fQ==";

    @Test
    @DisplayName("a VietQR string is replaced by the sandbox gateway page from the documented token")
    void buildsTheGatewayPageFromTheToken() {
        String url = ZaloPayOrderLink.pageUrl(CREATE, "124705", "000201010212", "ACSMARlbXkIzcSCNHDWC_5jA");

        assertThat(url).isEqualTo(SAMPLE);
    }

    @Test
    @DisplayName("an https order_url is kept when it is already the ZaloPay scan page")
    void keepsAnHttpPage() {
        assertThat(ZaloPayOrderLink.pageUrl(CREATE, "553", SAMPLE, "ignoredtoken")).isEqualTo(SAMPLE);
    }

    @Test
    @DisplayName("a sandbox cashier that is not the ZaloPay scan page is replaced by that page")
    void replacesAnotherSandboxCashier() {
        String url = ZaloPayOrderLink.pageUrl(
                CREATE, "124705", "https://qcgateway.zalopay.vn/pay/v2?order=other", "ACSMARlbXkIzcSCNHDWC_5jA");

        assertThat(url).isEqualTo(SAMPLE);
    }

    @Test
    @DisplayName("a production create URL does not invent the sandbox gateway page")
    void productionCreateUrlDoesNotBuildTheSandboxPage() {
        assertThat(ZaloPayOrderLink.pageUrl("https://openapi.zalopay.vn/v2/create", "553", "000201", "ACSMARlbXkIzcSCNHDWC_5jA"))
                .isEmpty();
    }

    @Test
    @DisplayName("a missing token does not invent a page")
    void blankWhenThereIsNoToken() {
        assertThat(ZaloPayOrderLink.pageUrl(CREATE, "553", "000201", " ")).isEmpty();
    }
}
