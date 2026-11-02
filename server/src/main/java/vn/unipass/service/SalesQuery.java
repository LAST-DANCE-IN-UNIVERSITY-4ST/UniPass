package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.List;
import vn.unipass.dto.response.allocation.TimePassForAllocation;

/**
 * The boundary inside module Thu between ticket sales and allocation (the allocation job is the only caller, not Kiên —
 * Kiên was explicitly removed from calling this, UNI-32 Q11). Source: docs/specs/architecture/03-giao-dien-module.md
 * (SalesQuery); srs-06 UP-SALE-08.
 */
public interface SalesQuery {

    /** Every time pass activated at or before asOf, with the price and dates the allocation job needs. */
    List<TimePassForAllocation> timePassesActivatedBy(OffsetDateTime asOf);
}
