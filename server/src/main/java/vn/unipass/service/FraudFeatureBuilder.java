package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * The one place that computes the AI Guard features, for simulated and real cards alike, so training and scoring use the same
 * calculation (SPECS Q36 a, de-xuat §4.2). It only reads tblTapEvent, tblTapAttempt, tblRide, tblStop and tblRouteVariantStop.
 */
public interface FraudFeatureBuilder {

    /**
     * The seven features (names of {@code GuardFeatureNames}) of every card active in the 24 hours up to asOf; a null value means the
     * card has no pair of taps for that feature. A non-null {@code onlyCards} restricts the result to those cards.
     */
    Map<UUID, Map<String, Double>> build(OffsetDateTime asOf, Collection<UUID> onlyCards);
}
