package vn.unipass.repository;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.journey.DatasetStats;
import vn.unipass.domain.journey.JourneyRecordRow;

/**
 * Candidate rows of tblJourneyChoiceRecord through JdbcTemplate: a batch insert (an upload holds up to 20,000 rows), a
 * query-grouped read, a date-range filter and the deletes of one query or of old rows. Queries only, no rule.
 * Source: .vibe/UNI-91 SPECS 1.49, 1.53, 1.58; PLAN 12.1.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JourneyChoiceRecordRepository {

    private static final String SEPARATOR = "|";
    private static final String COLUMNS = "QueryId, SearchedAt, Entitlements, Priority, HasPeriodTicket, WalletLow, CandidateNo, "
            + "DisplayRank, InVehicleMin, WaitMin, WalkMin, Transfers, FareVnd, Probability, ModelCode, ModelVersion, Chosen";
    private static final String RANGE = " and (cast(? as timestamptz) is null or SearchedAt >= ?) "
            + "and (cast(? as timestamptz) is null or SearchedAt < ?)";

    JdbcTemplate jdbcTemplate;

    /** Replaces every row of a query in a dataset with the given rows, so the last click of a query wins (SPECS 1.51). */
    public void replaceQuery(String datasetId, String queryId, List<JourneyRecordRow> rows, UUID actor) {
        jdbcTemplate.update("delete from tblJourneyChoiceRecord where DatasetId = ? and QueryId = ?", datasetId, queryId);
        insertAll(datasetId, rows, actor);
    }

    /** Inserts rows in one batch. */
    public void insertAll(String datasetId, List<JourneyRecordRow> rows, UUID actor) {
        jdbcTemplate.batchUpdate("insert into tblJourneyChoiceRecord (DatasetId, " + COLUMNS + ", CreatedBy, UpdatedBy) values "
                + "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", rows, 1000, (ps, row) -> {
            int i = 1;
            ps.setString(i++, datasetId);
            ps.setString(i++, row.queryId());
            ps.setTimestamp(i++, Timestamp.from(row.searchedAt().toInstant()));
            ps.setString(i++, String.join(SEPARATOR, row.entitlements()));
            ps.setString(i++, row.priority());
            ps.setBoolean(i++, row.hasPeriodTicket());
            ps.setBoolean(i++, row.walletLow());
            ps.setInt(i++, row.candidateNo());
            ps.setObject(i++, row.displayRank());
            ps.setInt(i++, row.inVehicleMin());
            ps.setInt(i++, row.waitMin());
            ps.setInt(i++, row.walkMin());
            ps.setInt(i++, row.transfers());
            ps.setLong(i++, row.fareVnd());
            ps.setObject(i++, row.probability());
            ps.setString(i++, row.modelCode());
            ps.setString(i++, row.modelVersion());
            ps.setBoolean(i++, row.chosen());
            ps.setObject(i++, actor);
            ps.setObject(i, actor);
        });
    }

    /** Queries, rows and queries per entitlement code of a dataset inside an optional time range. */
    public DatasetStats stats(String datasetId, OffsetDateTime from, OffsetDateTime to) {
        Object[] args = rangeArgs(datasetId, from, to);
        int[] counts = jdbcTemplate.queryForObject("select count(distinct QueryId), count(*) from tblJourneyChoiceRecord "
                + "where DatasetId = ?" + RANGE, (rs, n) -> new int[] {rs.getInt(1), rs.getInt(2)}, args);
        Map<String, Integer> perCode = new LinkedHashMap<>();
        jdbcTemplate.query("select code, count(*) from (select unnest(string_to_array(nullif(Entitlements, ''), '|')) as code "
                + "from tblJourneyChoiceRecord where DatasetId = ? and Chosen" + RANGE + ") t group by code order by code",
                rs -> {
                    perCode.put(rs.getString(1), rs.getInt(2));
                }, args);
        return new DatasetStats(counts[0], counts[1], perCode);
    }

    /** Keeps the rows whose QueryId contains the text and whose entitlement codes include the code; null means no limit on that part. */
    private static final String ROW_FILTER = " and (cast(? as text) is null or position(lower(?) in lower(QueryId)) > 0) "
            + "and (cast(? as text) is null or position('|' || ? || '|' in '|' || coalesce(Entitlements, '') || '|') > 0)";

    private static Object[] filterArgs(Object[] base, String queryText, String entitlement, Object... tail) {
        String text = queryText == null || queryText.isBlank() ? null : queryText.trim();
        String code = entitlement == null || entitlement.isBlank() ? null : entitlement.trim();
        Object[] args = Arrays.copyOf(base, base.length + 4 + tail.length);
        args[base.length] = text;
        args[base.length + 1] = text;
        args[base.length + 2] = code;
        args[base.length + 3] = code;
        System.arraycopy(tail, 0, args, base.length + 4, tail.length);
        return args;
    }

    /** One page of candidate rows, newest query first, optionally only queries whose id has the text and whose type is the code. */
    public List<JourneyRecordRow> pageRows(String datasetId, OffsetDateTime from, OffsetDateTime to, String queryText, String entitlement,
                                           int offset, int limit) {
        Object[] args = filterArgs(rangeArgs(datasetId, from, to), queryText, entitlement, limit, offset);
        return jdbcTemplate.query("select " + COLUMNS + " from tblJourneyChoiceRecord where DatasetId = ?" + RANGE + ROW_FILTER
                + " order by SearchedAt desc, QueryId, CandidateNo limit ? offset ?", (rs, n) -> map(rs), args);
    }

    /** How many candidate rows match the same range and filter as pageRows. */
    public int countRows(String datasetId, OffsetDateTime from, OffsetDateTime to, String queryText, String entitlement) {
        Integer count = jdbcTemplate.queryForObject("select count(*) from tblJourneyChoiceRecord where DatasetId = ?" + RANGE + ROW_FILTER,
                Integer.class, filterArgs(rangeArgs(datasetId, from, to), queryText, entitlement));
        return count == null ? 0 : count;
    }

    /** Every candidate row in the range, oldest query first, grouped by query (training and download). */
    public List<JourneyRecordRow> loadRows(String datasetId, OffsetDateTime from, OffsetDateTime to) {
        return jdbcTemplate.query("select " + COLUMNS + " from tblJourneyChoiceRecord where DatasetId = ?" + RANGE
                + " order by SearchedAt, QueryId, CandidateNo", (rs, n) -> map(rs), rangeArgs(datasetId, from, to));
    }

    /** Deletes every row of one query of a dataset; returns the rows removed (SPECS 1.53). */
    public int deleteQuery(String datasetId, String queryId) {
        return jdbcTemplate.update("delete from tblJourneyChoiceRecord where DatasetId = ? and QueryId = ?", datasetId, queryId);
    }

    /** Deletes the rows of a dataset searched before the cut-off; returns the rows removed (SPECS 1.58). */
    public int deleteSearchedBefore(String datasetId, OffsetDateTime cutoff) {
        return jdbcTemplate.update("delete from tblJourneyChoiceRecord where DatasetId = ? and SearchedAt < ?", datasetId,
                Timestamp.from(cutoff.toInstant()));
    }

    private Object[] rangeArgs(String datasetId, OffsetDateTime from, OffsetDateTime to) {
        Timestamp start = from == null ? null : Timestamp.from(from.toInstant());
        Timestamp end = to == null ? null : Timestamp.from(to.toInstant());
        return new Object[] {datasetId, start, start, end, end};
    }

    private JourneyRecordRow map(java.sql.ResultSet rs) throws java.sql.SQLException {
        String entitlements = rs.getString("Entitlements");
        List<String> codes = entitlements == null || entitlements.isEmpty() ? List.of()
                : Arrays.asList(entitlements.split("\\" + SEPARATOR));
        Number rank = (Number) rs.getObject("DisplayRank");
        Number probability = (Number) rs.getObject("Probability");
        return new JourneyRecordRow(rs.getString("QueryId"),
                rs.getTimestamp("SearchedAt").toInstant().atOffset(ZoneOffset.UTC), codes, rs.getString("Priority"),
                rs.getBoolean("HasPeriodTicket"), rs.getBoolean("WalletLow"), rs.getInt("CandidateNo"),
                rank == null ? null : rank.intValue(), rs.getInt("InVehicleMin"), rs.getInt("WaitMin"), rs.getInt("WalkMin"),
                rs.getInt("Transfers"), rs.getLong("FareVnd"), probability == null ? null : probability.doubleValue(),
                rs.getString("ModelCode"), rs.getString("ModelVersion"), rs.getBoolean("Chosen"));
    }

}
