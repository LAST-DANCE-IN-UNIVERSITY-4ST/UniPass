package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.TopUpSuggestion;

class TopUpSuggestionTest {

    @Test
    void holdOf9765RoundsUpTo10000() {
        assertThat(TopUpSuggestion.coverShortfall(9_765L)).isEqualTo(10_000L);
    }

    @Test
    void anExactThousandStays() {
        assertThat(TopUpSuggestion.coverShortfall(10_000L)).isEqualTo(10_000L);
        assertThat(TopUpSuggestion.coverShortfall(12_000L)).isEqualTo(12_000L);
    }

    @Test
    void oneDongAboveAThousandRoundsToTheNext() {
        assertThat(TopUpSuggestion.coverShortfall(10_001L)).isEqualTo(11_000L);
    }

    @Test
    void aShortfallBelowTheTopUpMinimumUsesTheMinimum() {
        assertThat(TopUpSuggestion.coverShortfall(1L)).isEqualTo(10_000L);
    }

    @Test
    void nothingMissingSuggestsNothing() {
        assertThat(TopUpSuggestion.coverShortfall(0L)).isZero();
    }
}
