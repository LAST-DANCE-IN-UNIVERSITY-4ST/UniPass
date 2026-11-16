package vn.unipass.service.calculator.journey;

/** A stop found near a point: walking metres and estimated walking minutes (SPECS 1.2, 1.3). */
public record NearbyStop(int stopId, String stopCode, int metres, int walkMinutes) {
}
