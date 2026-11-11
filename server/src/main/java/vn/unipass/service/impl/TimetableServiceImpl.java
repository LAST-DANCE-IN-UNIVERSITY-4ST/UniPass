package vn.unipass.service.impl;

import java.util.List;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.timetable.TimetableDetailResponse;
import vn.unipass.dto.response.timetable.TimetableRouteResponse;
import vn.unipass.entity.PublishedRouteStop;
import vn.unipass.entity.RouteServiceWindow;
import vn.unipass.entity.TerminalDeparture;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.TimetableMapper;
import vn.unipass.repository.PublishedRouteStopRepository;
import vn.unipass.repository.RouteServiceWindowRepository;
import vn.unipass.repository.TerminalDepartureRepository;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TimetableService;

/** Reads the Transerco terminal boards stored for display. Source: docs/database/02-organization-network.md §7. */
@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TimetableServiceImpl implements TimetableService {

    RouteServiceWindowRepository routeServiceWindowRepository;
    TerminalDepartureRepository terminalDepartureRepository;
    PublishedRouteStopRepository publishedRouteStopRepository;
    TimetableMapper timetableMapper;
    SystemLogService systemLogService;

    /** Lists every published route window. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    @Override
    @Transactional(readOnly = true)
    public List<TimetableRouteResponse> listPublishedTimetables() {
        log.info("[Timetable.listPublishedTimetables]");
        List<TimetableRouteResponse> list = routeServiceWindowRepository.findAllWithNotice().stream()
                .map(timetableMapper::toRoute)
                .toList();
        systemLogService.log("Timetable", "listPublishedTimetables", "INFO", "count=" + list.size());
        return list;
    }

    /** Returns one route's terminal departures. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    @Override
    @Transactional(readOnly = true)
    public TimetableDetailResponse getPublishedTimetable(String routeCode) {
        String code = routeCode == null ? "" : routeCode.trim().toUpperCase(Locale.ROOT);
        log.info("[Timetable.getPublishedTimetable] routeCode={}", code);
        List<RouteServiceWindow> found = routeServiceWindowRepository.findByRouteCodeWithNotice(code);
        if (found.isEmpty()) {
            log.warn("[Timetable.getPublishedTimetable] missing routeCode={}", code);
            systemLogService.log("Timetable", "getPublishedTimetable", "WARN", "missing routeCode=" + code);
            throw new AppException(ErrorCode.TIMETABLE_NOT_FOUND);
        }
        RouteServiceWindow window = found.getFirst();
        List<TerminalDeparture> departures = terminalDepartureRepository.findByWindowId(window.getRouteServiceWindowId());
        List<PublishedRouteStop> stops = publishedRouteStopRepository.findByWindowId(window.getRouteServiceWindowId());
        TimetableDetailResponse detail = timetableMapper.toDetail(window, departures);
        detail.setStops(timetableMapper.toStops(stops));
        systemLogService.log("Timetable", "getPublishedTimetable", "INFO",
                "routeCode=" + code + " departures=" + departures.size() + " stops=" + stops.size());
        return detail;
    }
}
