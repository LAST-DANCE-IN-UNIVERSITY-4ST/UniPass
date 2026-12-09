package vn.unipass.enums;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * UNI-64 TEST.md U1–U9: each clearing enum holds exactly the values of the column's CHECK, because
 * {@code @Enumerated(STRING)} writes the constant name into the column. Expected names come from the spec, not the code.
 */
class ClearingEnumsTest {

    @Test
    @DisplayName("U1 run status has the nine values of 08 §4.8, with LEVEL_1_APPROVED (Q96) and without FINALIZED (Q97)")
    void u1_settlementRunStatus() {
        assertThat(names(SettlementRunStatus.values())).containsExactlyInAnyOrder("DRAFT", "CALCULATED", "PENDING_APPROVAL",
                "LEVEL_1_APPROVED", "APPROVED", "REJECTED", "PAYOUT_IN_PROGRESS", "CLOSED", "VOID"); // 08 §4.8
    }

    @Test
    @DisplayName("U2 run type REGULAR, ADJUSTMENT (08 §4.8)")
    void u2_settlementRunType() {
        assertThat(names(SettlementRunType.values())).containsExactlyInAnyOrder("REGULAR", "ADJUSTMENT"); // 08 §4.8
    }

    @Test
    @DisplayName("U3 period type DAILY, MONTHLY (08 §4.8)")
    void u3_settlementPeriodType() {
        assertThat(names(SettlementPeriodType.values())).containsExactlyInAnyOrder("DAILY", "MONTHLY"); // 08 §4.8
    }

    @Test
    @DisplayName("U4 statement status has the nine values of 08 §4.10, with SUPERSEDED and AUTO_CONFIRMED (UNI-73)")
    void u4_operatorStatementStatus() {
        assertThat(names(OperatorStatementStatus.values())).containsExactlyInAnyOrder("DRAFT", "CONFIRMED", "AUTO_CONFIRMED", "DISPUTED",
                "SUPERSEDED", "FINAL", "PAYOUT_SCHEDULED", "PAID", "PARTIALLY_PAID"); // 08 §4.10
    }

    @Test
    @DisplayName("U5 revenue class keeps the seven values of 08 §4.9, CASH_OFFSET included (Q11), and RING1_SUBSIDY of UNI-99 Q3b-3")
    void u5_revenueClass() {
        assertThat(names(RevenueClass.values())).containsExactlyInAnyOrder("SINGLE_RIDE", "PASS_DIRECT", "PASS_PRORATA",
                "FREE_IMPUTED", "RING1_SUBSIDY", "ADJUSTMENT", "DEDUCTION", "CASH_OFFSET"); // 08 §4.9, V57
    }

    @Test
    @DisplayName("U6 funding source PASSENGER_FARE, STATE_SUBSIDY, OPERATOR_CASH_KEPT (08 §4.9)")
    void u6_fundingSource() {
        assertThat(names(FundingSource.values()))
                .containsExactlyInAnyOrder("PASSENGER_FARE", "STATE_SUBSIDY", "OPERATOR_CASH_KEPT"); // 08 §4.9
    }

    @Test
    @DisplayName("U7 settlement direction CR, DR (08 §4.9, Q9e)")
    void u7_settlementDirection() {
        assertThat(names(SettlementDirection.values())).containsExactlyInAnyOrder("CR", "DR"); // 08 §4.9
    }

    @Test
    @DisplayName("U8 approval decision APPROVED, REJECTED (08 §4.12)")
    void u8_approvalDecision() {
        assertThat(names(ApprovalDecision.values())).containsExactlyInAnyOrder("APPROVED", "REJECTED"); // 08 §4.12
    }

    @Test
    @DisplayName("U9 policy applies ALWAYS or HAS_SUBSIDY (08 §4.11, Q100a)")
    void u9_approvalAppliesWhen() {
        assertThat(names(ApprovalAppliesWhen.values())).containsExactlyInAnyOrder("ALWAYS", "HAS_SUBSIDY"); // 08 §4.11
    }

    private static List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }
}
