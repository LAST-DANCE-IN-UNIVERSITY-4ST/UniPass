package vn.unipass.clearing.application.usecase;

import java.util.OptionalInt;
import org.springframework.stereotype.Service;
import vn.unipass.clearing.api.AuthZ;
import vn.unipass.clearing.api.AuthenticatedUser;
import vn.unipass.clearing.application.port.CurrentSession;
import vn.unipass.clearing.domain.error.NotSignedIn;
import vn.unipass.clearing.domain.error.PermissionDenied;

/** Permission checks other modules call through AuthZ. Source: docs/specs/architecture/03-giao-dien-module.md §2, srs-01 UP-IAM-04, UP-IAM-05, UP-IAM-09. */
@Service
public class AuthZService implements AuthZ {

    private final CurrentSession session;

    /** Wires the request session. Source: 03-giao-dien-module.md §2. */
    public AuthZService(CurrentSession session) {
        this.session = session;
    }

    /** Returns the signed-in user, or fails when the request has none. Source: 03-giao-dien-module.md §2. */
    @Override
    public AuthenticatedUser currentUser() {
        return requireUser().toAuthenticatedUser();
    }

    /** Tells whether a role effective at sign-in check time grants the permission. Source: UP-IAM-04, UP-IAM-09. */
    @Override
    public boolean hasPermission(String permissionCode) {
        return session.user().map(u -> u.hasPermission(permissionCode)).orElse(false);
    }

    /** Fails unless the signed-in user holds the permission. Source: UP-IAM-04. */
    @Override
    public void requirePermission(String permissionCode) {
        if (!requireUser().hasPermission(permissionCode)) {
            throw new PermissionDenied(permissionCode);
        }
    }

    /** Organization that limits data for this permission, from tblStaff.OrganizationId. Source: UP-IAM-05, Q34. */
    @Override
    public OptionalInt organizationScope(String permissionCode) {
        return requireUser().organizationScope(permissionCode);
    }

    /** The signed-in user of this request, or a not-signed-in failure. Source: UP-IAM-14. */
    private SessionUser requireUser() {
        return session.user().orElseThrow(NotSignedIn::new);
    }
}
