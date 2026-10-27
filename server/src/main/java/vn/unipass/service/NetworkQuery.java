package vn.unipass.service;

import vn.unipass.enums.ZoneCode;

/**
 * Cross-module read API for network facts. Source: docs/specs/architecture/03-giao-dien-module.md NetworkQuery.
 */
public interface NetworkQuery {

    /** Metres between two stops on the same variant: |cum_out − cum_in|. SPECS §1.4 UP-NET-05. */
    int distanceMetres(int routeVariantId, int originStopId, int destinationStopId);

    /** Zone of a stop. SPECS §1.2 UP-NET-02. */
    ZoneCode zoneCode(int stopId);

    /** Operator organization snapshot source for a route. SPECS §1.3 UP-NET-03. */
    int organizationIdOfRoute(int routeId);
}
