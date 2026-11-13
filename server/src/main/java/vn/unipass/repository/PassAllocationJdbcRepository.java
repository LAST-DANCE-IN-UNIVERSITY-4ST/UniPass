package vn.unipass.repository;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.clearing.PassAllocationRouteLine;
import vn.unipass.domain.clearing.PassAllocationWindow;
import vn.unipass.dto.response.clearing.StatementRouteItemResponse;
import vn.unipass.enums.AllocationBucket;
import vn.unipass.service.calculator.EvidenceValidator;

/**
 * SQL of the temporary PassAllocation on tblPassAllocation and tblPassAllocationLine, the tables of module Thu. No JPA
 * entity is made for them, so the tables stay Tuấn Anh's; he deletes this class with TemporaryPassAllocation when the real
 * interface ships. Runs in the caller's transaction. Source: V11; docs/database/08-revenue-clearing.md §4.3, §4.4;
 * srs-08 Q81; UNI-66 Q1, Q2.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassAllocationJdbcRepository {

    // Free and CALCULATED, or already taken by this run (a recalculation), with WindowEnd in the period (Q1 (a)).
    private static final String TAKEABLE = "((a.Status = 'CALCULATED' and a.SettlementRunId is null) "
            + "or (a.Status = 'INCLUDED_IN_SETTLEMENT' and a.SettlementRunId = ?))";

    JdbcTemplate jdbcTemplate;

    // Reads the windows the run may take with their route lines in one query; a window without lines comes back empty.
    public List<PassAllocationWindow> findWindowsForRun(UUID settlementRunId, LocalDate periodStart, LocalDate periodEnd) {
        Map<UUID, WindowRows> windows = new LinkedHashMap<>();
        jdbcTemplate.query("select a.PassAllocationId, a.AllocationBucket, l.RouteId, l.OrganizationId, l.ModeId, "
                        + "l.BoardingsCount, l.TotalDistanceM, l.AllocatedAmountVnd "
                        + "from tblPassAllocation a left join tblPassAllocationLine l on l.PassAllocationId = a.PassAllocationId "
                        + "where a.WindowEnd between ? and ? and " + TAKEABLE + " "
                        + "order by a.WindowEnd, a.PassAllocationId, l.PassAllocationLineId",
                rs -> {
                    UUID id = rs.getObject("PassAllocationId", UUID.class);
                    AllocationBucket bucket = AllocationBucket.valueOf(rs.getString("AllocationBucket"));
                    WindowRows window = windows.computeIfAbsent(id, key -> new WindowRows(bucket, new ArrayList<>()));
                    if (rs.getObject("RouteId") != null) {
                        window.lines().add(new PassAllocationRouteLine(rs.getInt("RouteId"), rs.getInt("OrganizationId"),
                                rs.getShort("ModeId"), rs.getInt("BoardingsCount"), rs.getLong("TotalDistanceM"),
                                rs.getLong("AllocatedAmountVnd")));
                    }
                },
                periodStart, periodEnd, settlementRunId);
        return windows.entrySet().stream()
                .map(entry -> new PassAllocationWindow(entry.getKey(), entry.getValue().bucket(), entry.getValue().lines()))
                .toList();
    }

    // Marks the windows taken by the run and returns how many rows changed; a window no longer takeable is not touched.
    public int markIncluded(UUID settlementRunId, Collection<UUID> passAllocationIds, UUID updatedBy, OffsetDateTime now) {
        return jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("update tblPassAllocation a "
                    + "set Status = 'INCLUDED_IN_SETTLEMENT', SettlementRunId = ?, UpdatedAt = ?, UpdatedBy = ?, RowVersion = RowVersion + 1 "
                    + "where a.PassAllocationId = any(?) and " + TAKEABLE);
            Array ids = connection.createArrayOf("uuid", passAllocationIds.toArray());
            statement.setObject(1, settlementRunId);
            statement.setObject(2, now);
            statement.setObject(3, updatedBy);
            statement.setArray(4, ids);
            statement.setObject(5, settlementRunId);
            return statement;
        });
    }

    // Puts the windows taken by a voided run back to CALCULATED with no run and returns how many rows changed (UNI-88 Q8).
    public int releaseFromRun(UUID settlementRunId, UUID updatedBy, OffsetDateTime now) {
        return jdbcTemplate.update("update tblPassAllocation set Status = 'CALCULATED', SettlementRunId = null, "
                        + "UpdatedAt = ?, UpdatedBy = ?, RowVersion = RowVersion + 1 "
                        + "where SettlementRunId = ? and Status = 'INCLUDED_IN_SETTLEMENT'",
                now, updatedBy, settlementRunId);
    }

    // Route breakdown of the allocations taken by the run for a given organization (srs-08 UP-CLR-19, Q18; 08 §4.10 dòng 372).
    public List<StatementRouteItemResponse> findRouteBreakdownForRunAndOrganization(UUID settlementRunId, int organizationId) {
        String sql = "select l.RouteId, r.RouteCode, r.RouteName, l.ModeId, m.ModeName, "
                + "coalesce(sum(l.BoardingsCount), 0) as TotalBoardings, "
                + "coalesce(sum(l.TotalDistanceM), 0) as TotalDistance, "
                + "coalesce(sum(l.AllocatedAmountVnd), 0) as TotalAmount "
                + "from tblPassAllocation a "
                + "join tblPassAllocationLine l on l.PassAllocationId = a.PassAllocationId "
                + "left join tblRoute r on r.RouteId = l.RouteId "
                + "left join tblTransportMode m on m.ModeId = l.ModeId "
                + "where a.SettlementRunId = ? and l.OrganizationId = ? "
                + "group by l.RouteId, r.RouteCode, r.RouteName, l.ModeId, m.ModeName "
                + "order by l.RouteId";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            long distM = rs.getLong("TotalDistance");
            return StatementRouteItemResponse.builder()
                    .routeId(rs.getInt("RouteId"))
                    .routeCode(rs.getString("RouteCode"))
                    .routeName(rs.getString("RouteName"))
                    .modeId(rs.getShort("ModeId"))
                    .modeName(rs.getString("ModeName"))
                    .boardingsCount(rs.getInt("TotalBoardings"))
                    .totalDistanceM(distM)
                    .totalDistanceKm(EvidenceValidator.metresToKm(distM))
                    .amountVnd(rs.getLong("TotalAmount"))
                    .build();
        }, settlementRunId, organizationId);
    }

    public record AllocationTicketDetail(
            UUID passAllocationId,
            Integer routeId,
            String routeCode,
            String routeName,
            String ticketNo,
            String productCode,
            String passengerName,
            Integer boardingsCount,
            Long totalDistanceM,
            Short modeId,
            Integer baseFareVndUsed,
            Integer perKmVndUsed
    ) {}

    // Reads ticket numbers, product codes, passenger names, route codes, usage and unit fare rates for a batch of allocation windows (08 §4.3; UNI-69).
    public Map<String, AllocationTicketDetail> findTicketDetailsForAllocations(Collection<UUID> passAllocationIds) {
        if (passAllocationIds == null || passAllocationIds.isEmpty()) {
            return Map.of();
        }
        Map<String, AllocationTicketDetail> details = new HashMap<>();
        String sql = "select a.PassAllocationId, al.RouteId, r.RouteCode, r.RouteName, al.ModeId, "
                + "t.TicketNo, p.ProductCode, psg.FullName as PassengerName, "
                + "coalesce(al.BoardingsCount, 0) as BoardingsCount, "
                + "coalesce(al.TotalDistanceM, 0) as TotalDistanceM, "
                + "al.BaseFareVndUsed, al.PerKmVndUsed "
                + "from tblPassAllocation a "
                + "left join tblPassengerTicket t on t.PassengerTicketId = a.PassengerTicketId "
                + "left join tblTicketProduct p on p.TicketProductId = t.TicketProductId "
                + "left join tblPassenger psg on psg.PassengerId = t.PassengerId "
                + "left join tblPassAllocationLine al on al.PassAllocationId = a.PassAllocationId "
                + "left join tblRoute r on r.RouteId = al.RouteId "
                + "where a.PassAllocationId = any(?)";
        jdbcTemplate.query(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql);
            Array ids = connection.createArrayOf("uuid", passAllocationIds.toArray());
            ps.setArray(1, ids);
            return ps;
        }, rs -> {
            UUID allocId = rs.getObject("PassAllocationId", UUID.class);
            Integer routeId = rs.getObject("RouteId") != null ? rs.getInt("RouteId") : null;
            String routeCode = rs.getString("RouteCode");
            String routeName = rs.getString("RouteName");
            Short modeId = rs.getObject("ModeId") != null ? rs.getShort("ModeId") : null;
            String ticketNo = rs.getString("TicketNo");
            String productCode = rs.getString("ProductCode");
            String passengerName = rs.getString("PassengerName");
            int boardings = rs.getInt("BoardingsCount");
            long distanceM = rs.getLong("TotalDistanceM");
            Integer baseFareVndUsed = rs.getObject("BaseFareVndUsed") != null ? rs.getInt("BaseFareVndUsed") : null;
            Integer perKmVndUsed = rs.getObject("PerKmVndUsed") != null ? rs.getInt("PerKmVndUsed") : null;

            AllocationTicketDetail detail = new AllocationTicketDetail(
                    allocId, routeId, routeCode, routeName, ticketNo, productCode, passengerName, boardings, distanceM,
                    modeId, baseFareVndUsed, perKmVndUsed);
            details.put(allocId.toString(), detail);
            if (routeId != null) {
                details.put(allocId + "_" + routeId, detail);
            }
        });
        return details;
    }

    private record WindowRows(AllocationBucket bucket, List<PassAllocationRouteLine> lines) {}
}
