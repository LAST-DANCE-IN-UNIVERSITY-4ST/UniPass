package vn.unipass.clearing.adapter.persistence;

import java.util.Locale;
import java.util.Set;
import org.hibernate.exception.ConstraintViolationException;

/**
 * Recognizes a commit that failed because another account took the same address meanwhile; the app check in
 * ContactUsage cannot see a concurrent write, the unique index can. Source: SPECS §4.12 (B47), PLAN §15.3.
 */
public final class UniqueViolations {

    /** PostgreSQL stores unquoted names in lower case. Source: V02 (login identifier), V15 (verified destination). */
    private static final Set<String> ADDRESS_CONSTRAINTS = Set.of(
            "ux_tbluseraccount_loginidentifier",
            "ux_tblmfafactor_verifieddestination");

    private UniqueViolations() {
    }

    /** True when a Hibernate constraint violation in the cause chain names one of the address indexes. Source: B47. */
    public static boolean isAddressTaken(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException violation && violation.getConstraintName() != null) {
                return ADDRESS_CONSTRAINTS.contains(violation.getConstraintName().toLowerCase(Locale.ROOT));
            }
        }
        return false;
    }
}
