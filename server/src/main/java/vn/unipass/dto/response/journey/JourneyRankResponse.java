package vn.unipass.dto.response.journey;

import java.util.List;
import java.util.Map;

/** Answer of POST /journeys/rank on the AI service: an order, scores and contributions, never an amount (SPECS 1.23). */
public record JourneyRankResponse(List<Ranked> ranking, String modelCode, String modelVersion) {

    public record Ranked(String id, double score, double probability, Map<String, Double> contrib) {
    }
}
