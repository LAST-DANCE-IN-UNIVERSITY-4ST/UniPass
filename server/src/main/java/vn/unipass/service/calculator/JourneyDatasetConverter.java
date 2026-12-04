package vn.unipass.service.calculator;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import vn.unipass.domain.journey.JourneyRecordRow;
import vn.unipass.domain.journey.QueryRecord;

/**
 * Converts between the rows of tblJourneyChoiceRecord, the queries the AI service reads, and the CSV an administrator downloads.
 * Pure: no Spring, no database, no clock. The CSV columns are those of api/application/journey_dataset.py, so a downloaded file can be
 * uploaded again. Source: .vibe/UNI-91 SPECS 1.53, 1.54.
 */
public final class JourneyDatasetConverter {

    public static final String CSV_HEADER = "query_id,searched_at,entitlements,priority,has_period_ticket,wallet_low,candidate_id,"
            + "in_vehicle_min,wait_min,walk_min,transfers,fare_vnd,chosen";

    private JourneyDatasetConverter() {
    }

    /** Groups rows by query in the order they come and keeps the queries with a chosen row and two or more candidates (SPECS 1.54). */
    public static List<QueryRecord> toQueries(List<JourneyRecordRow> rows) {
        Map<String, List<JourneyRecordRow>> byQuery = new LinkedHashMap<>();
        for (JourneyRecordRow row : rows) {
            byQuery.computeIfAbsent(row.queryId(), k -> new ArrayList<>()).add(row);
        }
        List<QueryRecord> queries = new ArrayList<>();
        for (List<JourneyRecordRow> group : byQuery.values()) {
            int chosen = -1;
            List<QueryRecord.Candidate> candidates = new ArrayList<>();
            for (int i = 0; i < group.size(); i++) {
                JourneyRecordRow row = group.get(i);
                candidates.add(new QueryRecord.Candidate("J" + row.candidateNo(), row.inVehicleMin(), row.waitMin(), row.walkMin(),
                        row.transfers(), row.fareVnd()));
                if (row.chosen()) {
                    chosen = i;
                }
            }
            if (chosen < 0 || candidates.size() < 2) {
                continue;
            }
            JourneyRecordRow first = group.get(0);
            queries.add(new QueryRecord(first.queryId(), first.searchedAt() == null ? null : first.searchedAt().toString(),
                    first.entitlements(), first.priority(), first.hasPeriodTicket(), first.walletLow(), candidates, chosen));
        }
        return queries;
    }

    /** Turns queries into rows to store; a query without a time gets the given one (SPECS 1.39). */
    public static List<JourneyRecordRow> toRows(List<QueryRecord> queries, OffsetDateTime defaultSearchedAt) {
        List<JourneyRecordRow> rows = new ArrayList<>();
        for (QueryRecord q : queries) {
            OffsetDateTime at = q.searchedAt() == null || q.searchedAt().isBlank() ? defaultSearchedAt
                    : OffsetDateTime.parse(q.searchedAt());
            for (int i = 0; i < q.candidates().size(); i++) {
                QueryRecord.Candidate c = q.candidates().get(i);
                rows.add(new JourneyRecordRow(q.queryId(), at, q.entitlements(), q.priority(), q.hasPeriodTicket(), q.walletLow(),
                        i + 1, i + 1, c.inVehicleMin(), c.waitMin(), c.walkMin(), c.transfers(), c.fareVnd(), null, null, null,
                        i == q.chosenIndex()));
            }
        }
        return rows;
    }

    /** Writes queries in the CSV the AI service reads (header, then one line per candidate). Source: SPECS 1.53. */
    public static String toCsv(List<QueryRecord> queries) {
        StringBuilder csv = new StringBuilder(CSV_HEADER).append('\n');
        for (QueryRecord q : queries) {
            for (int i = 0; i < q.candidates().size(); i++) {
                QueryRecord.Candidate c = q.candidates().get(i);
                csv.append(q.queryId()).append(',').append(q.searchedAt() == null ? "" : q.searchedAt()).append(',')
                        .append(String.join("|", q.entitlements())).append(',').append(q.priority()).append(',')
                        .append(q.hasPeriodTicket() ? 1 : 0).append(',').append(q.walletLow() ? 1 : 0).append(',')
                        .append(c.id()).append(',').append(c.inVehicleMin()).append(',').append(c.waitMin()).append(',')
                        .append(c.walkMin()).append(',').append(c.transfers()).append(',').append(c.fareVnd()).append(',')
                        .append(i == q.chosenIndex() ? 1 : 0).append('\n');
            }
        }
        return csv.toString();
    }

    /** The lower-case form of a name, the key of the unique-name rule (SPECS 1.47). */
    public static String nameKey(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
