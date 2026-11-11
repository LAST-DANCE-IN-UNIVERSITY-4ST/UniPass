package vn.unipass.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.enums.TopUpChannel;

/** UNI-80 TEST.md T31 rule: which channel the screen is told (SPECS Q18). */
class TopUpChannelTest {

    @ParameterizedTest(name = "T31 gateway {0}, sandbox {1}, direct {2} -> {3}")
    @DisplayName("UNI-80 T31 the gateway wins, then the direct demo credit, otherwise no top-up")
    @CsvSource({
            "true, true, true, GATEWAY_SANDBOX",
            "true, true, false, GATEWAY_SANDBOX",
            "true, false, true, GATEWAY_LIVE",
            "false, false, true, DIRECT_DEMO",
            "false, true, true, DIRECT_DEMO",
            "false, false, false, NONE"
    })
    void t31_channelChoice(boolean gateway, boolean sandbox, boolean direct, TopUpChannel expected) {
        assertThat(TopUpChannel.choose(gateway, sandbox, direct)).isEqualTo(expected);
    }
}
