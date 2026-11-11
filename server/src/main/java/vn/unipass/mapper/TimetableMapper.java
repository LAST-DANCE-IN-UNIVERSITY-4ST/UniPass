package vn.unipass.mapper;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import vn.unipass.dto.response.timetable.PublishedRouteStopResponse;
import vn.unipass.dto.response.timetable.TerminalDepartureResponse;
import vn.unipass.dto.response.timetable.TimetableDetailResponse;
import vn.unipass.dto.response.timetable.TimetableRouteResponse;
import vn.unipass.entity.PublishedRouteStop;
import vn.unipass.entity.RouteServiceWindow;
import vn.unipass.entity.TerminalDeparture;

/** Entity to published-timetable DTOs. Clock values stay HH:mm. Source: docs/database/02-organization-network.md §7. */
@Mapper(componentModel = "spring")
public interface TimetableMapper {

    DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    /** Formats a terminal clock as HH:mm. Source: docs/database/02-organization-network.md §7. */
    @Named("clock")
    default String clock(LocalTime time) {
        return time == null ? null : CLOCK.format(time);
    }

    /** WGS84 degrees for the trip map. Null stays null. Source: docs/database/02-organization-network.md §7. */
    @Named("coordinate")
    default Double coordinate(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    @Mapping(target = "effectiveFrom", source = "notice.effectiveFrom")
    @Mapping(target = "publishedOn", source = "notice.publishedOn")
    @Mapping(target = "noticeNumber", source = "notice.noticeNumber")
    @Mapping(target = "sourceUrl", source = "notice.sourceUrl")
    @Mapping(target = "terminalAFirst", source = "terminalAFirst", qualifiedByName = "clock")
    @Mapping(target = "terminalALast", source = "terminalALast", qualifiedByName = "clock")
    @Mapping(target = "terminalBFirst", source = "terminalBFirst", qualifiedByName = "clock")
    @Mapping(target = "terminalBLast", source = "terminalBLast", qualifiedByName = "clock")
    @Mapping(target = "terminalALatitude", source = "terminalALatitude", qualifiedByName = "coordinate")
    @Mapping(target = "terminalALongitude", source = "terminalALongitude", qualifiedByName = "coordinate")
    @Mapping(target = "terminalBLatitude", source = "terminalBLatitude", qualifiedByName = "coordinate")
    @Mapping(target = "terminalBLongitude", source = "terminalBLongitude", qualifiedByName = "coordinate")
    TimetableRouteResponse toRoute(RouteServiceWindow window);

    @Mapping(target = "departTime", source = "departTime", qualifiedByName = "clock")
    TerminalDepartureResponse toDeparture(TerminalDeparture departure);

    @Mapping(target = "effectiveFrom", source = "window.notice.effectiveFrom")
    @Mapping(target = "publishedOn", source = "window.notice.publishedOn")
    @Mapping(target = "noticeNumber", source = "window.notice.noticeNumber")
    @Mapping(target = "sourceUrl", source = "window.notice.sourceUrl")
    @Mapping(target = "terminalAFirst", source = "window.terminalAFirst", qualifiedByName = "clock")
    @Mapping(target = "terminalALast", source = "window.terminalALast", qualifiedByName = "clock")
    @Mapping(target = "terminalBFirst", source = "window.terminalBFirst", qualifiedByName = "clock")
    @Mapping(target = "terminalBLast", source = "window.terminalBLast", qualifiedByName = "clock")
    @Mapping(target = "terminalALatitude", source = "window.terminalALatitude", qualifiedByName = "coordinate")
    @Mapping(target = "terminalALongitude", source = "window.terminalALongitude", qualifiedByName = "coordinate")
    @Mapping(target = "terminalBLatitude", source = "window.terminalBLatitude", qualifiedByName = "coordinate")
    @Mapping(target = "terminalBLongitude", source = "window.terminalBLongitude", qualifiedByName = "coordinate")
    @Mapping(target = "departures", source = "departures")
    @Mapping(target = "stops", ignore = true)
    TimetableDetailResponse toDetail(RouteServiceWindow window, List<TerminalDeparture> departures);

    @Mapping(target = "latitude", source = "latitude", qualifiedByName = "coordinate")
    @Mapping(target = "longitude", source = "longitude", qualifiedByName = "coordinate")
    PublishedRouteStopResponse toStop(PublishedRouteStop stop);

    List<PublishedRouteStopResponse> toStops(List<PublishedRouteStop> stops);
}
