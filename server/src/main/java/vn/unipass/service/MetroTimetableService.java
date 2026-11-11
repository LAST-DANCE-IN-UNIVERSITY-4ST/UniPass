package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.timetable.MetroLineResponse;
import vn.unipass.dto.response.timetable.MetroStationTimetableResponse;

/** Reads the published Hanoi Metro station boards. Display and trip suggestion only. */
public interface MetroTimetableService {

    /** Lists operating lines and their stations. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    List<MetroLineResponse> listLines();

    /** Returns one station board for weekday or weekend. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    MetroStationTimetableResponse getStation(String lineCode, String stationSlug, String dayType);
}
