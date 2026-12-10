package vn.unipass.dto.response.allocation;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * One activated time pass, as {@link vn.unipass.service.SalesQuery} hands it to the allocation job. No cash fields — the
 * cash side of SalesQuery was dropped from P0 (UNI-32 Q11, docs/database/00-danh-gia-va-pham-vi.md:186).
 */
public record TimePassForAllocation(UUID passengerTicketId, long pricePaidVnd, OffsetDateTime activatedAt, OffsetDateTime validTo,
        short validityDays) {
}
