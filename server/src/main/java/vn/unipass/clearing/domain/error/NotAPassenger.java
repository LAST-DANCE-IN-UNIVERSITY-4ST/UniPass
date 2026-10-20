package vn.unipass.clearing.domain.error;

/** Profile and contact calls are for passenger accounts only. Source: SPECS Q-A44, Q-A47, srs-01 UP-IAM-04. */
public final class NotAPassenger extends AuthError {

    /** Builds the rejection for a non-passenger caller. Source: Q-A44. */
    public NotAPassenger() {
        super("Chức năng chỉ dành cho hành khách");
    }
}
