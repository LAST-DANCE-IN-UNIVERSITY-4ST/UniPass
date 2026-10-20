package vn.unipass.clearing.application.usecase;

import java.time.Instant;
import java.util.List;
import java.util.OptionalInt;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.AccessTokenIssuer;
import vn.unipass.clearing.application.port.AccessTokenIssuer.AccessToken;
import vn.unipass.clearing.application.port.AccessTokenIssuer.TokenClaims;
import vn.unipass.clearing.application.port.RoleStore;
import vn.unipass.clearing.application.port.StaffStore;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.UserAccount;

/** Opens the one current session of an account and signs its token. Source: srs-01 UP-IAM-14, SPECS Q-A20, P19, docs/database/01-iam-rbac.md §6 step 1. */
@Component
public class SessionStarter {

    private final UserAccountStore accounts;
    private final RoleStore roles;
    private final StaffStore staff;
    private final AccessTokenIssuer tokens;

    /** Wires the stores and the token issuer. Source: UP-IAM-14. */
    public SessionStarter(UserAccountStore accounts, RoleStore roles, StaffStore staff, AccessTokenIssuer tokens) {
        this.accounts = accounts;
        this.roles = roles;
        this.staff = staff;
        this.tokens = tokens;
    }

    /** Records the session start, then issues a token with the effective role codes and the staff organization. Source: UP-IAM-09, UP-IAM-14, P19. */
    public AccessToken start(UserAccount account, Instant now) {
        Instant loginAt = account.startSession(now);
        accounts.save(account, new AuditStamp(account.id(), now));
        List<String> roleCodes = roles.findGrants(account.id()).stream()
                .filter(g -> g.isEffectiveAt(now))
                .map(RoleGrant::role)
                .map(r -> r.code())
                .distinct()
                .sorted()
                .toList();
        OptionalInt organizationId = staff.findOrganizationId(account.id());
        return tokens.issue(new TokenClaims(account.id(), roleCodes, organizationId, loginAt));
    }
}
