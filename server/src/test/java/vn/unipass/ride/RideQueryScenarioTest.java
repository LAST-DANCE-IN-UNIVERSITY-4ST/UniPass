package vn.unipass.ride;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.enums.TransportMode;
import vn.unipass.network.NetworkScenarioSupport;
import vn.unipass.service.RideQuery;

/** UNI-100 TEST.md T7: RideQuery aggregates completed rides only. */
@TestPropertySource(properties = "unipass.seed.wallet-demo.enabled=true")
class RideQueryScenarioTest extends NetworkScenarioSupport {

    @Autowired
    RideQuery rideQuery;

    @Test
    @DisplayName("UNI-100 T7 ridesOfAccountInWindow returns empty when no completed rides")
    void T7() {
        List<RouteUsage> usage = rideQuery.ridesOfAccountInWindow(
                java.util.UUID.randomUUID(), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        assertThat(usage).isEmpty();
    }

}
