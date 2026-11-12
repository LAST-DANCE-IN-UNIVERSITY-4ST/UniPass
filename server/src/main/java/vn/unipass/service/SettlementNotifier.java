package vn.unipass.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.unipass.domain.clearing.SettlementCalculation.StatementFigures;
import vn.unipass.entity.SettlementRun;
import vn.unipass.enums.NotificationTemplateCode;

/**
 * Tells every party involved in a settlement run about each step: calculation, submission, every approval, every rejection,
 * and the statement answers. The parties are the maker, the staff of the maker's organization who can read settlements, the
 * people who already decided this version, the operator accountants whose statements are in the run, and the approvers of
 * the next step. Source: .vibe/UNI-81/SPECS.md B15, Q7, Q19 and the user's rule of 2026-11-11 (every step is notified).
 */
public interface SettlementNotifier {

    /** How far an approval took the run. */
    enum ApprovalOutcome {
        /** The step still waits for another approver (for example the regulator signed and finance has not). */
        STEP_PARTIAL,
        /** Step 1 is complete and the run waits for step 2. */
        LEVEL_ONE_DONE,
        /** Both steps are complete. */
        FINAL
    }

    /** A run was calculated or recalculated: each operator accountant is told about the own new statement. Source: srs-08 UP-CLR-13, UP-CLR-22. */
    void calculated(SettlementRun run, List<StatementFigures> statements);

    /** A run was submitted: the step-1 approvers are asked to approve and the other parties are informed. Source: srs-08 UP-CLR-14, UP-CLR-32. */
    void submitted(SettlementRun run);

    /** An approver signed: every other party is told, and a finished step 1 asks the step-2 approvers to approve. Source: srs-08 UP-CLR-27. */
    void approvalSigned(SettlementRun run, UUID actorUserAccountId, String actorName, String actorOrganization, short step, String comment,
            ApprovalOutcome outcome);

    /** A run was rejected by an approver (actor set) or by the system (actor null): every other party is told why and what comes next. Source: srs-08 UP-CLR-22, UP-CLR-26. */
    void rejected(SettlementRun run, UUID actorUserAccountId, String rejectedBy, String reason);

    /** Sends one event to the operations center side of a run: the maker and the staff of the maker's organization who can read settlements. */
    void toOperationsCenter(SettlementRun run, NotificationTemplateCode code, Map<String, String> text, Map<String, Object> payload);
}
