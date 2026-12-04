package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.guard.ScoringRunResponse;

/**
 * Batch scoring of the AI Guard, started by the "Chấm điểm ngay" button (SPECS Q16, Q35). Runs after the taps were answered, so it can
 * never slow or block a tap (srs-10b §3.2), and it writes only tblFraudAlert, tblFraudAlertRide, tblAiFeatureSnapshot, tblAiLabel and
 * tblSystemLog, never a money table (UP-AI-04).
 */
public interface GuardScoringService {

    /**
     * Scores the cards active in the last 24 hours once per transport mode with that mode's ACTIVE model (up to k alerts each, random samples
     * for labelling), then runs the cross-mode and card rules. One response per part (SPECS Q55, Q57, Q60).
     */
    List<ScoringRunResponse> run();
}
