package vn.unipass.domain.clearing;

/** Riders and metres of one group of finished rides in a month: the persons who rode at least once, and all their metres. */
public record SubsidyRiderTotals(int persons, long distanceM) {
}
