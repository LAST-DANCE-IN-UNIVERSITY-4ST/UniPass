package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.timetable.TimetableDetailResponse;
import vn.unipass.dto.response.timetable.TimetableRouteResponse;

/** Reads published terminal timetables. Display and trip suggestion only. */
public interface TimetableService {

    /** Lists every published route window. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    List<TimetableRouteResponse> listPublishedTimetables();

    /** Returns one route's terminal departures. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    TimetableDetailResponse getPublishedTimetable(String routeCode);
}
