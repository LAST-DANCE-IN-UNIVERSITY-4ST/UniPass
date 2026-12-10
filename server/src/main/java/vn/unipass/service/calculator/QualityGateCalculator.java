package vn.unipass.service.calculator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import vn.unipass.domain.guard.QualityGateInput;
import vn.unipass.domain.guard.QualityGateResult;

/** The quality gates QG1 to QG6 a SHADOW model must pass to become ACTIVE. Source: de-xuat §7.2; .vibe/UNI-97/SPECS.md Q9, Q39 (a), D4. */
public final class QualityGateCalculator {

    private QualityGateCalculator() {
    }

    /** Lists the failed gates: QG1 F2 not below the active model, QG2 Recall, QG3 Precision@k, QG4 group ratio, QG5 shadow days (skipped for the first version), QG6 same person. */
    public static QualityGateResult evaluate(QualityGateInput input, BigDecimal recallMin, BigDecimal precisionAtKMin,
            BigDecimal groupRatioMax, int shadowMinDays) {
        List<String> failed = new ArrayList<>();
        if (input.f2Active() != null && (input.f2New() == null || input.f2New() < input.f2Active())) {
            failed.add("QG1");
        }
        if (BigDecimal.valueOf(input.recall()).compareTo(recallMin) < 0) {
            failed.add("QG2");
        }
        if (BigDecimal.valueOf(input.precisionAtK()).compareTo(precisionAtKMin) < 0) {
            failed.add("QG3");
        }
        if (input.groupRatio() != null && BigDecimal.valueOf(input.groupRatio()).compareTo(groupRatioMax) > 0) {
            failed.add("QG4");
        }
        // The first version has no ACTIVE model to run beside, and a scoring run needs an ACTIVE model, so its shadow days cannot grow (D17).
        boolean firstVersion = input.f2Active() == null;
        if ((!firstVersion && input.shadowDays() < shadowMinDays) || input.shadowHadErrors()) {
            failed.add("QG5");
        }
        if (input.trainedBy() != null && input.trainedBy().equals(input.approver())) {
            failed.add("QG6");
        }
        return new QualityGateResult(List.copyOf(failed));
    }
}
