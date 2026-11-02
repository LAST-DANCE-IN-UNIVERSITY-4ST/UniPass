package vn.unipass.domain.ride;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import vn.unipass.enums.TapResultCode;
import vn.unipass.enums.TapType;

/** One row of tblTapEvent. Source: docs/database/07-afc-events-rides.md §4.2. */
public record TapRecord(
        long tapEventId,
        LocalDate businessDate,
        int deviceId,
        long deviceSeq,
        OffsetDateTime tappedAt,
        OffsetDateTime receivedAt,
        boolean offline,
        TapType tapType,
        UUID fareMediumId,
        UUID transitAccountId,
        UUID presentedTicketId,
        Integer stopId,
        Integer routeVariantId,
        TapResultCode resultCode,
        String denyReason) {
}
