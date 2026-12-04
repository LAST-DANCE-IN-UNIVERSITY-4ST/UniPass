package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Rule outside the models: many refused taps of one card that carry no route, which no model counts (SPECS Q56, Q60, Q67). */
public interface CardVelocityService {

    /** Result of one pass: cards examined and alerts raised. */
    record Result(int cardsChecked, int alertsRaised, String ruleVersion) {
    }

    /** Scans the refused taps without RouteId of the 24 hours up to asOf and raises VELOCITY alerts for the REGULATOR. */
    Result run(OffsetDateTime asOf, UUID actor);
}
