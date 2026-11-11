package vn.unipass.database;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.service.SystemLogService;

/**
 * Loads the published bus and metro clocks from classpath seed files when the tables are empty.
 * Terminal coordinates are applied on every start from seed/transerco-terminal-places.json, including when the
 * notice was already inserted by Flyway, so a clone shows the same map.
 * A clone that starts the API therefore shows the same boards. Existing departure rows are left as they are.
 * Source: docs/database/02-organization-network.md §7, 2026-11-11.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PublishedTimetableSeeder implements ApplicationRunner {

    private static final UUID ACTOR = UUID.fromString("00000000-0000-7000-8000-000000000001");
    private static final String TRANSCO_SEED = "seed/transerco-terminal-timetable.json";
    private static final String TRANSCO_PLACES = "seed/transerco-terminal-places.json";
    private static final String TRANSCO_STOPS = "seed/transerco-route-stops.json";
    private static final String METRO_SEED = "seed/metro-hanoi-timetable.json";

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final SystemLogService systemLogService;

    /** Inserts a missing Transerco notice and a missing Metro snapshot. Source: docs/database/02-organization-network.md §7. */
    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        seedTranserco();
        seedMetro();
    }

    private void seedTranserco() throws Exception {
        Integer existing = jdbcTemplate.queryForObject(
                "select count(*) from tblTimetableNotice where NoticeCode = 'TRANSCO-2048-20260901'", Integer.class);
        if (existing != null && existing > 0) {
            log.info("[PublishedTimetableSeeder.seedTranserco] Notice already present");
            placeTerminals();
            placeRouteStops();
            return;
        }
        TransercoSeed seed = read(TRANSCO_SEED, TransercoSeed.class);
        Integer noticeId = jdbcTemplate.queryForObject("""
                insert into tblTimetableNotice (
                    NoticeCode, NoticeNumber, OperatorName, Title, SourceUrl, PublishedOn, EffectiveFrom, CreatedBy, UpdatedBy)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                returning TimetableNoticeId
                """, Integer.class,
                seed.noticeCode(), seed.noticeNumber(), seed.operatorName(), seed.title(), seed.sourceUrl(),
                java.sql.Date.valueOf(seed.publishedOn()), java.sql.Date.valueOf(seed.effectiveFrom()), ACTOR, ACTOR);
        for (TransercoRoute route : seed.routes()) {
            Integer windowId = jdbcTemplate.queryForObject("""
                    insert into tblRouteServiceWindow (
                        TimetableNoticeId, RouteCode, RouteName, TerminalAName, TerminalBName, HeadwayMinutes,
                        TerminalAFirst, TerminalALast, TerminalBFirst, TerminalBLast, TripsPerDay, VehicleCount,
                        CreatedBy, UpdatedBy)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    returning RouteServiceWindowId
                    """, Integer.class,
                    noticeId, route.routeCode(), route.routeName(), route.terminalAName(), route.terminalBName(),
                    route.headwayMinutes(), time(route.terminalAFirst()), time(route.terminalALast()),
                    time(route.terminalBFirst()), time(route.terminalBLast()), route.tripsPerDay(), route.vehicleCount(),
                    ACTOR, ACTOR);
            insertBusDepartures(windowId, route);
        }
        placeTerminals();
        placeRouteStops();
        log.info("[PublishedTimetableSeeder.seedTranserco] Loaded {} routes", seed.routes().size());
        systemLogService.log("PublishedTimetableSeeder", "seedTranserco", "INFO", "routes=" + seed.routes().size());
    }

    private void insertBusDepartures(Integer windowId, TransercoRoute route) {
        List<TransercoDeparture> rows = route.departures();
        jdbcTemplate.batchUpdate("""
                insert into tblTerminalDeparture (
                    RouteServiceWindowId, DirectionCode, TerminalName, VehicleNo, DepartTime, SortOrder, CreatedBy, UpdatedBy)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                """, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement statement, int index) throws java.sql.SQLException {
                TransercoDeparture row = rows.get(index);
                String terminal = "A".equals(row.direction()) ? route.terminalAName() : route.terminalBName();
                statement.setInt(1, windowId);
                statement.setString(2, row.direction());
                statement.setString(3, terminal);
                statement.setShort(4, row.vehicleNo().shortValue());
                statement.setTime(5, time(row.departTime()));
                statement.setShort(6, row.sortOrder().shortValue());
                statement.setObject(7, ACTOR);
                statement.setObject(8, ACTOR);
            }

            @Override
            public int getBatchSize() {
                return rows.size();
            }
        });
    }

    /** Writes the two terminal coordinates onto each published route. Safe to run again. */
    private void placeTerminals() throws Exception {
        TerminalPlaceSeed seed = read(TRANSCO_PLACES, TerminalPlaceSeed.class);
        int placed = 0;
        for (TerminalPlace place : seed.places()) {
            int updated = jdbcTemplate.update("""
                    update tblRouteServiceWindow
                    set TerminalALatitude = ?, TerminalALongitude = ?, TerminalBLatitude = ?, TerminalBLongitude = ?,
                        UpdatedAt = now(), UpdatedBy = ?
                    where RouteCode = ?
                    """,
                    place.terminalALatitude(), place.terminalALongitude(),
                    place.terminalBLatitude(), place.terminalBLongitude(),
                    ACTOR, place.routeCode());
            placed += updated;
        }
        log.info("[PublishedTimetableSeeder.placeTerminals] Placed {} route ends", placed);
        systemLogService.log("PublishedTimetableSeeder", "placeTerminals", "INFO", "routes=" + placed);
    }

    /** Replaces the stop list of every published route. Safe to run again. Display only. */
    private void placeRouteStops() throws Exception {
        RouteStopSeed seed = read(TRANSCO_STOPS, RouteStopSeed.class);
        int placed = 0;
        for (RouteStops route : seed.routes()) {
            List<Integer> windowIds = jdbcTemplate.query(
                    "select RouteServiceWindowId from tblRouteServiceWindow where RouteCode = ?",
                    (rs, row) -> rs.getInt(1), route.routeCode());
            if (windowIds.isEmpty()) {
                continue;
            }
            Integer windowId = windowIds.getFirst();
            jdbcTemplate.update("delete from tblPublishedRouteStop where RouteServiceWindowId = ?", windowId);
            for (RouteStopDirection direction : route.directions()) {
                List<RouteStop> stops = direction.stops();
                jdbcTemplate.batchUpdate("""
                        insert into tblPublishedRouteStop (
                            RouteServiceWindowId, DirectionCode, SortOrder, StopName, Latitude, Longitude,
                            CreatedBy, UpdatedBy)
                        values (?, ?, ?, ?, ?, ?, ?, ?)
                        """, new BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(PreparedStatement statement, int index) throws java.sql.SQLException {
                        RouteStop stop = stops.get(index);
                        statement.setInt(1, windowId);
                        statement.setString(2, direction.direction());
                        statement.setShort(3, stop.sortOrder().shortValue());
                        statement.setString(4, stop.stopName());
                        statement.setBigDecimal(5, stop.latitude());
                        statement.setBigDecimal(6, stop.longitude());
                        statement.setObject(7, ACTOR);
                        statement.setObject(8, ACTOR);
                    }

                    @Override
                    public int getBatchSize() {
                        return stops.size();
                    }
                });
                placed += stops.size();
            }
        }
        log.info("[PublishedTimetableSeeder.placeRouteStops] Placed {} stops", placed);
        systemLogService.log("PublishedTimetableSeeder", "placeRouteStops", "INFO", "stops=" + placed);
    }

    private void seedMetro() throws Exception {
        Integer existing = jdbcTemplate.queryForObject("select count(*) from tblMetroLineSnapshot", Integer.class);
        if (existing != null && existing > 0) {
            log.info("[PublishedTimetableSeeder.seedMetro] Snapshot already present");
            return;
        }
        MetroSeed seed = read(METRO_SEED, MetroSeed.class);
        int departures = 0;
        for (MetroLine line : seed.lines()) {
            Integer lineId = jdbcTemplate.queryForObject("""
                    insert into tblMetroLineSnapshot (
                        LineCode, LineName, OperatingHoursText, Status, SourceUrl, FetchedOn, CreatedBy, UpdatedBy)
                    values (?, ?, ?, ?, ?, ?, ?, ?)
                    returning MetroLineSnapshotId
                    """, Integer.class,
                    line.code(), line.name(), line.operatingHoursText(), line.status(), seed.sourceUrl(),
                    java.sql.Date.valueOf(seed.fetchedOn()), ACTOR, ACTOR);
            for (MetroStation station : line.stations()) {
                Integer stationId = insertStation(lineId, station);
                departures += station.departures().size();
                insertMetroDepartures(stationId, station.departures());
            }
        }
        log.info("[PublishedTimetableSeeder.seedMetro] Loaded {} lines, {} departures", seed.lines().size(), departures);
        systemLogService.log("PublishedTimetableSeeder", "seedMetro", "INFO", "departures=" + departures);
    }

    private Integer insertStation(Integer lineId, MetroStation station) {
        return jdbcTemplate.queryForObject("""
                insert into tblMetroStationSnapshot (
                    MetroLineSnapshotId, StationSlug, StationName, SortOrder, Address, Latitude, Longitude,
                    PublishedDistanceM, StationType, Status, HoursStart, HoursEnd, FrequencyText, FrequencyMin, FrequencyMax,
                    HasParking, HasElevator, HasWc, HasWifi, CreatedBy, UpdatedBy)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                returning MetroStationSnapshotId
                """, Integer.class,
                lineId, station.slug(), station.name(), station.sortOrder(), station.address(),
                station.latitude(), station.longitude(), station.publishedDistanceM(), station.stationType(),
                station.status(), timeOrNull(station.hoursStart()), timeOrNull(station.hoursEnd()),
                station.frequencyText(), station.frequencyMin(), station.frequencyMax(),
                station.parking(), station.elevator(), station.wc(), station.wifi(), ACTOR, ACTOR);
    }

    private void insertMetroDepartures(Integer stationId, List<MetroDeparture> rows) {
        jdbcTemplate.batchUpdate("""
                insert into tblMetroStationDeparture (
                    MetroStationSnapshotId, DayType, DirectionCode, DepartTime, ArriveTime, DwellSeconds,
                    OriginName, DestName, SortOrder, CreatedBy, UpdatedBy)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement statement, int index) throws java.sql.SQLException {
                MetroDeparture row = rows.get(index);
                statement.setInt(1, stationId);
                statement.setString(2, row.dayType());
                statement.setString(3, row.direction());
                statement.setTime(4, time(row.departTime()));
                Time arrive = timeOrNull(row.arriveTime());
                if (arrive == null) {
                    statement.setNull(5, Types.TIME);
                } else {
                    statement.setTime(5, arrive);
                }
                if (row.dwellSeconds() == null) {
                    statement.setNull(6, Types.INTEGER);
                } else {
                    statement.setInt(6, row.dwellSeconds());
                }
                statement.setString(7, row.origin());
                statement.setString(8, row.dest());
                statement.setInt(9, row.sortOrder() == null ? index + 1 : row.sortOrder());
                statement.setObject(10, ACTOR);
                statement.setObject(11, ACTOR);
            }

            @Override
            public int getBatchSize() {
                return rows.size();
            }
        });
    }

    private <T> T read(String path, Class<T> type) throws Exception {
        try (InputStream input = new ClassPathResource(path).getInputStream()) {
            return objectMapper.readValue(input, type);
        }
    }

    private static Time time(String value) {
        return Time.valueOf(LocalTime.parse(value));
    }

    private static Time timeOrNull(String value) {
        return value == null || value.isBlank() ? null : time(value);
    }

    public record TransercoSeed(
            String noticeCode, String noticeNumber, String operatorName, String title, String sourceUrl,
            LocalDate publishedOn, LocalDate effectiveFrom, List<TransercoRoute> routes) {
    }

    public record TransercoRoute(
            String routeCode, String routeName, String terminalAName, String terminalBName, String headwayMinutes,
            String terminalAFirst, String terminalALast, String terminalBFirst, String terminalBLast,
            Integer tripsPerDay, Integer vehicleCount, List<TransercoDeparture> departures) {
    }

    public record TransercoDeparture(String direction, Integer vehicleNo, String departTime, Integer sortOrder) {
    }

    public record TerminalPlaceSeed(String source, List<TerminalPlace> places) {
    }

    public record TerminalPlace(
            String routeCode, BigDecimal terminalALatitude, BigDecimal terminalALongitude,
            BigDecimal terminalBLatitude, BigDecimal terminalBLongitude) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RouteStopSeed(String source, List<RouteStops> routes) {
    }

    public record RouteStops(String routeCode, List<RouteStopDirection> directions) {
    }

    public record RouteStopDirection(String direction, List<RouteStop> stops) {
    }

    public record RouteStop(Integer sortOrder, String stopName, BigDecimal latitude, BigDecimal longitude) {
    }

    public record MetroSeed(String sourceUrl, LocalDate fetchedOn, List<MetroLine> lines) {
    }

    public record MetroLine(
            String code, String name, String status, String operatingHoursText, List<MetroStation> stations) {
    }

    public record MetroStation(
            String slug, String name, Integer sortOrder, String address, BigDecimal latitude, BigDecimal longitude,
            Integer publishedDistanceM, String stationType, String status, String hoursStart, String hoursEnd,
            String frequencyText, Integer frequencyMin, Integer frequencyMax, Boolean parking, Boolean elevator,
            Boolean wc, Boolean wifi, List<MetroDeparture> departures) {
    }

    public record MetroDeparture(
            String dayType, String direction, String departTime, String arriveTime, Integer dwellSeconds,
            String origin, String dest, Integer sortOrder) {
    }
}
