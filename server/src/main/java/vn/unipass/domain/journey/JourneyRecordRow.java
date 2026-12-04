package vn.unipass.domain.journey;

import java.time.OffsetDateTime;
import java.util.List;

/** One candidate row of a dataset, as read from or written to tblJourneyChoiceRecord. Source: .vibe/UNI-91 SPECS 1.49, 1.53. */
public record JourneyRecordRow(String queryId, OffsetDateTime searchedAt, List<String> entitlements, String priority,
                               boolean hasPeriodTicket, boolean walletLow, int candidateNo, Integer displayRank,
                               int inVehicleMin, int waitMin, int walkMin, int transfers, long fareVnd, Double probability,
                               String modelCode, String modelVersion, boolean chosen) {
}
