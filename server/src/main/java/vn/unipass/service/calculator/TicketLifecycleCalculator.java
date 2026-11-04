package vn.unipass.service.calculator;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.unipass.enums.PassengerTicketStatus;

/**
 * Pure rules of a time pass's validity window and which ticket to act on. No Spring, no I/O.
 * Source: docs/database/06-ticket-sales.md §4.4; UNI-31 Q2, Q3, Q5.
 */
public final class TicketLifecycleCalculator {

    private TicketLifecycleCalculator() {}

    /**
     * True when the ticket is usable at {@code at}: ISSUED is always usable (not tapped yet, no window started), ACTIVE is
     * usable while {@code at} is not after {@code validTo}. Any other status is not usable (UP-SALE-09, Q3).
     */
    public static boolean isUsable(PassengerTicketStatus status, OffsetDateTime validTo, OffsetDateTime at) {
        if (status == PassengerTicketStatus.ISSUED) {
            return true;
        }
        if (status == PassengerTicketStatus.ACTIVE) {
            return !at.isAfter(validTo);
        }
        return false;
    }

    /** True when an ACTIVE ticket's window has passed {@code at}, so the caller should write it EXPIRED (Q2 b). */
    public static boolean isPastValidTo(OffsetDateTime validTo, OffsetDateTime at) {
        return at.isAfter(validTo);
    }

    /** ValidTo = ValidFrom + the product's ValidityDays, calendar days, no holiday adjustment (06 §4.4). */
    public static OffsetDateTime computeValidTo(OffsetDateTime validFrom, short validityDays) {
        return validFrom.plusDays(validityDays);
    }

    /**
     * Picks the ticket a call should act on at {@code at}: an ACTIVE candidate still usable at {@code at} (farthest
     * ValidTo first); else an ISSUED candidate (latest PurchasedAt first, always usable per {@link #isUsable}); else, when
     * nothing is usable, the ACTIVE candidate with the farthest ValidTo anyway, so the caller can still expire it
     * (Q2 b, Q5). A tie breaks on PassengerTicketId, so the choice does not depend on database row order (Q5, F3).
     */
    public static Optional<TicketCandidate> pick(List<TicketCandidate> candidates, OffsetDateTime at) {
        Comparator<TicketCandidate> byIdTiebreak = Comparator.comparing(TicketCandidate::passengerTicketId);
        Optional<TicketCandidate> usableActive = candidates.stream()
                .filter(c -> c.status() == PassengerTicketStatus.ACTIVE && !at.isAfter(c.validTo()))
                .max(Comparator.comparing(TicketCandidate::validTo).thenComparing(byIdTiebreak));
        if (usableActive.isPresent()) {
            return usableActive;
        }
        Optional<TicketCandidate> issued = candidates.stream().filter(c -> c.status() == PassengerTicketStatus.ISSUED)
                .max(Comparator.comparing(TicketCandidate::purchasedAt).thenComparing(byIdTiebreak));
        if (issued.isPresent()) {
            return issued;
        }
        return candidates.stream().filter(c -> c.status() == PassengerTicketStatus.ACTIVE)
                .max(Comparator.comparing(TicketCandidate::validTo).thenComparing(byIdTiebreak));
    }

    /** One ISSUED or ACTIVE row of tblPassengerTicket for the account, as read for {@link #pick}. */
    public record TicketCandidate(UUID passengerTicketId, PassengerTicketStatus status, OffsetDateTime validTo,
            OffsetDateTime purchasedAt) {
    }
}
