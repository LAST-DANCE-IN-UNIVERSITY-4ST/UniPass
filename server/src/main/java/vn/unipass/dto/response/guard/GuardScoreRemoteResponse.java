package vn.unipass.dto.response.guard;

import java.util.List;
import java.util.Map;

/** Answer of POST /fraud/score: the score of every card sent, with its reasons. */
public record GuardScoreRemoteResponse(String versionId, String algorithm, String scoreType, List<GuardScoreResult> results) {

    /** Score of one card: risk score in [0, 1], the raw Isolation Forest score (null for the forest) and the strongest reasons. */
    public record GuardScoreResult(String key, double score, Double rawScore, List<Map<String, Object>> reasons) {
    }
}
