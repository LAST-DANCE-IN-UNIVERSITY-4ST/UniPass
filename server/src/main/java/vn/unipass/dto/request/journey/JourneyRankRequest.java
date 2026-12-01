package vn.unipass.dto.request.journey;

import java.util.List;

/** Body of POST /journeys/rank on the AI service. Carries features only, never an amount to pay (SPECS 1.23). */
public record JourneyRankRequest(List<Candidate> candidates, Profile profile) {

    public record Candidate(String id, int inVehicleMin, int waitMin, int walkMin, int transfers, long fareVnd) {
    }

    public record Profile(String priority, boolean hasPeriodTicket, boolean walletLow) {
    }
}
