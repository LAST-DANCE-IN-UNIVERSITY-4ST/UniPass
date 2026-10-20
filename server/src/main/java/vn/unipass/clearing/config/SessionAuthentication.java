package vn.unipass.clearing.config;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.unipass.clearing.application.usecase.SessionUser;

/** Spring Security holder of the request's SessionUser; authorities are the effective permission codes. Source: docs/database/01-iam-rbac.md §6, SPECS P20. */
public class SessionAuthentication extends AbstractAuthenticationToken {

    private final SessionUser user;
    private final Jwt token;

    /** Marks the request authenticated for the user loaded from the database. Source: P20. */
    public SessionAuthentication(SessionUser user, Jwt token) {
        super(user.effectiveGrants().stream()
                .flatMap(g -> g.role().permissionCodes().stream())
                .distinct()
                .map(SimpleGrantedAuthority::new)
                .toList());
        this.user = user;
        this.token = token;
        setAuthenticated(true);
    }

    /** The signed-in user. Source: P20. */
    public SessionUser user() {
        return user;
    }

    /** The verified token. Source: UP-IAM-14. */
    @Override
    public Object getCredentials() {
        return token;
    }

    /** The signed-in user as principal. Source: P20. */
    @Override
    public Object getPrincipal() {
        return user;
    }

    /** Account id as name. Source: 01 §3 (JWT sub). */
    @Override
    public String getName() {
        return user.accountId().toString();
    }
}
