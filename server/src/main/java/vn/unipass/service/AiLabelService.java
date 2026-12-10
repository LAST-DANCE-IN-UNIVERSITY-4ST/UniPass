package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.dto.response.guard.RandomSampleResponse;
import vn.unipass.entity.FraudAlert;

/** Training labels of cards: staff decisions on alerts, random samples waiting for a label, and simulated cards (SPECS Q33 a, Q35). */
public interface AiLabelService {

    /** Records the staff decision on an alert as a label: 1 for CONFIRMED, 0 for FALSE_POSITIVE. DISMISSED makes no label (Q20 a). */
    void recordAlertReview(FraudAlert alert, int label, UUID reviewer);

    /** Creates a random-sample label of one mode with no value yet for each card that has no pending one in that mode; returns the labels created. */
    int createPendingSamples(GuardMode mode, Collection<UUID> fareMediumIds, UUID createdBy);

    /** Random samples still waiting for a staff label, oldest first; of one mode, or of both when the mode is null. */
    List<RandomSampleResponse> listPendingSamples(GuardMode mode);

    /** Sets the staff label (1 fraud, 0 normal) of one pending random sample. */
    void labelSample(long labelId, int label, UUID reviewer);

    /** Staff labels of one mode (alert decisions and random samples) given since the moment; used to suggest a Retrain (SPECS Q9, M, Q68). */
    long countStaffLabelsSince(GuardMode mode, OffsetDateTime since);
}
