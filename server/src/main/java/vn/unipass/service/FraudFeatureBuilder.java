package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import vn.unipass.domain.guard.GuardMode;

/**
 * The one place that computes the AI Guard features, for simulated and real cards alike, so training and scoring use the same
 * calculation (SPECS Q36 a, de-xuat §4.2). It only reads tblTapEvent, tblTapAttempt, tblRide, tblStop and tblRouteVariantStop.
 */
public interface FraudFeatureBuilder {

    /**
     * The seven features (names of {@code GuardFeatureNames}) of every card active on one transport mode in the 24 hours up to asOf; a
     * null value means the card has no pair of taps for that feature. Only taps, refused taps (through their route) and rides of that mode
     * count; a refused tap with no route is left to the card rule (SPECS Q56, Q67). A non-null {@code onlyCards} restricts the result.
     */
    Map<UUID, Map<String, Double>> build(OffsetDateTime asOf, GuardMode mode, Collection<UUID> onlyCards);
}
