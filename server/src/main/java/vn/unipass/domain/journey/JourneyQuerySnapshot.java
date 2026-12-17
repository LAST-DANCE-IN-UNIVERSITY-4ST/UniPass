package vn.unipass.domain.journey;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * One journey search as the passenger saw it: the profile, the model that ranked, and every journey shown (at most five). It is the
 * payload of the signed result token and the unit written to the dataset when the passenger clicks one (SPECS 1.49, Q70). It holds
 * no passenger id and no coordinates (SPECS Q51).
 */
public record JourneyQuerySnapshot(String queryId, OffsetDateTime searchedAt, String priority, boolean hasPeriodTicket,
                                   boolean walletLow, List<String> entitlements,
                                   String modelCode, String modelVersion, String rankingSource, List<Shown> candidates) {

    /** A journey shown to the passenger: its features (the fare is a feature, never recomputed), its rank and the model's chance. */
    public record Shown(int candidateNo, int displayRank, int inVehicleMin,
                        int waitMin, int walkMin, int transfers, long fareVnd, Double probability, String routeIds) {
    }
}
