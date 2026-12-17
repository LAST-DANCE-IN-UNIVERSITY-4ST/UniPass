package vn.unipass.security;

import java.io.Serializable;
import java.util.UUID;
import org.springframework.security.core.AuthenticatedPrincipal;
import vn.unipass.enums.UserType;

/**
 * The principal stored in the session. getName() is the UserAccountId, so Spring Session writes it to
 * PRINCIPAL_NAME; email is not used because it is unique only per UserType.
 * Source: srs-01 UP-IAM-14, docs/database/01-iam-rbac.md §4.4.
 */
public record AuthenticatedUser(UUID userAccountId, UserType userType) implements AuthenticatedPrincipal, Serializable {

    // The session owner key used to find and delete a user's sessions (UP-IAM-25).
    @Override
    public String getName() {
        return userAccountId.toString();
    }
}
