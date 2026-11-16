package vn.unipass.repository;

import java.sql.Array;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.domain.clearing.SingleRideUsage;
import vn.unipass.domain.ride.RideHistoryFilter;
import vn.unipass.domain.ride.RidePlace;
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

    // Which rides make up a SINGLE_RIDE line: wallet or prepaid, electronic, finished, charged, fare above 0. Shared by the fare
    // sum and the usage sum so kilometres and money always cover the same rides. Source: UNI-84 SPECS B2; 08 §6 step 2.
    private static final String SINGLE_RIDE_FILTER = "and CoverageType in ('STORED_VALUE', 'SINGLE_TICKET') "
            + "and PaymentClass = 'ELECTRONIC' "
            + "and Status in ('COMPLETED', 'EXIT_INFERRED') "
            + "and FareStatus = 'CHARGED' "
            + "and FareAmountVnd is not null and FareAmountVnd > 0 ";

    // How many rider names a single-ride line carries; the rest is only counted. Source: UNI-84 SPECS B9, Q11.
    private static final int MAX_NAMED_PASSENGERS = 3;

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

    public void completeRide(long rideId, LocalDate businessDate, Integer routeVariantId, long tapOutId, LocalDate tapOutBusinessDate,
            Integer destinationStopId, OffsetDateTime alightedAt, int distanceM, String distanceSource,
            Long releasedAmountVnd, Long fareAmountVnd, Long fareWeightMilli, RideStatus status, RideFareStatus fareStatus) {
        jdbcTemplate.update(
                "update tblRide set RouteVariantId = coalesce(?, RouteVariantId), TapOutId = ?, TapOutBusinessDate = ?, DestinationStopId = ?, AlightedAt = ?, "
                        + "DistanceM = ?, DistanceSource = ?, ReleasedAmountVnd = ?, FareAmountVnd = ?, FareWeightMilli = ?, "
                        + "Status = ?, FareStatus = ?, MatchedAt = now(), ChargedAt = case when ? = 'CHARGED' then now() else ChargedAt end "
                        + "where RideId = ? and BusinessDate = ?",
                routeVariantId, tapOutId, tapOutBusinessDate, destinationStopId, alightedAt, distanceM, distanceSource, releasedAmountVnd,
                fareAmountVnd, fareWeightMilli, status.name(), fareStatus.name(), fareStatus.name(), rideId, businessDate);
    }

    /**
     * Closes an OPEN ride when the passenger boards again without tap-out: charge through end of route, no release.
     * Source: docs/database/07-afc-events-rides.md §6 (missed alight / EXIT_INFERRED).
     */
    public void closeAsExitInferred(long rideId, LocalDate businessDate, Integer destinationStopId,
            OffsetDateTime alightedAt, int distanceM, Long fareAmountVnd, Long fareWeightMilli, RideFareStatus fareStatus) {
        jdbcTemplate.update(
                "update tblRide set DestinationStopId = ?, AlightedAt = ?, DistanceM = ?, DistanceSource = 'TERMINAL_DEFAULT', "
                        + "ExitInferred = true, ReleasedAmountVnd = 0, FareAmountVnd = ?, FareWeightMilli = ?, "
                        + "Status = 'EXIT_INFERRED', FareStatus = ?, MatchedAt = now(), "
                        + "ChargedAt = case when ? = 'CHARGED' then now() else ChargedAt end "
                        + "where RideId = ? and BusinessDate = ? and Status = 'OPEN'",
                destinationStopId, alightedAt, distanceM, fareAmountVnd, fareWeightMilli, fareStatus.name(),
                fareStatus.name(), rideId, businessDate);
    }

    public void updateAfterTapIn(long rideId, LocalDate businessDate, Long heldAmountVnd, Integer fareRuleId,
            RideFareStatus fareStatus, Long fareAmountVnd, Long fareWeightMilli) {
        jdbcTemplate.update(
                "update tblRide set HeldAmountVnd = ?, FareRuleId = ?, FareStatus = ?, FareAmountVnd = ?, FareWeightMilli = ? "
                        + "where RideId = ? and BusinessDate = ?",
                heldAmountVnd, fareRuleId, fareStatus.name(), fareAmountVnd, fareWeightMilli, rideId, businessDate);
    }

    /** Stores the trip a new ride belongs to (bus shift or metro departure); null when no schedule applies. Source: UNI-90 Q1. */
    public void updateTripKey(long rideId, LocalDate businessDate, String tripKey) {
        jdbcTemplate.update("update tblRide set TripKey = ? where RideId = ? and BusinessDate = ?", tripKey, rideId, businessDate);
    }

    /** The trip key of a ride, empty when the ride has none. Source: UNI-90 Q1, Q24. */
    public Optional<String> findTripKey(long rideId, LocalDate businessDate) {
        return jdbcTemplate.query("select TripKey from tblRide where RideId = ? and BusinessDate = ?",
                (rs, rowNum) -> rs.getString("TripKey"), rideId, businessDate).stream().filter(Objects::nonNull).findFirst();
    }

    /**
     * A wallet bus ride that turned out to lie entirely inside Ring 1 becomes a waived free ride: the hold stays on the row as the
     * record of what was held and given back. Source: UNI-90 O1 (a); NQ 68/2026 Điều 8 khoản 1.
     */
    public void markRing1Waived(long rideId, LocalDate businessDate) {
        jdbcTemplate.update("update tblRide set CoverageType = 'FREE_ENTITLEMENT', PaymentClass = null "
                + "where RideId = ? and BusinessDate = ?", rideId, businessDate);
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

    /** Latest closed ride for ALIGHT idempotent replay (no second tap-out row). */
    public Optional<RideRecord> findLatestClosedByFareMedium(UUID fareMediumId) {
        return jdbcTemplate.query(
                "select " + SELECT_COLS + " from tblRide where FareMediumId = ? "
                        + "and Status in ('COMPLETED', 'EXIT_INFERRED') order by coalesce(AlightedAt, BoardedAt) desc, RideId desc limit 1",
                MAPPER, fareMediumId).stream().findFirst();
    }

    // Route and stop names for every ride of one account, so a wallet line can name the trip without a second fare.
    public List<RidePlace> findPlacesByAccount(UUID transitAccountId) {
        return jdbcTemplate.query(
                "select r.RideId, r.BusinessDate, r.Status, rt.RouteName, "
                        + "bs.StopName as BoardingStopName, ds.StopName as AlightingStopName "
                        + "from tblRide r "
                        + "join tblRoute rt on rt.RouteId = r.RouteId "
                        + "left join tblStop bs on bs.StopId = r.OriginStopId "
                        + "left join tblStop ds on ds.StopId = r.DestinationStopId "
                        + "where r.TransitAccountId = ?",
                (rs, rowNum) -> new RidePlace(
                        rs.getLong("RideId"),
                        rs.getObject("BusinessDate", LocalDate.class),
                        RideStatus.valueOf(rs.getString("Status")),
                        rs.getString("RouteName"),
                        rs.getString("BoardingStopName"),
                        rs.getString("AlightingStopName")),
                transitAccountId);
    }

    public Optional<RideRecord> findById(long rideId, LocalDate businessDate) {
        return jdbcTemplate.query(
                "select " + SELECT_COLS + " from tblRide where RideId = ? and BusinessDate = ?",
                MAPPER, rideId, businessDate).stream().findFirst();
    }

    public List<RouteUsage> aggregateByTicket(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        return jdbcTemplate.query(
                "select RouteId, OrganizationId, ModeId, count(*) as boardings, coalesce(sum(DistanceM), 0) as total_m "
                        + "from tblRide where PassengerTicketId = ? and CoverageType = 'TIME_PASS' and Status = 'COMPLETED' "
                        + "and BusinessDate between ? and ? group by RouteId, OrganizationId, ModeId",
                (rs, rowNum) -> new RouteUsage(
                        rs.getInt("RouteId"),
                        rs.getInt("OrganizationId"),
                        modeOf(rs.getShort("ModeId")),
                        rs.getInt("boardings"),
                        rs.getLong("total_m")),
                passengerTicketId, windowStart, windowEnd);
    }

    /** Total rides of an account that match the filter, for the "my ride history" page (UNI-75 Q7, UNI-80 Q8). */
    public long countByAccount(UUID transitAccountId, RideHistoryFilter filter) {
        List<Object> args = new ArrayList<>();
        String where = historyWhere(transitAccountId, filter, args);
        Long count = jdbcTemplate.queryForObject("select count(*) from tblRide where " + where, Long.class, args.toArray());
        return count == null ? 0 : count;
    }

    /** One page of an account's own rides that match the filter, newest boarding first (UNI-75 Q7, UNI-80 Q8). */
    public List<RideRecord> findByAccount(UUID transitAccountId, RideHistoryFilter filter, int limit, int offset) {
        List<Object> args = new ArrayList<>();
        String where = historyWhere(transitAccountId, filter, args);
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(
                "select " + SELECT_COLS + " from tblRide where " + where + " order by BoardedAt desc, RideId desc limit ? offset ?",
                MAPPER, args.toArray());
    }

    // Builds the where clause from the filters given. A text match uses subqueries, so no joined column is ambiguous.
    // The % and _ typed by the rider are escaped, so they match themselves and never act as a wildcard.
    private static String historyWhere(UUID transitAccountId, RideHistoryFilter filter, List<Object> args) {
        StringBuilder where = new StringBuilder("TransitAccountId = ?");
        args.add(transitAccountId);
        if (filter.from() != null) {
            where.append(" and BoardedAt >= ?");
            args.add(filter.from());
        }
        if (filter.to() != null) {
            where.append(" and BoardedAt <= ?");
            args.add(filter.to());
        }
        if (filter.mode() == TransportMode.METRO) {
            where.append(" and ModeId = 2");
        } else if (filter.mode() != null) {
            where.append(" and ModeId <> 2");
        }
        if (filter.routeId() != null) {
            where.append(" and RouteId = ?");
            args.add(filter.routeId());
        }
        if (filter.query() != null && !filter.query().isBlank()) {
            String like = "%" + filter.query().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            where.append(" and (RouteId in (select RouteId from tblRoute where RouteCode ilike ? escape '\\' or RouteName ilike ? escape '\\')")
                    .append(" or OriginStopId in (select StopId from tblStop where StopName ilike ? escape '\\')")
                    .append(" or DestinationStopId in (select StopId from tblStop where StopName ilike ? escape '\\'))");
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
        }
        return where.toString();
    }

    /**
     * Wallet and prepaid single-ticket fares of the period, one row per organization, route and business date.
     * Source: RideQuery javadoc; docs/database/07-afc-events-rides.md §4.3; 08-revenue-clearing.md §6 step 2, Q83.
     */
    public List<SingleRideFare> aggregateSingleRideFares(LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                "select OrganizationId, RouteId, BusinessDate, coalesce(sum(FareAmountVnd), 0) as fare_vnd, "
                        + "coalesce(array_agg(RideId order by RideId), '{}'::bigint[]) as ride_ids "
                        + "from tblRide where BusinessDate between ? and ? "
                        + SINGLE_RIDE_FILTER
                        + "group by OrganizationId, RouteId, BusinessDate "
                        + "order by BusinessDate, OrganizationId, RouteId",
                (rs, rowNum) -> new SingleRideFare(
                        rs.getInt("OrganizationId"),
                        rs.getInt("RouteId"),
                        rs.getObject("BusinessDate", LocalDate.class),
                        rs.getLong("fare_vnd"),
                        rideIdsOf(rs.getArray("ride_ids"))),
                from, to);
    }

    /**
     * Rides, metres and route of the rides behind each single-ride line, one row per organization, route and business date;
     * the same rides as {@link #aggregateSingleRideFares} (one shared filter), for the kilometres of a line.
     * Source: UNI-84 SPECS B2, B6, Q3, Q5, Q9; 08-revenue-clearing.md §6 step 2, Q83.
     */
    public List<SingleRideUsage> aggregateSingleRideUsages(LocalDate from, LocalDate to) {
        Map<String, NamedPassengers> named = namedPassengersOfSingleRides(from, to);
        return jdbcTemplate.query(
                "select u.OrganizationId, u.RouteId, u.BusinessDate, u.rides_count, u.distance_m, u.guest_rides, "
                        + "r.RouteCode, r.RouteName "
                        + "from (select OrganizationId, RouteId, BusinessDate, count(*) as rides_count, "
                        + "sum(DistanceM) as distance_m, count(*) filter (where PassengerId is null) as guest_rides "
                        + "from tblRide where BusinessDate between ? and ? "
                        + SINGLE_RIDE_FILTER
                        + "group by OrganizationId, RouteId, BusinessDate) u "
                        + "left join tblRoute r on r.RouteId = u.RouteId "
                        + "order by u.BusinessDate, u.OrganizationId, u.RouteId",
                (rs, rowNum) -> {
                    int organizationId = rs.getInt("OrganizationId");
                    int routeId = rs.getInt("RouteId");
                    LocalDate day = rs.getObject("BusinessDate", LocalDate.class);
                    NamedPassengers riders = named.getOrDefault(groupKey(organizationId, routeId, day), NamedPassengers.NONE);
                    int guestEntry = rs.getInt("guest_rides") > 0 ? 1 : 0;
                    return new SingleRideUsage(
                            organizationId,
                            routeId,
                            day,
                            rs.getInt("rides_count"),
                            (Long) rs.getObject("distance_m"),
                            rs.getString("RouteCode"),
                            rs.getString("RouteName"),
                            riders.names(),
                            riders.count() + guestEntry);
                },
                from, to);
    }

    // The first three riders (one entry per person, in the order of their first ride) and the number of riders of each group, over
    // the same rides as the fare sum. Source: UNI-84 SPECS B9, B10, Q11, Q12, Q14.
    private Map<String, NamedPassengers> namedPassengersOfSingleRides(LocalDate from, LocalDate to) {
        Map<String, List<String>> names = new HashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        jdbcTemplate.query(
                "select g.OrganizationId, g.RouteId, g.BusinessDate, g.FullName, g.named_count "
                        + "from (select d.OrganizationId, d.RouteId, d.BusinessDate, p.FullName, "
                        + "row_number() over (partition by d.OrganizationId, d.RouteId, d.BusinessDate order by d.first_ride_id) as rn, "
                        + "count(*) over (partition by d.OrganizationId, d.RouteId, d.BusinessDate) as named_count "
                        + "from (select OrganizationId, RouteId, BusinessDate, PassengerId, min(RideId) as first_ride_id "
                        + "from tblRide where BusinessDate between ? and ? "
                        + SINGLE_RIDE_FILTER
                        + "and PassengerId is not null "
                        + "group by OrganizationId, RouteId, BusinessDate, PassengerId) d "
                        + "join tblPassenger p on p.PassengerId = d.PassengerId) g "
                        + "where g.rn <= " + MAX_NAMED_PASSENGERS + " "
                        + "order by g.OrganizationId, g.RouteId, g.BusinessDate, g.rn",
                rs -> {
                    String key = groupKey(rs.getInt("OrganizationId"), rs.getInt("RouteId"), rs.getObject("BusinessDate", LocalDate.class));
                    names.computeIfAbsent(key, k -> new ArrayList<>()).add(rs.getString("FullName"));
                    counts.put(key, rs.getInt("named_count"));
                },
                from, to);
        Map<String, NamedPassengers> result = new HashMap<>();
        names.forEach((key, list) -> result.put(key, new NamedPassengers(list, counts.get(key))));
        return result;
    }

    private static String groupKey(int organizationId, int routeId, LocalDate businessDate) {
        return organizationId + "|" + routeId + "|" + businessDate;
    }

    /** Rider names of one group (at most {@link #MAX_NAMED_PASSENGERS}) and how many riders the group has in all. */
    private record NamedPassengers(List<String> names, int count) {
        static final NamedPassengers NONE = new NamedPassengers(List.of(), 0);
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

    private static List<Long> rideIdsOf(Array sqlArray) {
        if (sqlArray == null) {
            return List.of();
        }
        try {
            Object raw = sqlArray.getArray();
            if (raw instanceof long[] primitives) {
                return Arrays.stream(primitives).boxed().toList();
            }
            if (raw instanceof Long[] longs) {
                return List.of(longs);
            }
            if (raw instanceof Number[] numbers) {
                return Arrays.stream(numbers).map(Number::longValue).toList();
            }
            return List.of();
        } catch (java.sql.SQLException exception) {
            throw new IllegalStateException("tblRide ride id array could not be read", exception);
        }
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
