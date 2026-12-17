package vn.unipass.service.calculator;

import vn.unipass.enums.RiderClass;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Picks the price class of a time pass. Source: docs/database/06-ticket-sales.md §6 mục 1, srs-06 UP-SALE-03, UNI-25 Q1 (c).
 * PRIORITY needs both a product that allows it and a passenger that Entitlement confirmed.
 */
public final class RiderClassSelector {

    private RiderClassSelector() {}

    /**
     * Chooses the class. An empty request picks PRIORITY when allowed and confirmed, else STANDARD.
     * A STANDARD request stays STANDARD. A PRIORITY request that is not allowed or not confirmed is refused, never lowered to STANDARD.
     */
    public static RiderClass select(RiderClass requested, boolean productAllowsPriority, boolean passengerEntitled) {
        boolean priorityAllowed = productAllowsPriority && passengerEntitled;
        if (requested == RiderClass.STANDARD) {
            return RiderClass.STANDARD;
        }
        if (requested == RiderClass.PRIORITY && !priorityAllowed) {
            throw new AppException(ErrorCode.PRIORITY_PRICE_NOT_ALLOWED);
        }
        return priorityAllowed ? RiderClass.PRIORITY : RiderClass.STANDARD;
    }
}
