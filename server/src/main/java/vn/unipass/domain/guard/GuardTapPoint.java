package vn.unipass.domain.guard;

import java.time.OffsetDateTime;

/** One ALLOW tap of a card for the feature formulas: when, on which device and at which stop (null when the tap has no stop, SPECS Q10 a). */
public record GuardTapPoint(OffsetDateTime tappedAt, int deviceId, GuardStopPoint stop) {
}
