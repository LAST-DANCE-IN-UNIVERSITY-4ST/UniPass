package vn.unipass.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.ZaloPayEndpoints;

/** Host check and order lifetime. Expected hosts come from the ZaloPay overview, not from this class. */
class ZaloPayEndpointsTest {

    @Test
    @DisplayName("the public sandbox create URL is a sandbox host")
    void sandboxHost() {
        assertThat(ZaloPayEndpoints.sandboxApi("https://sb-openapi.zalopay.vn/v2/create")).isTrue();
    }

    @Test
    @DisplayName("the production host, a look-alike, and http are not the sandbox")
    void notSandbox() {
        assertThat(ZaloPayEndpoints.sandboxApi("https://openapi.zalopay.vn/v2/create")).isFalse();
        assertThat(ZaloPayEndpoints.sandboxApi("https://sb-openapi.zalopay.vn.evil.example/v2/create")).isFalse();
        assertThat(ZaloPayEndpoints.sandboxApi("https://evil.example/sb-openapi.zalopay.vn")).isFalse();
        assertThat(ZaloPayEndpoints.sandboxApi("http://sb-openapi.zalopay.vn/v2/create")).isFalse();
    }

    @Test
    @DisplayName("15 minutes of our window asks ZaloPay for 16 minutes, inside the documented range")
    void lifetimeIsOneMinutePastOurWindow() {
        assertThat(ZaloPayEndpoints.orderLifetimeSeconds(15)).isEqualTo(960L);
        assertThat(ZaloPayEndpoints.orderLifetimeSeconds(1)).isEqualTo(300L);
        assertThat(ZaloPayEndpoints.orderLifetimeSeconds(100_000)).isEqualTo(2_592_000L);
    }

    @Test
    @DisplayName("an enabled gateway with a non-sandbox host refuses to start unless production is explicit")
    void refusesARealHostWithoutTheFlag() {
        assertThatThrownBy(() -> ZaloPayEndpoints.refuseRealMoneyWithoutFlag(true, false,
                "https://openapi.zalopay.vn/v2/create", "https://sb-openapi.zalopay.vn/v2/query"))
                .isInstanceOf(IllegalStateException.class);
        ZaloPayEndpoints.refuseRealMoneyWithoutFlag(true, true,
                "https://openapi.zalopay.vn/v2/create", "https://openapi.zalopay.vn/v2/query");
        ZaloPayEndpoints.refuseRealMoneyWithoutFlag(false, false,
                "https://openapi.zalopay.vn/v2/create", "http://localhost:9/unused");
    }
}
