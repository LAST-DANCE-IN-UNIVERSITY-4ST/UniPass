package vn.unipass.clearing.domain.error;

/** A role grant breaks the organization scope or the maker/checker split. Source: srs-01 UP-IAM-05, UP-IAM-08. */
public final class RoleAssignmentRejected extends AuthError {

    /** Builds the rejection with the broken rule in the message. Source: UP-IAM-05, UP-IAM-08. */
    public RoleAssignmentRejected(String reason) {
        super(reason);
    }
}
