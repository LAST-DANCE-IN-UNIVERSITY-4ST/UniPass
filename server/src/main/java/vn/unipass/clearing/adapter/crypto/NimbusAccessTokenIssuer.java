package vn.unipass.clearing.adapter.crypto;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.AccessTokenIssuer;
import vn.unipass.clearing.config.AuthProperties;

/**
 * Signs an HS256 access token with NimbusJwtEncoder. Claims: sub, roles, org (staff only), login_at, iat, exp = iat + TTL from .env.
 * Source: srs-01 UP-IAM-14, Q31, docs/database/01-iam-rbac.md §6 step 1, SPECS P14, P19.
 */
@Component
public class NimbusAccessTokenIssuer implements AccessTokenIssuer {

    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_ORGANIZATION = "org";
    public static final String CLAIM_LOGIN_AT = "login_at";

    private final JwtEncoder encoder;
    private final AuthProperties properties;
    private final Clock clock;

    /** Wires the encoder, the configured lifetime and the clock. Source: UP-IAM-14. */
    public NimbusAccessTokenIssuer(JwtEncoder encoder, AuthProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    /** Issues the token; it lives exactly the configured lifetime. Source: UP-IAM-14, Q24. */
    @Override
    public AccessToken issue(TokenClaims claims) {
        Instant issuedAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(properties.accessTokenTtl());
        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
                .subject(claims.accountId().toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim(CLAIM_ROLES, claims.roleCodes())
                .claim(CLAIM_LOGIN_AT, claims.loginAt().toEpochMilli());
        claims.organizationId().ifPresent(org -> builder.claim(CLAIM_ORGANIZATION, org));
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, builder.build())).getTokenValue();
        return new AccessToken(value, expiresAt);
    }
}
