package vn.unipass.domain.journey;

/** A stop a ride passes, from boarding to alighting, in order: name and coordinates for the map. Source: UNI-91 SPECS 1.20. */
public record PricedLegStop(String name, double latitude, double longitude) {
}
