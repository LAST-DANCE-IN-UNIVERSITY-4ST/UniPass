package vn.unipass.enums;

/** Who orders the suggested journeys: the AI ranking service (with a fallback) or the fixed rule only. Source: .vibe/UNI-91 SPECS 1.24. */
public enum JourneyRankingMode {
    MODEL,
    RULE
}
