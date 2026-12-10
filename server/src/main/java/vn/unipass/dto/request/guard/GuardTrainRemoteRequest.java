package vn.unipass.dto.request.guard;

import java.util.List;

/** Body of POST /fraud/models/train on the AI service. */
public record GuardTrainRemoteRequest(String algorithm, List<GuardRowRequest> rows, GuardConfigRequest config, long seed) {
}
