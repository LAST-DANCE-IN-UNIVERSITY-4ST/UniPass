package vn.unipass.mapper;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import vn.unipass.dto.response.timetable.MetroDepartureResponse;
import vn.unipass.dto.response.timetable.MetroLineResponse;
import vn.unipass.dto.response.timetable.MetroStationSummaryResponse;
import vn.unipass.dto.response.timetable.MetroStationTimetableResponse;
import vn.unipass.entity.MetroLineSnapshot;
import vn.unipass.entity.MetroStationDeparture;
import vn.unipass.entity.MetroStationSnapshot;

/** Entity to published metro timetable DTOs. Clocks stay HH:mm. */
@Mapper(componentModel = "spring")
public interface MetroTimetableMapper {

    DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    /** Formats a station clock as HH:mm. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
    @Named("clock")
    default String clock(LocalTime time) {
        return time == null ? null : CLOCK.format(time);
    }

    @Mapping(target = "hoursStart", source = "hoursStart", qualifiedByName = "clock")
    @Mapping(target = "hoursEnd", source = "hoursEnd", qualifiedByName = "clock")
    MetroStationSummaryResponse toSummary(MetroStationSnapshot station);

    @Mapping(target = "stations", source = "stations")
    MetroLineResponse toLine(MetroLineSnapshot line, List<MetroStationSnapshot> stations);

    @Mapping(target = "departTime", source = "departTime", qualifiedByName = "clock")
    MetroDepartureResponse toDeparture(MetroStationDeparture departure);

    @Mapping(target = "lineCode", source = "station.line.lineCode")
    @Mapping(target = "lineName", source = "station.line.lineName")
    @Mapping(target = "sourceUrl", source = "station.line.sourceUrl")
    @Mapping(target = "hoursStart", source = "station.hoursStart", qualifiedByName = "clock")
    @Mapping(target = "hoursEnd", source = "station.hoursEnd", qualifiedByName = "clock")
    @Mapping(target = "departures", source = "departures")
    MetroStationTimetableResponse toStation(
            MetroStationSnapshot station, String dayType, List<MetroStationDeparture> departures);
}
