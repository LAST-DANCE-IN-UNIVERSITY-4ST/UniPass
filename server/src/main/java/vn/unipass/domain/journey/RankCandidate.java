package vn.unipass.domain.journey;

/** One priced journey as the ranking service sees it. `fareVnd` is the payable fare, a feature only (SPECS 1.23). */
public record RankCandidate(String id, int inVehicleMin, int waitMin, int walkMin, int transfers, long fareVnd) {
}
