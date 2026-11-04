package vn.unipass.enums;

/**
 * The kinds of work the task list shows. Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §8; UNI-73 B19.
 */
public enum SettlementTaskType {
    /** An operator's accountant has a statement to confirm or dispute. */
    CONFIRM_STATEMENT,
    /** The maker has a DRAFT run to calculate. */
    CALCULATE,
    /** The maker has to recalculate: a statement was disputed, or the run was rejected. */
    RECALCULATE,
    /** The maker can submit the run: every statement is confirmed or auto-confirmed. */
    SUBMIT,
    /** An approver has a run waiting at the caller's level. */
    APPROVE_RUN
}
