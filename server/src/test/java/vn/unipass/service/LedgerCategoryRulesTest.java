package vn.unipass.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.enums.LedgerCardKind;
import vn.unipass.enums.LedgerCategory;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.service.calculator.LedgerCategoryRules;

/** UNI-80 TEST.md U1: which statement chip a card belongs to (PLAN G2, SPECS Q7). */
class LedgerCategoryRulesTest {

    @ParameterizedTest(name = "U1 {0} {1} -> {2}")
    @DisplayName("UNI-80 U1 each card kind and entry type belongs to the chip PLAN G2 names")
    @CsvSource({
            "LINE, TOPUP, TOPUP",
            "TRIP, FARE_RELEASE, SPEND",
            "TRIP, FARE_HOLD, SPEND",
            "LINE, FARE_HOLD, SPEND",
            "LINE, FARE_CHARGE, SPEND",
            "LINE, TICKET_PURCHASE, SPEND",
            "LINE, SUPPLEMENT_CHARGE, SPEND",
            "LINE, FARE_RELEASE, REFUND",
            "LINE, REFUND, REFUND"
    })
    void u1_cardBelongsToItsChip(LedgerCardKind kind, LedgerEntryType type, LedgerCategory expected) {
        assertThat(LedgerCategoryRules.of(kind, type)).isEqualTo(expected);
        assertThat(LedgerCategoryRules.matches(expected, kind, type)).isTrue();
    }

    @ParameterizedTest(name = "U1 {0} shows only under all")
    @DisplayName("UNI-80 U1 an adjustment and a reversal belong to no chip")
    @CsvSource({"ADJUSTMENT", "REVERSAL"})
    void u1_adjustmentAndReversalShowOnlyUnderAll(LedgerEntryType type) {
        assertThat(LedgerCategoryRules.of(LedgerCardKind.LINE, type)).isNull();
        assertThat(LedgerCategoryRules.matches(null, LedgerCardKind.LINE, type)).isTrue();
        assertThat(LedgerCategoryRules.matches(LedgerCategory.SPEND, LedgerCardKind.LINE, type)).isFalse();
    }
}
