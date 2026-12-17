package vn.unipass.domain.ledger;

import java.time.LocalDate;
import java.util.UUID;

/**
 * The one source of a ledger line: a ride, a ticket order, a payment or a ride adjustment.
 * Exactly one is set, as the database demands. Source: V09 CK_tblLedgerEntry_Source.
 */
public record LedgerSource(Long rideId, LocalDate rideBusinessDate, UUID ticketOrderId, UUID paymentId,
        UUID rideAdjustmentId) {

    public LedgerSource {
        int set = (rideId == null ? 0 : 1) + (ticketOrderId == null ? 0 : 1) + (paymentId == null ? 0 : 1)
                + (rideAdjustmentId == null ? 0 : 1);
        if (set != 1) {
            throw new IllegalArgumentException("A ledger line needs exactly one source, got " + set);
        }
        if (rideId != null && rideBusinessDate == null) {
            throw new IllegalArgumentException("A ride source needs the ride business date");
        }
        if (rideId == null && rideBusinessDate != null) {
            throw new IllegalArgumentException("The ride business date belongs to a ride source only");
        }
    }

    public static LedgerSource ofRide(long rideId, LocalDate rideBusinessDate) {
        return new LedgerSource(rideId, rideBusinessDate, null, null, null);
    }

    public static LedgerSource ofTicketOrder(UUID ticketOrderId) {
        return new LedgerSource(null, null, ticketOrderId, null, null);
    }

    public static LedgerSource ofPayment(UUID paymentId) {
        return new LedgerSource(null, null, null, paymentId, null);
    }

    public static LedgerSource ofRideAdjustment(UUID rideAdjustmentId) {
        return new LedgerSource(null, null, null, null, rideAdjustmentId);
    }
}
