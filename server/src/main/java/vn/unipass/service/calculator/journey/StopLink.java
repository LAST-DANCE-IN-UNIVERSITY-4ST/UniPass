package vn.unipass.service.calculator.journey;

/** A walk between two stops that lets a rider change route (at most the transfer radius, SPECS 1.4). */
public record StopLink(int toStopId, int metres, int walkMinutes) {
}
