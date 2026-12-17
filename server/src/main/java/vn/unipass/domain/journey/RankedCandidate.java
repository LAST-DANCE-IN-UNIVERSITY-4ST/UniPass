package vn.unipass.domain.journey;

import java.util.Map;

/** A candidate's score, choice probability and the share of each factor, as returned by the ranking service. Not money. */
public record RankedCandidate(String id, double score, double probability, Map<String, Double> contrib) {
}
