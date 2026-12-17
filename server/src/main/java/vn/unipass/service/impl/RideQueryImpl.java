package vn.unipass.service.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.domain.clearing.SingleRideUsage;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.repository.RideJdbcRepository;
import vn.unipass.service.RideQuery;
import vn.unipass.service.SystemLogService;

/** Module Đo RideQuery for DTi and recommendations. Source: UNI-58 Q13; UNI-32. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RideQueryImpl implements RideQuery {

    RideJdbcRepository rideJdbcRepository;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public List<RouteUsage> ridesOfTicketInWindow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        log.info("[RideQuery.ridesOfTicketInWindow] ticket {} {}..{}", passengerTicketId, windowStart, windowEnd);
        List<RouteUsage> usages = rideJdbcRepository.aggregateByTicket(passengerTicketId, windowStart, windowEnd);
        systemLogService.log("RideQuery", "ridesOfTicketInWindow", "INFO",
                "ticket=" + passengerTicketId + " routes=" + usages.size());
        return usages;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RouteUsage> ridesOfAccountInWindow(UUID transitAccountId, LocalDate observationStart, LocalDate observationEnd) {
        log.info("[RideQuery.ridesOfAccountInWindow] account {} {}..{}", transitAccountId, observationStart, observationEnd);
        List<RouteUsage> usages = rideJdbcRepository.aggregateByAccount(transitAccountId, observationStart, observationEnd);
        systemLogService.log("RideQuery", "ridesOfAccountInWindow", "INFO",
                "account=" + transitAccountId + " routes=" + usages.size());
        return usages;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SingleRideFare> singleRideFares(LocalDate from, LocalDate to) {
        log.info("[RideQuery.singleRideFares] {}..{}", from, to);
        List<SingleRideFare> fares = rideJdbcRepository.aggregateSingleRideFares(from, to);
        systemLogService.log("RideQuery", "singleRideFares", "INFO",
                from + ".." + to + " groups=" + fares.size());
        return fares;
    }

    // Rides, metres and route behind the single-ride lines, for the kilometres of a line. Source: UNI-84 SPECS B6, Q2, Q3.
    @Override
    @Transactional(readOnly = true)
    public List<SingleRideUsage> singleRideUsages(LocalDate from, LocalDate to) {
        log.info("[RideQuery.singleRideUsages] {}..{}", from, to);
        List<SingleRideUsage> usages = rideJdbcRepository.aggregateSingleRideUsages(from, to);
        systemLogService.log("RideQuery", "singleRideUsages", "INFO", from + ".." + to + " groups=" + usages.size());
        return usages;
    }
}
