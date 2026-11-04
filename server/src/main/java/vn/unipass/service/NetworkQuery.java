package vn.unipass.service;

import java.time.LocalDate;

/**
 * Interface of module Đo (Bảo), used by module Thu and Kiên to read distances, zone and operator.
 * Source: docs/specs/architecture/03-giao-dien-module.md (NetworkQuery); UNI-27 Q1; UNI-58 Q2 a; UNI-59.
 */
public interface NetworkQuery {

    /** Metres between two stops of one route variant: the difference of their cumulative distances (UP-NET-05). */
    int distanceMetres(int routeVariantId, int fromSeqNo, int toSeqNo);

    /** Metres from a stop to the terminal stop of the same route variant (the end of the route). */
    int distanceToTerminalMetres(int routeVariantId, int fromSeqNo);

    /** ZoneCode of a stop: RING1 or OUTSIDE (UP-NET-02; UNI-58). */
    String zoneCode(int stopId);

    /** PRIMARY operator organization of the route on the given date (UP-NET-03; UNI-58). */
    int operatorOrganizationId(int routeId, LocalDate onDate);
}
