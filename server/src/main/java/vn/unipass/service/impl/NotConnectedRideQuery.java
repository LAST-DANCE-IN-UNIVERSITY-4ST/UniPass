package vn.unipass.service.impl;

import java.time.LocalDate;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.service.RideQuery;

/**
 * Temporary RideQuery until module Đo ships the real one: no rides, so a run has no SINGLE_RIDE line yet. The demo seeder
 * writes no tblRide either (srs-08 Q90). Bảo deletes this class when the real RideQuery bean exists. Source: UNI-66 Q3 (A).
 */
@Slf4j
@Service
public class NotConnectedRideQuery implements RideQuery {

    // Answers with no single-ride fares and warns that module Đo is not connected (UNI-66 Q3 (A)).
    @Override
    public List<SingleRideFare> singleRideFares(LocalDate from, LocalDate to) {
        log.warn("[NotConnectedRideQuery.singleRideFares] RideQuery of module Đo is not connected yet; no single-ride fares "
                + "from {} to {}", from, to);
        return List.of();
    }
}
