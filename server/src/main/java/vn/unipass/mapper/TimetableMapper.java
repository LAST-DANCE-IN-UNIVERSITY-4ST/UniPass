package vn.unipass.mapper;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import vn.unipass.dto.response.timetable.TerminalDepartureResponse;
import vn.unipass.dto.response.timetable.TimetableDetailResponse;
import vn.unipass.dto.response.timetable.TimetableRouteResponse;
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

    @Mapping(target = "effectiveFrom", source = "notice.effectiveFrom")
    @Mapping(target = "publishedOn", source = "notice.publishedOn")
    @Mapping(target = "noticeNumber", source = "notice.noticeNumber")
    @Mapping(target = "sourceUrl", source = "notice.sourceUrl")
    @Mapping(target = "terminalAFirst", source = "terminalAFirst", qualifiedByName = "clock")
    @Mapping(target = "terminalALast", source = "terminalALast", qualifiedByName = "clock")
    @Mapping(target = "terminalBFirst", source = "terminalBFirst", qualifiedByName = "clock")
    @Mapping(target = "terminalBLast", source = "terminalBLast", qualifiedByName = "clock")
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
    @Mapping(target = "departures", source = "departures")
    TimetableDetailResponse toDetail(RouteServiceWindow window, List<TerminalDeparture> departures);
}
