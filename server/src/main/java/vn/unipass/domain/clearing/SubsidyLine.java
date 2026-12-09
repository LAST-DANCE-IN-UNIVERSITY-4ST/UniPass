package vn.unipass.domain.clearing;

import java.util.UUID;
import vn.unipass.enums.RevenueClass;

/**
 * One state-paid amount of an organization and route that a settlement run turns into a STATE_SUBSIDY line. Exactly one source
 * id is set: the free-ticket month for FREE_IMPUTED, the Ring 1 month for RING1_SUBSIDY. Source: UNI-99 SPECS Q3 (b), Q3b;
 * docs/database/08-revenue-clearing.md §4.6, §4.9.
 */
public record SubsidyLine(int organizationId, int routeId, RevenueClass revenueClass, long amountVnd, UUID sourceFreeCalcId,
        UUID sourceRing1CalcId) {

    public SubsidyLine {
        if (revenueClass != RevenueClass.FREE_IMPUTED && revenueClass != RevenueClass.RING1_SUBSIDY) {
            throw new IllegalArgumentException("A subsidy line is FREE_IMPUTED or RING1_SUBSIDY, not " + revenueClass);
        }
        if (amountVnd <= 0) {
            throw new IllegalArgumentException("A subsidy line carries more than 0 VND; a zero amount writes no line");
        }
        if ((sourceFreeCalcId == null) == (sourceRing1CalcId == null)
                || (revenueClass == RevenueClass.FREE_IMPUTED) != (sourceFreeCalcId != null)) {
            throw new IllegalArgumentException("A subsidy line has exactly one source id, matching its class");
        }
    }
}
