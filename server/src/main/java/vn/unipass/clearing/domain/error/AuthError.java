package vn.unipass.clearing.domain.error;

/**
 * Base of every login and permission rule failure. It carries no HTTP status; vn.unipass.config maps it.
 * Source: .cursor/rules/unipass-backend.mdc (Errors), .vibe/UNI-13/PLAN.md §2.1.
 */
public abstract class AuthError extends RuntimeException {

    /** Builds a rule failure without a stack trace, since the failure is an expected business outcome. Source: rule unipass-backend (Errors). */
    protected AuthError(String message) {
        super(message, null, false, false);
    }
}
