package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.RoleStore;
import vn.unipass.clearing.application.port.StaffStore;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.error.AccountDisabled;
import vn.unipass.clearing.domain.error.SessionReplaced;
import vn.unipass.clearing.domain.model.AccountStatus;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.UserAccount;

/** Turns a valid token into the request's user, reading roles from the database each time. Source: SPECS Q-A20, P19, P20, srs-01 UP-IAM-09. */
@Service
public class AuthenticateSession {

    private final UserAccountStore accounts;
    private final RoleStore roles;
    private final StaffStore staff;
    private final Clock clock;

    /** Wires the stores and clock. Source: P20. */
    public AuthenticateSession(UserAccountStore accounts, RoleStore roles, StaffStore staff, Clock clock) {
        this.accounts = accounts;
        this.roles = roles;
        this.staff = staff;
        this.clock = clock;
    }

    /**
     * Rejects a token from an older sign-in (signed in on another device) or of a disabled account, then loads the roles
     * effective now and the staff organization. Source: P19, P20, UP-IAM-09, Q34.
     */
    @Transactional(readOnly = true)
    public SessionUser authenticate(UUID accountId, Instant loginAt) {
        UserAccount account = accounts.findById(accountId).orElseThrow(AccountDisabled::new);
        if (account.status() == AccountStatus.DISABLED || account.status() == AccountStatus.LOCKED) {
            throw new AccountDisabled();
        }
        if (!account.isCurrentSession(loginAt)) {
            throw new SessionReplaced();
        }
        Instant now = clock.instant();
        List<RoleGrant> effective = roles.findGrants(accountId).stream()
                .filter(g -> g.isEffectiveAt(now))
                .toList();
        return new SessionUser(accountId, account.userType(), effective, staff.findOrganizationId(accountId));
    }
}
