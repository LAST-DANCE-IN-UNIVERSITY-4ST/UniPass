package vn.unipass.dto.request.guard;

import java.util.Map;

/** One card sent to the AI service: its key (FareMediumId), its feature values, its group (the CoverageType of its latest ride, for gate QG4) and, for training, its label (0 or 1, null when unknown). */
public record GuardRowRequest(String key, Map<String, Double> features, Integer label, String group) {
}
