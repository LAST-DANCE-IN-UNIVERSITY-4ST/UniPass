package vn.unipass.service;

/**
 * Interface of module Đo (Bảo), used by module Thu to read distances along a route variant. Until Bảo supplies the real one,
 * tests use a fake and production uses a default that refuses. Source: docs/specs/architecture/03-giao-dien-module.md (NetworkQuery);
 * V03 tblRouteVariantStop; srs-02 UP-NET-05, UP-NET-06; UNI-27 Q1.
 */
public interface NetworkQuery {

    /** Metres between two stops of one route variant: the difference of their cumulative distances (UP-NET-05). */
    int distanceMetres(int routeVariantId, int fromSeqNo, int toSeqNo);

    /** Metres from a stop to the terminal stop of the same route variant (the end of the route). */
    int distanceToTerminalMetres(int routeVariantId, int fromSeqNo);
}
