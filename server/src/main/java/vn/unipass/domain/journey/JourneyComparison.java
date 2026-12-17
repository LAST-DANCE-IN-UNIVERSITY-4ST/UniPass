package vn.unipass.domain.journey;

/** How the recommended journey differs from the second one: minutes, fare and transfers (second minus recommended). */
public record JourneyComparison(int minutesFaster, long fareDifferenceVnd, int transfersDifference) {
}
