package vn.unipass.domain.journey;

import vn.unipass.enums.JourneyPriority;

/** What the ranking service may know about the rider: the chosen priority, a period ticket, a low wallet (SPECS 1.23). */
public record RankProfile(JourneyPriority priority, boolean hasPeriodTicket, boolean walletLow) {
}
