package vn.unipass.dto.response.allocation;

import vn.unipass.enums.TransportMode;

/**
 * One route's boardings and distance for one ticket within one window, as {@link vn.unipass.service.RideQuery} answers.
 * Only rides of the ticket being asked about, BusinessDate inside the window (UNI-32 Q2, §1.E2).
 */
public record RouteUsage(int routeId, int organizationId, TransportMode transportMode, int boardingsCount, long totalDistanceM) {
}
