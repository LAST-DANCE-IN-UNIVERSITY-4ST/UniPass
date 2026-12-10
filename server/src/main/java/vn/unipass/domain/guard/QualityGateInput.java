package vn.unipass.domain.guard;

import java.util.UUID;

/**
 * Numbers a promotion is judged on. A null F2 of the active model (none yet) skips QG1 and the shadow-days part of QG5 (D17), a null group ratio (one group only) skips QG4.
 * Source: docs/specs/tuan-anh/de-xuat-ai-unipass-guard.md §7.2; .vibe/UNI-97/SPECS.md Q9, D4.
 */
public record QualityGateInput(
        Double f2New,
        Double f2Active,
        double recall,
        double precisionAtK,
        Double groupRatio,
        int shadowDays,
        boolean shadowHadErrors,
        UUID trainedBy,
        UUID approver) {
}
