package vn.unipass.service.impl;

import vn.unipass.entity.SettlementRun;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** Rules shared by the services that write to a settlement run. Source: .vibe/UNI-88/SPECS.md B9, Q11. */
final class SettlementRunGuards {

    private SettlementRunGuards() {
    }

    /** Refuses a write on a VOID run with a business error of its own, before the older status checks hide the reason (UNI-88 Q11). */
    static void requireNotVoid(SettlementRun run) {
        if (run.getStatus() == SettlementRunStatus.VOID) {
            throw new AppException(ErrorCode.SETTLEMENT_RUN_VOIDED);
        }
    }
}
