package vn.unipass.dto.response.guard;

/** Labelled cards available for training: simulated normal and fraud cards, and labels given by staff. UNI-97 SPECS Q33 (a). */
public record DataSummaryResponse(long simulatedNormal, long simulatedFraud, long staffLabels) {
}
