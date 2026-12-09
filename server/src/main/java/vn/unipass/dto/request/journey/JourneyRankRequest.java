package vn.unipass.dto.request.journey;

import java.util.List;
import java.util.Map;

/**
 * Body of POST /journeys/rank on the AI service. Carries features only, never an amount to pay (SPECS 1.23). `model` holds the
 * weights of the version in service so the AI service keeps no state; it is null when the base model of the AI image ranks (SPECS 1.57).
 */
public record JourneyRankRequest(List<Candidate> candidates, Profile profile, Model model) {

    public record Candidate(String id, int inVehicleMin, int waitMin, int walkMin, int transfers, long fareVnd) {
    }

    public record Profile(String priority, boolean hasPeriodTicket, boolean walletLow, List<String> entitlements) {
    }

    public record Model(String modelCode, String modelVersion, Map<String, Double> betas,
                        Map<String, Map<String, Double>> deltas) {
    }
}
