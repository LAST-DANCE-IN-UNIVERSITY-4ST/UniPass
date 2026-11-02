package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Smoke that FakeNetworkQuery still implements the UNI-59 NetworkQuery surface for wallet tests. */
class FakeNetworkQueryTest {

    private final FakeNetworkQuery query = new FakeNetworkQuery();

    @Test
    @DisplayName("Fake zoneCode stub returns OUTSIDE")
    void zoneCodeStub() {
        assertThat(query.zoneCode(1)).isEqualTo("OUTSIDE");
    }

    @Test
    @DisplayName("Fake operatorOrganizationId stub returns 1")
    void operatorStub() {
        assertThat(query.operatorOrganizationId(1, LocalDate.parse("2026-11-02"))).isEqualTo(1);
    }

    @Test
    @DisplayName("Fake bus A S01→S02 stays 6000 for wallet hold cases")
    void busASixKm() {
        assertThat(query.distanceMetres(FakeNetworkQuery.BUS_A, 1, 2)).isEqualTo(6000);
        assertThat(query.distanceToTerminalMetres(FakeNetworkQuery.BUS_A, 1)).isEqualTo(15000);
    }
}
