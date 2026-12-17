package vn.unipass.domain.journey;

import java.util.List;

/** The ranking service's answer: candidates best first, and the model that produced the order (SPECS 1.23). */
public record RankOutcome(String modelCode, String modelVersion, List<RankedCandidate> ranking) {
}
