package vn.unipass.service.impl;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.timetable.MetroLineResponse;
import vn.unipass.dto.response.timetable.MetroStationTimetableResponse;
import vn.unipass.entity.MetroLineSnapshot;
import vn.unipass.entity.MetroStationDeparture;
import vn.unipass.entity.MetroStationSnapshot;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.MetroTimetableMapper;
import vn.unipass.repository.MetroLineSnapshotRepository;
import vn.unipass.repository.MetroStationDepartureRepository;
import vn.unipass.repository.MetroStationSnapshotRepository;
import vn.unipass.service.MetroTimetableService;
import vn.unipass.service.SystemLogService;

/** Reads the metro snapshot loaded from metrohanoi.vn. Source: docs/database/02-organization-network.md §7. */
@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MetroTimetableServiceImpl implements MetroTimetableService {

    private static final Set<String> DAY_TYPES = Set.of("weekday", "weekend");

    MetroLineSnapshotRepository metroLineSnapshotRepository;
    MetroStationSnapshotRepository metroStationSnapshotRepository;
    MetroStationDepartureRepository metroStationDepartureRepository;
    MetroTimetableMapper metroTimetableMapper;
    SystemLogService systemLogService;

    /** Lists operating lines and their stations. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    @Override
    @Transactional(readOnly = true)
    public List<MetroLineResponse> listLines() {
        log.info("[MetroTimetable.listLines]");
        List<MetroLineResponse> lines = metroLineSnapshotRepository.findAllByOrderByLineCodeAsc().stream()
                .map(this::toLine)
                .toList();
        systemLogService.log("MetroTimetable", "listLines", "INFO", "count=" + lines.size());
        return lines;
    }

    /** Returns one station board for weekday or weekend. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    @Override
    @Transactional(readOnly = true)
    public MetroStationTimetableResponse getStation(String lineCode, String stationSlug, String dayType) {
        String line = lineCode == null ? "" : lineCode.trim();
        String slug = stationSlug == null ? "" : stationSlug.trim().toLowerCase(Locale.ROOT);
        String day = dayType == null || dayType.isBlank() ? "weekday" : dayType.trim().toLowerCase(Locale.ROOT);
        log.info("[MetroTimetable.getStation] line={} slug={} day={}", line, slug, day);
        if (!DAY_TYPES.contains(day)) {
            throw new AppException(ErrorCode.METRO_DAY_TYPE_INVALID);
        }
        MetroStationSnapshot station = metroStationSnapshotRepository.findByLineCodeAndSlug(line, slug)
                .orElseThrow(() -> {
                    log.warn("[MetroTimetable.getStation] missing line={} slug={}", line, slug);
                    systemLogService.log("MetroTimetable", "getStation", "WARN", "missing " + line + "/" + slug);
                    return new AppException(ErrorCode.METRO_TIMETABLE_NOT_FOUND);
                });
        List<MetroStationDeparture> departures = metroStationDepartureRepository
                .findByStationAndDayType(station.getMetroStationSnapshotId(), day);
        systemLogService.log("MetroTimetable", "getStation", "INFO",
                line + "/" + slug + " day=" + day + " departures=" + departures.size());
        return metroTimetableMapper.toStation(station, day, departures);
    }

    private MetroLineResponse toLine(MetroLineSnapshot line) {
        List<MetroStationSnapshot> stations = metroStationSnapshotRepository.findByLineCode(line.getLineCode());
        return metroTimetableMapper.toLine(line, stations);
    }
}
