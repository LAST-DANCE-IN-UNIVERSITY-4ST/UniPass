package vn.unipass.domain.clearing;

import java.time.LocalDate;
import java.util.List;

/**
 * Single-ride fares of one organization, route and business date, summed by module Đo, with the rides behind them for
 * the input hash. Source: srs-08 UP-CLR-02, UP-CLR-21, Q82, Q83; docs/specs/architecture/03-giao-dien-module.md (RideQuery).
 */
public record SingleRideFare(int organizationId, int routeId, LocalDate businessDate, long fareAmountVnd, List<Long> rideIds) {

    public SingleRideFare {
        rideIds = List.copyOf(rideIds);
    }
}
