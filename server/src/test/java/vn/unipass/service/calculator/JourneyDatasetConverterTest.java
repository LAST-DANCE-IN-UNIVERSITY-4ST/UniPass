package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.domain.journey.JourneyRecordRow;
import vn.unipass.domain.journey.QueryRecord;

/** UNI-91 TEST.md U63, U62 (SPECS 1.47, 1.49, 1.53, 1.54): name key, rows of a query, queries without a label are dropped, CSV lines. Plain JUnit. */
class JourneyDatasetConverterTest {

    private static final OffsetDateTime AT = OffsetDateTime.of(2026, 12, 4, 8, 0, 0, 0, ZoneOffset.UTC);

    private static JourneyRecordRow row(String queryId, int no, boolean chosen) {
        return new JourneyRecordRow(queryId, AT, List.of("FREE_ELDERLY"), "BALANCED", false, false, no, no, 20 + no, 5, 3, no - 1, 5000L + no, null,
                null, null, chosen);
    }

    @Test
    @DisplayName("U63 \"  tập   a \" and \"Tập A\" have the same name key")
    void nameKeyIgnoresCaseAndExtraSpaces() {
        assertThat(JourneyDatasetConverter.nameKey("  tập   a ")).isEqualTo(JourneyDatasetConverter.nameKey("Tập A"));
        assertThat(JourneyDatasetConverter.nameKey(null)).isEmpty();
        assertThat(JourneyDatasetConverter.nameKey("Tập A")).isNotEqualTo(JourneyDatasetConverter.nameKey("Tập B"));
    }

    @Test
    @DisplayName("U62 a query with N candidates becomes N rows with exactly the chosen one marked")
    void rowsMarkExactlyOneChoice() {
        QueryRecord query = new QueryRecord("q-1", null, List.of(), "FASTEST", false, false,
                List.of(new QueryRecord.Candidate("J1", 20, 5, 3, 0, 7000), new QueryRecord.Candidate("J2", 25, 4, 2, 1, 5000),
                        new QueryRecord.Candidate("J3", 30, 3, 1, 2, 3000)), 1);
        List<JourneyRecordRow> rows = JourneyDatasetConverter.toRows(List.of(query), AT);
        assertThat(rows).hasSize(3);
        assertThat(rows).extracting(JourneyRecordRow::queryId).containsOnly("q-1");
        assertThat(rows).extracting(JourneyRecordRow::chosen).containsExactly(false, true, false);
        assertThat(rows).extracting(JourneyRecordRow::searchedAt).containsOnly(AT);
        assertThat(rows).extracting(JourneyRecordRow::fareVnd).containsExactly(7000L, 5000L, 3000L);
    }

    @Test
    @DisplayName("U62 rows read back as queries; a query without a chosen row or with one candidate is left out")
    void queriesKeepOnlyLabelledQueriesWithTwoCandidates() {
        List<JourneyRecordRow> rows = List.of(row("good", 1, false), row("good", 2, true), row("nochoice", 1, false), row("nochoice", 2, false),
                row("single", 1, true));
        List<QueryRecord> queries = JourneyDatasetConverter.toQueries(rows);
        assertThat(queries).hasSize(1);
        assertThat(queries.get(0).queryId()).isEqualTo("good");
        assertThat(queries.get(0).chosenIndex()).isEqualTo(1);
        assertThat(queries.get(0).candidates()).extracting(QueryRecord.Candidate::id).containsExactly("J1", "J2");
    }

    @Test
    @DisplayName("1.53 the CSV has the header and one line per candidate, the chosen one with 1")
    void csvHasOneLinePerCandidate() {
        QueryRecord query = new QueryRecord("q-1", "2026-12-04T08:00:00Z", List.of("FREE_ELDERLY", "FREE_POOR"), "BALANCED", true, false,
                List.of(new QueryRecord.Candidate("J1", 20, 5, 3, 0, 7000), new QueryRecord.Candidate("J2", 25, 4, 2, 1, 5000)), 0);
        String[] lines = JourneyDatasetConverter.toCsv(List.of(query)).split("\n");
        assertThat(lines).hasSize(3);
        assertThat(lines[0]).isEqualTo(JourneyDatasetConverter.CSV_HEADER);
        assertThat(lines[1]).isEqualTo("q-1,2026-12-04T08:00:00Z,FREE_ELDERLY|FREE_POOR,BALANCED,1,0,J1,20,5,3,0,7000,1");
        assertThat(lines[2]).endsWith(",J2,25,4,2,1,5000,0");
    }
}
