package vn.unipass.dto.request.guard;

/** Config the AI service needs to evaluate a model and its plain-rule baselines: k, the two costs, the speed ceiling and the short gap. Source: SPECS Q9, Q32, Q42. */
public record GuardConfigRequest(int k, int cFn, int cFp, int speedCeilingKmh, int duplicateTapSeconds) {
}
