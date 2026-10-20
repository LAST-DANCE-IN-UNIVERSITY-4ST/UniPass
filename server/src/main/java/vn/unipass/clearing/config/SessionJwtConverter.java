package vn.unipass.clearing.config;

import java.time.Instant;
import java.util.UUID;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.adapter.crypto.NimbusAccessTokenIssuer;
import vn.unipass.clearing.adapter.crypto.NimbusResetTokenService;
import vn.unipass.clearing.application.usecase.AuthenticateSession;
import vn.unipass.clearing.application.usecase.SessionUser;
import vn.unipass.clearing.domain.error.AuthError;

/** Turns a verified JWT into the request's user through AuthenticateSession. Source: SPECS P19, P20. */
@Component
public class SessionJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final AuthenticateSession authenticateSession;

    /** Wires the session use case. Source: P19. */
    public SessionJwtConverter(AuthenticateSession authenticateSession) {
        this.authenticateSession = authenticateSession;
    }

    /**
     * Refuses purpose tokens (a password-reset token is not a session), reads sub and login_at, then lets the use case
     * reject a replaced session or a disabled account. Source: P19, P20, SPECS §4.11 (B44).
     */
    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        if (jwt.hasClaim(NimbusResetTokenService.CLAIM_PURPOSE)) {
            throw new InvalidBearerTokenException("Token không hợp lệ");
        }
        UUID accountId;
        Instant loginAt;
        try {
            accountId = UUID.fromString(jwt.getSubject());
            Number millis = jwt.getClaim(NimbusAccessTokenIssuer.CLAIM_LOGIN_AT);
            loginAt = Instant.ofEpochMilli(millis.longValue());
        } catch (RuntimeException malformed) {
            throw new InvalidBearerTokenException("Token không hợp lệ");
        }
        try {
            SessionUser user = authenticateSession.authenticate(accountId, loginAt);
            return new SessionAuthentication(user, jwt);
        } catch (AuthError rejected) {
            throw new SessionRejected(rejected);
        }
    }
}
