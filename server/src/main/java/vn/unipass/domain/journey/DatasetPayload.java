package vn.unipass.domain.journey;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

/** A dataset the AI service read, drew or parsed: its card and every query. The server stores it. Source: SPECS 1.53, 1.57. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DatasetPayload(Card card, List<QueryRecord> queries) {

    /** Name, source, sizes and note of the dataset. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Card(String name, String source, int nQueries, int nRows, Map<String, Integer> entitlementCounts,
                       boolean enoughData, Integer seed, String note) {
    }
}
