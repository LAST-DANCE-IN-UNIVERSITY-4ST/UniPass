package vn.unipass.domain.journey;

/** A resolved journey start or end: a label and the coordinates the search used. */
public record JourneyEndpoint(String label, double latitude, double longitude) {
}
