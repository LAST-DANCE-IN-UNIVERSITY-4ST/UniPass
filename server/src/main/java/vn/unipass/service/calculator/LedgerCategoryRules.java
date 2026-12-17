package vn.unipass.service.calculator;

import vn.unipass.enums.LedgerCardKind;
import vn.unipass.enums.LedgerCategory;
import vn.unipass.enums.LedgerEntryType;

/**
 * Which chip a statement card belongs to. Pure rule, no Spring and no I/O.
 * TOPUP is the top-up line. SPEND is a trip card (hold and release folded), an open hold, a fare charge, a ticket
 * purchase or a supplement. REFUND is a release or refund line that stands alone. An adjustment or a reversal belongs
 * to no chip and shows only under "all". Source: UNI-80 Q7 and PLAN G2.
 */
public final class LedgerCategoryRules {

    private LedgerCategoryRules() {
    }

    /** True when a card of this kind and entry type shows under the chosen chip. */
    public static boolean matches(LedgerCategory category, LedgerCardKind cardKind, LedgerEntryType entryType) {
        if (category == null) {
            return true;
        }
        return category == of(cardKind, entryType);
    }

    /** The chip of a card, or null when the card shows only under "all". */
    public static LedgerCategory of(LedgerCardKind cardKind, LedgerEntryType entryType) {
        if (cardKind == LedgerCardKind.TRIP) {
            return LedgerCategory.SPEND;
        }
        return switch (entryType) {
            case TOPUP -> LedgerCategory.TOPUP;
            case FARE_HOLD, FARE_CHARGE, TICKET_PURCHASE, SUPPLEMENT_CHARGE -> LedgerCategory.SPEND;
            case FARE_RELEASE, REFUND -> LedgerCategory.REFUND;
            case ADJUSTMENT, REVERSAL -> null;
        };
    }
}
