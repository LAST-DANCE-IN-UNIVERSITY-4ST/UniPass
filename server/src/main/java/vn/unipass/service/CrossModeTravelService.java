package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Rule outside the models: a card that taps on two different transport modes faster than any vehicle could go (SPECS Q55, Q61). */
public interface CrossModeTravelService {

    /** Result of one pass: cards examined and alerts raised. */
    record Result(int cardsChecked, int alertsRaised, String ruleVersion) {
    }

    /** Scans the ALLOW taps of the 24 hours up to asOf and raises IMPOSSIBLE_TRAVEL alerts for the operator of the second tap. */
    Result run(OffsetDateTime asOf, UUID actor);
}
