package vn.unipass.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.ride.TapRecord;
import vn.unipass.enums.TapResultCode;
import vn.unipass.enums.TapType;

/** Append-only tblTapEvent access. Source: docs/database/07-afc-events-rides.md §4.2; UNI-100. */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TapEventJdbcRepository {

    JdbcTemplate jdbcTemplate;

    public long insert(LocalDate businessDate, int deviceId, long deviceSeq, OffsetDateTime tappedAt, OffsetDateTime receivedAt,
            boolean offline, TapType tapType, UUID fareMediumId, UUID transitAccountId, UUID presentedTicketId,
            Integer stopId, Integer routeVariantId, TapResultCode resultCode, String denyReason) {
        return insert(businessDate, deviceId, deviceSeq, tappedAt, receivedAt, offline, tapType, fareMediumId, transitAccountId,
                presentedTicketId, stopId, routeVariantId, resultCode, denyReason, null, null, false);
    }

    /** Same insert with the vehicle, the trip key and the repeat flag of a tap-in repeated inside one trip (UNI-90 Q3, Q4). */
    public long insert(LocalDate businessDate, int deviceId, long deviceSeq, OffsetDateTime tappedAt, OffsetDateTime receivedAt,
            boolean offline, TapType tapType, UUID fareMediumId, UUID transitAccountId, UUID presentedTicketId,
            Integer stopId, Integer routeVariantId, TapResultCode resultCode, String denyReason, Integer vehicleId, String tripKey,
            boolean repeat) {
        return jdbcTemplate.queryForObject(
                "insert into tblTapEvent (BusinessDate, DeviceId, DeviceSeq, TappedAt, ReceivedAt, IsOffline, TapType, "
                        + "FareMediumId, TransitAccountId, PresentedTicketId, StopId, RouteVariantId, ResultCode, DenyReason, "
                        + "VehicleId, TripKey, IsRepeat) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) returning TapEventId",
                Long.class, businessDate, deviceId, deviceSeq, tappedAt, receivedAt, offline, tapType.name(), fareMediumId,
                transitAccountId, presentedTicketId, stopId, routeVariantId, resultCode.name(), denyReason, vehicleId, tripKey,
                repeat);
    }

    public Optional<TapRecord> findByDeviceAndSeq(int deviceId, long deviceSeq, LocalDate businessDate) {
        return jdbcTemplate.query(
                "select TapEventId, BusinessDate, DeviceId, DeviceSeq, TappedAt, ReceivedAt, IsOffline, TapType, "
                        + "FareMediumId, TransitAccountId, PresentedTicketId, StopId, RouteVariantId, ResultCode, DenyReason "
                        + "from tblTapEvent where DeviceId = ? and DeviceSeq = ? and BusinessDate = ?",
                MAPPER, deviceId, deviceSeq, businessDate).stream().findFirst();
    }

    public Optional<TapRecord> findLastAllowByMedium(UUID fareMediumId) {
        List<TapRecord> rows = jdbcTemplate.query(
                "select TapEventId, BusinessDate, DeviceId, DeviceSeq, TappedAt, ReceivedAt, IsOffline, TapType, "
                        + "FareMediumId, TransitAccountId, PresentedTicketId, StopId, RouteVariantId, ResultCode, DenyReason "
                        + "from tblTapEvent where FareMediumId = ? and ResultCode = 'ALLOW' order by TappedAt desc limit 1",
                MAPPER, fareMediumId);
        return rows.stream().findFirst();
    }

    private static final RowMapper<TapRecord> MAPPER = (rs, rowNum) -> new TapRecord(
            rs.getLong("TapEventId"),
            rs.getObject("BusinessDate", LocalDate.class),
            rs.getInt("DeviceId"),
            rs.getLong("DeviceSeq"),
            rs.getObject("TappedAt", OffsetDateTime.class),
            rs.getObject("ReceivedAt", OffsetDateTime.class),
            rs.getBoolean("IsOffline"),
            TapType.valueOf(rs.getString("TapType")),
            (UUID) rs.getObject("FareMediumId"),
            (UUID) rs.getObject("TransitAccountId"),
            (UUID) rs.getObject("PresentedTicketId"),
            (Integer) rs.getObject("StopId"),
            (Integer) rs.getObject("RouteVariantId"),
            TapResultCode.valueOf(rs.getString("ResultCode")),
            rs.getString("DenyReason"));
}
