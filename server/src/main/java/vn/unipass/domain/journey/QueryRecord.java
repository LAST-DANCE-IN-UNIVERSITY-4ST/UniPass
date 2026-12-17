package vn.unipass.domain.journey;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * One query of a dataset as the AI service reads and returns it: the profile, the journeys shown and the index of the chosen one.
 * Fares are features copied from the server. Source: .vibe/UNI-91 SPECS 1.54, 1.57; api/app/schemas/journey.py QueryRecord.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record QueryRecord(String queryId, String searchedAt, List<String> entitlements, String priority, boolean hasPeriodTicket,
                          boolean walletLow, List<Candidate> candidates, int chosenIndex) {

    /** A journey shown in a query. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Candidate(String id, int inVehicleMin, int waitMin, int walkMin, int transfers, long fareVnd) {
    }
}
