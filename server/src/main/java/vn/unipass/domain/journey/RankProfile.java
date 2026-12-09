package vn.unipass.domain.journey;

import java.util.List;
import vn.unipass.enums.JourneyPriority;

/**
 * What the ranking service may know about the rider: the chosen priority, a period ticket, a low wallet and the codes of the
 * entitlements in force (SPECS 1.23, 1.50).
 */
public record RankProfile(JourneyPriority priority, boolean hasPeriodTicket, boolean walletLow, List<String> entitlements) {

    /** A rider with no entitlement (a guest, or a passenger without one). */
    public RankProfile(JourneyPriority priority, boolean hasPeriodTicket, boolean walletLow) {
        this(priority, hasPeriodTicket, walletLow, List.of());
    }
}
