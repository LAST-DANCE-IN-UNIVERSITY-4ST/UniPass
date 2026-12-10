package vn.unipass.dto.request.guard;

import java.util.List;

/** Body of POST /fraud/models/retrain on the AI service; the algorithm and config come from the parent version. */
public record GuardRetrainRemoteRequest(String parentVersionId, List<GuardRowRequest> rows, long seed) {
}
