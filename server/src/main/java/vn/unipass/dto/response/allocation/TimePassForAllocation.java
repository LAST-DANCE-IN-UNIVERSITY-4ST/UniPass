package vn.unipass.dto.response.allocation;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * One activated time pass, as {@link vn.unipass.service.SalesQuery} hands it to the allocation job. No cash fields — the
 * cash side of SalesQuery was dropped from P0 (UNI-32 Q11, docs/database/00-danh-gia-va-pham-vi.md:186).
 */
public record TimePassForAllocation(UUID passengerTicketId, long pricePaidVnd, OffsetDateTime activatedAt, OffsetDateTime validTo,
        short validityDays, java.util.List<RefundPart> refunds) {

    /** One concession refund paid on the pass: its amount and the first day it covers. Source: UNI-90 SPECS 4c, review Q4. */
    public record RefundPart(long amountVnd, LocalDate effectiveFrom) {
    }
}
