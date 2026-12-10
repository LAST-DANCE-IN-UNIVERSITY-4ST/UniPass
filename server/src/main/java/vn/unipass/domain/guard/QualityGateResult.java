package vn.unipass.domain.guard;

import java.util.List;

/** Outcome of the quality gates: the codes (QG1..QG6) that failed; empty means the model may be promoted. */
public record QualityGateResult(List<String> failedGates) {

    /** True when no gate failed. */
    public boolean passed() {
        return failedGates.isEmpty();
    }
}
