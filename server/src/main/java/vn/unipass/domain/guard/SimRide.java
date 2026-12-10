package vn.unipass.domain.guard;

/** One ride of a simulated card: boarding and alighting moments (alighting null while the ride is open) and the kind of stops it joins. */
public record SimRide(long boardOffsetSeconds, Long alightOffsetSeconds, String stopKind, int stopIndex) {
}
