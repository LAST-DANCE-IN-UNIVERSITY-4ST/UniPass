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
import vn.unipass.domain.ride.RideRecord;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.enums.CoverageType;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.RideFareStatus;
import vn.unipass.enums.RideStatus;
import vn.unipass.enums.TransportMode;

/** tblRide read/write. Source: docs/database/07-afc-events-rides.md §4.3; UNI-100. */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RideJdbcRepository {

    JdbcTemplate jdbcTemplate;

    private static final String SELECT_COLS = "RideId, BusinessDate, TapInId, TapInBusinessDate, TapOutId, TapOutBusinessDate, "
            + "FareMediumId, TransitAccountId, PassengerId, PassengerTicketId, CoverageType, RouteId, RouteVariantId, "
            + "OrganizationId, ModeId, OriginStopId, DestinationStopId, BoardedAt, AlightedAt, DistanceM, DistanceSource, "
            + "ExitInferred, FareRuleId, BaseFareVnd, PerKmVnd, PaymentClass, HeldAmountVnd, ReleasedAmountVnd, "
            + "FareAmountVnd, FareWeightMilli, Status, FareStatus";

    public long insertOpen(RideRecord draft) {
        return jdbcTemplate.queryForObject(
                "insert into tblRide (BusinessDate, TapInId, TapInBusinessDate, FareMediumId, TransitAccountId, PassengerId, "
                        + "PassengerTicketId, CoverageType, RouteId, RouteVariantId, OrganizationId, ModeId, OriginStopId, "
                        + "BoardedAt, DistanceM, DistanceSource, ExitInferred, FareRuleId, BaseFareVnd, PerKmVnd, PaymentClass, "
                        + "HeldAmountVnd, ReleasedAmountVnd, FareAmountVnd, FareWeightMilli, Status, FareStatus, MatchingVersion) "
                        + "values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1) returning RideId",
                Long.class,
                draft.businessDate(),
                draft.tapInId(),
                draft.tapInBusinessDate(),
                draft.fareMediumId(),
                draft.transitAccountId(),
                draft.passengerId(),
                draft.passengerTicketId(),
                draft.coverageType().name(),
                draft.routeId(),
                draft.routeVariantId(),
                draft.organizationId(),
                draft.modeId(),
                draft.originStopId(),
                draft.boardedAt(),
                draft.distanceM(),
                draft.distanceSource(),
                draft.exitInferred(),
                draft.fareRuleId(),
                draft.baseFareVnd(),
                draft.perKmVnd(),
                draft.paymentClass() == null ? null : draft.paymentClass().name(),
                draft.heldAmountVnd(),
                draft.releasedAmountVnd(),
                draft.fareAmountVnd(),
                draft.fareWeightMilli(),
                draft.status().name(),
                draft.fareStatus().name());
    }

    public void completeRide(long rideId, LocalDate businessDate, long tapOutId, LocalDate tapOutBusinessDate,
            Integer destinationStopId, OffsetDateTime alightedAt, int distanceM, String distanceSource,
            Long releasedAmountVnd, Long fareAmountVnd, Long fareWeightMilli, RideStatus status, RideFareStatus fareStatus) {
        jdbcTemplate.update(
                "update tblRide set TapOutId = ?, TapOutBusinessDate = ?, DestinationStopId = ?, AlightedAt = ?, "
                        + "DistanceM = ?, DistanceSource = ?, ReleasedAmountVnd = ?, FareAmountVnd = ?, FareWeightMilli = ?, "
                        + "Status = ?, FareStatus = ?, MatchedAt = now(), ChargedAt = case when ? = 'CHARGED' then now() else ChargedAt end "
                        + "where RideId = ? and BusinessDate = ?",
                tapOutId, tapOutBusinessDate, destinationStopId, alightedAt, distanceM, distanceSource, releasedAmountVnd,
                fareAmountVnd, fareWeightMilli, status.name(), fareStatus.name(), fareStatus.name(), rideId, businessDate);
    }

    public void updateAfterTapIn(long rideId, LocalDate businessDate, Long heldAmountVnd, Integer fareRuleId,
            RideFareStatus fareStatus, Long fareAmountVnd, Long fareWeightMilli) {
        jdbcTemplate.update(
                "update tblRide set HeldAmountVnd = ?, FareRuleId = ?, FareStatus = ?, FareAmountVnd = ?, FareWeightMilli = ? "
                        + "where RideId = ? and BusinessDate = ?",
                heldAmountVnd, fareRuleId, fareStatus.name(), fareAmountVnd, fareWeightMilli, rideId, businessDate);
    }

    /**
     * Row-lock the fare medium so concurrent tap-in cannot both pass the OPEN check.
     * @return true if the medium row was locked
     */
    public boolean lockFareMedium(UUID fareMediumId) {
        return jdbcTemplate.query(
                "select FareMediumId from tblFareMedium where FareMediumId = ? for update",
                (rs, rowNum) -> (UUID) rs.getObject("FareMediumId"),
                fareMediumId).stream().findFirst().isPresent();
    }

    public Optional<RideRecord> findOpenByFareMedium(UUID fareMediumId) {
        return jdbcTemplate.query(
                "select " + SELECT_COLS + " from tblRide where FareMediumId = ? and Status = 'OPEN' order by RideId desc limit 1",
                MAPPER, fareMediumId).stream().findFirst();
    }

    public Optional<RideRecord> findById(long rideId, LocalDate businessDate) {
        return jdbcTemplate.query(
                "select " + SELECT_COLS + " from tblRide where RideId = ? and BusinessDate = ?",
                MAPPER, rideId, businessDate).stream().findFirst();
    }

    public List<RouteUsage> aggregateByTicket(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        return jdbcTemplate.query(
                "select RouteId, OrganizationId, ModeId, count(*) as boardings, coalesce(sum(DistanceM), 0) as total_m "
                        + "from tblRide where PassengerTicketId = ? and Status = 'COMPLETED' "
                        + "and BusinessDate between ? and ? group by RouteId, OrganizationId, ModeId",
                (rs, rowNum) -> new RouteUsage(
                        rs.getInt("RouteId"),
                        rs.getInt("OrganizationId"),
                        modeOf(rs.getShort("ModeId")),
                        rs.getInt("boardings"),
                        rs.getLong("total_m")),
                passengerTicketId, windowStart, windowEnd);
    }

    /** Total rides of an account, for the "my ride history" page (UNI-75 Q7). */
    public long countByAccount(UUID transitAccountId) {
        Long count = jdbcTemplate.queryForObject("select count(*) from tblRide where TransitAccountId = ?", Long.class, transitAccountId);
        return count == null ? 0 : count;
    }

    /** One page of an account's own rides, newest boarding first (UNI-75 Q7). */
    public List<RideRecord> findByAccount(UUID transitAccountId, int limit, int offset) {
        return jdbcTemplate.query(
                "select " + SELECT_COLS + " from tblRide where TransitAccountId = ? order by BoardedAt desc limit ? offset ?",
                MAPPER, transitAccountId, limit, offset);
    }

    public List<RouteUsage> aggregateByAccount(UUID transitAccountId, LocalDate windowStart, LocalDate windowEnd) {
        return jdbcTemplate.query(
                "select RouteId, OrganizationId, ModeId, count(*) as boardings, coalesce(sum(DistanceM), 0) as total_m "
                        + "from tblRide where TransitAccountId = ? and Status = 'COMPLETED' "
                        + "and BusinessDate between ? and ? group by RouteId, OrganizationId, ModeId",
                (rs, rowNum) -> new RouteUsage(
                        rs.getInt("RouteId"),
                        rs.getInt("OrganizationId"),
                        modeOf(rs.getShort("ModeId")),
                        rs.getInt("boardings"),
                        rs.getLong("total_m")),
                transitAccountId, windowStart, windowEnd);
    }

    private static TransportMode modeOf(short modeId) {
        return modeId == 2 ? TransportMode.METRO : TransportMode.BUS;
    }

    private static final RowMapper<RideRecord> MAPPER = (rs, rowNum) -> {
        String payment = rs.getString("PaymentClass");
        return new RideRecord(
                rs.getLong("RideId"),
                rs.getObject("BusinessDate", LocalDate.class),
                (Long) rs.getObject("TapInId"),
                rs.getObject("TapInBusinessDate", LocalDate.class),
                (Long) rs.getObject("TapOutId"),
                rs.getObject("TapOutBusinessDate", LocalDate.class),
                (UUID) rs.getObject("FareMediumId"),
                (UUID) rs.getObject("TransitAccountId"),
                (UUID) rs.getObject("PassengerId"),
                (UUID) rs.getObject("PassengerTicketId"),
                CoverageType.valueOf(rs.getString("CoverageType")),
                rs.getInt("RouteId"),
                (Integer) rs.getObject("RouteVariantId"),
                rs.getInt("OrganizationId"),
                rs.getShort("ModeId"),
                (Integer) rs.getObject("OriginStopId"),
                (Integer) rs.getObject("DestinationStopId"),
                rs.getObject("BoardedAt", OffsetDateTime.class),
                rs.getObject("AlightedAt", OffsetDateTime.class),
                (Integer) rs.getObject("DistanceM"),
                rs.getString("DistanceSource"),
                rs.getBoolean("ExitInferred"),
                (Integer) rs.getObject("FareRuleId"),
                (Integer) rs.getObject("BaseFareVnd"),
                (Integer) rs.getObject("PerKmVnd"),
                payment == null ? null : PaymentClass.valueOf(payment),
                (Long) rs.getObject("HeldAmountVnd"),
                (Long) rs.getObject("ReleasedAmountVnd"),
                (Long) rs.getObject("FareAmountVnd"),
                (Long) rs.getObject("FareWeightMilli"),
                RideStatus.valueOf(rs.getString("Status")),
                RideFareStatus.valueOf(rs.getString("FareStatus")));
    };
}
