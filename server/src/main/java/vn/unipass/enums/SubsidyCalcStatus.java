package vn.unipass.enums;

/**
 * State of a monthly subsidy calculation. A recalculation of the month marks the old one VOID first (UNI-99 Q11).
 * Source: V59 CK_tblFreeTicketMonthlyCalc_Status, CK_tblRing1SubsidyCalc_Status.
 */
public enum SubsidyCalcStatus {
    CALCULATED,
    VOID
}
