package vn.unipass.domain.guard;

import java.time.OffsetDateTime;

/** The time a ride was open: from boarding to alighting, or to the scoring time when it is still open. */
public record GuardRideInterval(OffsetDateTime start, OffsetDateTime end) {
}
