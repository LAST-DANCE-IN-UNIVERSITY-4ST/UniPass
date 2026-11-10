package vn.unipass.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.ride.RideRecord;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.ride.RideHistoryResponse;
import vn.unipass.entity.Route;
import vn.unipass.entity.Stop;
import vn.unipass.mapper.RideHistoryMapper;
import vn.unipass.repository.RideJdbcRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.PassengerAccountService;
import vn.unipass.service.RideHistoryService;
import vn.unipass.service.SystemLogService;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class RideHistoryServiceImpl implements RideHistoryService {

    private static final int MAX_PAGE_SIZE = 100;

    RideJdbcRepository rideJdbcRepository;
    RouteRepository routeRepository;
    StopRepository stopRepository;
    PassengerAccountService passengerAccountService;
    SystemLogService systemLogService;
    RideHistoryMapper rideHistoryMapper;

    // The caller's own rides, newest boarding first (UNI-75 Q7).
    @Override
    @Transactional(readOnly = true)
    public PageResponse<RideHistoryResponse> listMine(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        UUID transitAccountId = passengerAccountService.findMine().getTransitAccountId();
        log.info("[RideHistoryService.listMine] account={}, page={}, size={}", transitAccountId, safePage, safeSize);

        long total = rideJdbcRepository.countByAccount(transitAccountId);
        List<RideRecord> rides = rideJdbcRepository.findByAccount(transitAccountId, safeSize, safePage * safeSize);

        Map<Integer, Route> routes = routeRepository.findAllById(rides.stream().map(RideRecord::routeId).distinct().toList())
                .stream().collect(Collectors.toMap(Route::getRouteId, Function.identity()));
        Map<Integer, Stop> stopsById = stopRepository
                .findAllById(rides.stream()
                        .flatMap(ride -> Stream.of(ride.originStopId(), ride.destinationStopId()))
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList())
                .stream().collect(Collectors.toMap(Stop::getStopId, Function.identity()));

        List<RideHistoryResponse> items = rides.stream()
                .map(ride -> {
                    Route route = routes.get(ride.routeId());
                    Stop origin = stopsById.get(ride.originStopId());
                    Stop destination = stopsById.get(ride.destinationStopId());
                    return rideHistoryMapper.toResponse(ride, route == null ? null : route.getRouteCode(),
                            route == null ? null : route.getRouteName(),
                            origin == null ? null : origin.getStopName(), origin == null ? null : origin.getStopCode(),
                            origin == null ? null : origin.getLatitude(), origin == null ? null : origin.getLongitude(),
                            destination == null ? null : destination.getStopName(),
                            destination == null ? null : destination.getStopCode(),
                            destination == null ? null : destination.getLatitude(),
                            destination == null ? null : destination.getLongitude());
                })
                .toList();

        systemLogService.log("RideHistoryService", "listMine", "INFO",
                "Listed " + items.size() + " of " + total + " rides for account: " + transitAccountId);
        return PageResponse.<RideHistoryResponse>builder()
                .page(safePage)
                .size(safeSize)
                .totalElements(total)
                .totalPages((int) Math.ceil(total / (double) safeSize))
                .items(items)
                .build();
    }
}
