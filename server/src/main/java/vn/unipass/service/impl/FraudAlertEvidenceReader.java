package vn.unipass.service.impl;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.unipass.dto.response.fraud.FraudAlertDetailResponse.EvidenceRide;
import vn.unipass.dto.response.fraud.FraudAlertDetailResponse.EvidenceTap;

/**
 * Reads the rides and taps a staff member needs on the fraud-alert detail screen: route, two stops with coordinates, and the
 * card's taps in the 24 hours before the alert. It does not score and it does not write. Source: de-xuat-ai-unipass-guard.md §8;
 * uni-97-huong-dan-cong-thuc-den-train.md §2, §9; docs/database/07-afc-events-rides.md §4.2, §4.3.
 */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudAlertEvidenceReader {

    private static final int TAP_LIMIT = 40;

    JdbcTemplate jdbcTemplate;

    // Evidence rides of one alert, oldest boarding first, with the route and the two stops.
    public List<EvidenceRide> rides(UUID alertId) {
        return jdbcTemplate.query(
                "select far.RideId, far.RideBusinessDate, far.RoleInAlert, r.ModeId, r.BoardedAt, r.AlightedAt, r.DistanceM, "
                        + "rt.RouteCode, rt.RouteName, "
                        + "os.StopCode as OriginCode, os.StopName as OriginName, os.Latitude as OriginLat, os.Longitude as OriginLng, "
                        + "ds.StopCode as DestCode, ds.StopName as DestName, ds.Latitude as DestLat, ds.Longitude as DestLng "
                        + "from tblFraudAlertRide far "
                        + "join tblRide r on r.RideId = far.RideId and r.BusinessDate = far.RideBusinessDate "
                        + "join tblRoute rt on rt.RouteId = r.RouteId "
                        + "left join tblStop os on os.StopId = r.OriginStopId "
                        + "left join tblStop ds on ds.StopId = r.DestinationStopId "
                        + "where far.FraudAlertId = ? order by r.BoardedAt",
                (rs, n) -> new EvidenceRide(rs.getLong("RideId"), rs.getObject("RideBusinessDate", java.time.LocalDate.class),
                        rs.getString("RoleInAlert"), rs.getString("RouteCode"), rs.getString("RouteName"), shortOrNull(rs, "ModeId"),
                        rs.getObject("BoardedAt", OffsetDateTime.class), rs.getObject("AlightedAt", OffsetDateTime.class),
                        intOrNull(rs, "DistanceM"), rs.getString("OriginCode"), rs.getString("OriginName"), coord(rs, "OriginLat"),
                        coord(rs, "OriginLng"), rs.getString("DestCode"), rs.getString("DestName"), coord(rs, "DestLat"),
                        coord(rs, "DestLng")),
                alertId);
    }

    // Allowed taps and refused attempts of the card in the 24 hours ending at the alert, oldest first.
    public List<EvidenceTap> taps(UUID fareMediumId, OffsetDateTime createdAt) {
        if (fareMediumId == null || createdAt == null) {
            return List.of();
        }
        OffsetDateTime from = createdAt.minusHours(24);
        List<EvidenceTap> taps = new ArrayList<>();
        taps.addAll(allowTaps(fareMediumId, from, createdAt));
        taps.addAll(refusedTaps(fareMediumId, from, createdAt));
        taps.sort(Comparator.comparing(EvidenceTap::at));
        return taps;
    }

    public String organizationName(Integer organizationId) {
        if (organizationId == null) {
            return null;
        }
        List<String> names = jdbcTemplate.query("select OrganizationName from tblOrganization where OrganizationId = ?",
                (rs, n) -> rs.getString(1), organizationId);
        return names.isEmpty() ? null : names.get(0);
    }

    public String mediumType(UUID fareMediumId) {
        if (fareMediumId == null) {
            return null;
        }
        List<String> types = jdbcTemplate.query("select MediumType from tblFareMedium where FareMediumId = ?",
                (rs, n) -> rs.getString(1), fareMediumId);
        return types.isEmpty() ? null : types.get(0);
    }

    private List<EvidenceTap> allowTaps(UUID card, OffsetDateTime from, OffsetDateTime to) {
        return jdbcTemplate.query(
                "select t.TappedAt, t.TapType, t.ResultCode, t.DeviceId, s.StopCode, s.StopName, s.Latitude, s.Longitude, "
                        + "rt.RouteCode, rt.ModeId "
                        + "from tblTapEvent t "
                        + "left join tblStop s on s.StopId = t.StopId "
                        + "left join tblRouteVariant rv on rv.RouteVariantId = t.RouteVariantId "
                        + "left join tblRoute rt on rt.RouteId = rv.RouteId "
                        + "where t.FareMediumId = ? and t.TappedAt >= ? and t.TappedAt <= ? "
                        + "order by t.TappedAt limit " + TAP_LIMIT,
                (rs, n) -> tap(rs, "ALLOW"), card, from, to);
    }

    private List<EvidenceTap> refusedTaps(UUID card, OffsetDateTime from, OffsetDateTime to) {
        return jdbcTemplate.query(
                "select a.AttemptedAt as TappedAt, a.TapType, a.ResultCode, a.DeviceId, s.StopCode, s.StopName, s.Latitude, "
                        + "s.Longitude, rt.RouteCode, rt.ModeId "
                        + "from tblTapAttempt a "
                        + "left join tblStop s on s.StopId = a.StopId "
                        + "left join tblRoute rt on rt.RouteId = a.RouteId "
                        + "where a.FareMediumId = ? and a.AttemptedAt >= ? and a.AttemptedAt <= ? "
                        + "order by a.AttemptedAt limit " + TAP_LIMIT,
                (rs, n) -> tap(rs, "REFUSED"), card, from, to);
    }

    private static EvidenceTap tap(ResultSet rs, String kind) throws SQLException {
        return new EvidenceTap(rs.getObject("TappedAt", OffsetDateTime.class), kind, rs.getString("TapType"), rs.getString("ResultCode"),
                intOrNull(rs, "DeviceId"), rs.getString("StopCode"), rs.getString("StopName"), coord(rs, "Latitude"), coord(rs, "Longitude"),
                rs.getString("RouteCode"), shortOrNull(rs, "ModeId"));
    }

    private static Integer intOrNull(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private static Short shortOrNull(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : (short) value;
    }

    private static Double coord(ResultSet rs, String column) throws SQLException {
        BigDecimal value = rs.getBigDecimal(column);
        return value == null ? null : value.doubleValue();
    }
}
