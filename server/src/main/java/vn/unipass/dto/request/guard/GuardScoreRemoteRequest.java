package vn.unipass.dto.request.guard;

import java.util.List;

/** Body of POST /fraud/score on the AI service; expectedSha256 is the registry's hash so a replaced model file is refused. */
public record GuardScoreRemoteRequest(String versionId, String expectedSha256, List<GuardRowRequest> rows) {
}
