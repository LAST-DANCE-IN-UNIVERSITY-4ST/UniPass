package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import vn.unipass.entity.SettlementRun;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** Unit tests of the rule that a VOID run takes no write (TEST.md UNI-88 T21, T22). Source: .vibe/UNI-88/SPECS.md B9, Q11. */
class SettlementRunGuardsTest {

    @Test
    @DisplayName("UNI-88 T21 a VOID run is refused with SETTLEMENT_RUN_VOIDED (B9, Q11)")
    void uni88_t21_voidRunIsRefused() {
        SettlementRun run = SettlementRun.builder().status(SettlementRunStatus.VOID).build();

        assertThatThrownBy(() -> SettlementRunGuards.requireNotVoid(run))
                .isInstanceOf(AppException.class)
                .satisfies(error -> assertThat(((AppException) error).getErrorCode()).isEqualTo(ErrorCode.SETTLEMENT_RUN_VOIDED));
    }

    @ParameterizedTest(name = "UNI-88 T22 a run in {0} is not refused")
    @EnumSource(value = SettlementRunStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "VOID")
    @DisplayName("UNI-88 T22 a run in any other status passes the guard (B9, Q11)")
    void uni88_t22_otherStatusesPass(SettlementRunStatus status) {
        SettlementRun run = SettlementRun.builder().status(status).build();

        assertThatCode(() -> SettlementRunGuards.requireNotVoid(run)).doesNotThrowAnyException();
    }
}
