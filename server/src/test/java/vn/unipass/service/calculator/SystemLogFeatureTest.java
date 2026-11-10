package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Feature chips of the log viewer follow the first matching ServiceName rule. */
class SystemLogFeatureTest {

    @Test
    @DisplayName("wallet, ticket, ride, gate, clearing and docker names keep their chip")
    void knownServices() {
        assertThat(SystemLogFeature.codeOf("WalletService")).isEqualTo("wallet");
        assertThat(SystemLogFeature.codeOf("TopUpPaymentService")).isEqualTo("wallet");
        assertThat(SystemLogFeature.codeOf("RideWalletService")).isEqualTo("wallet");
        assertThat(SystemLogFeature.codeOf("TicketOrderService")).isEqualTo("ticket");
        assertThat(SystemLogFeature.codeOf("FareMediumService")).isEqualTo("ticket");
        assertThat(SystemLogFeature.codeOf("TapService")).isEqualTo("ride");
        assertThat(SystemLogFeature.codeOf("FareService")).isEqualTo("ride");
        assertThat(SystemLogFeature.codeOf("FraudTravelAlertService")).isEqualTo("ride");
        assertThat(SystemLogFeature.codeOf("NetworkCatalog")).isEqualTo("gate");
        assertThat(SystemLogFeature.codeOf("SettlementRunService")).isEqualTo("clearing");
        assertThat(SystemLogFeature.codeOf("OperatorStatementService")).isEqualTo("clearing");
        assertThat(SystemLogFeature.codeOf("Docker")).isEqualTo("docker");
    }

    @Test
    @DisplayName("auth, blank and unknown names are the system chip")
    void systemFallback() {
        assertThat(SystemLogFeature.codeOf("AuthService")).isEqualTo("system");
        assertThat(SystemLogFeature.codeOf("System")).isEqualTo("system");
        assertThat(SystemLogFeature.codeOf(" ")).isEqualTo("system");
        assertThat(SystemLogFeature.codeOf(null)).isEqualTo("system");
    }
}
