package vn.unipass.clearing.adapter.crypto;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.ResetTokenService;
import vn.unipass.clearing.config.AuthProperties;
import vn.unipass.clearing.domain.error.ResetTokenInvalid;

/**
 * Reset tokens as HS256 JWTs with purpose PASSWORD_RESET and the account's PasswordChangedAt (claim pca); read back with
 * the same zero-skew decoder as access tokens. Source: SPECS §4.11 (B44, Q-A51).
 */
@Component
public class NimbusResetTokenService implements ResetTokenService {

    public static final String CLAIM_PURPOSE = "purpose";
    public static final String PURPOSE_PASSWORD_RESET = "PASSWORD_RESET";
    public static final String CLAIM_PASSWORD_CHANGED_AT = "pca";

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final AuthProperties properties;
    private final Clock clock;

    /** Wires the encoder, decoder, configured lifetime and clock. Source: Q-A51. */
    public NimbusResetTokenService(JwtEncoder encoder, JwtDecoder decoder, AuthProperties properties, Clock clock) {
        this.encoder = encoder;
        this.decoder = decoder;
        this.properties = properties;
        this.clock = clock;
    }

    /** Signs the token; it lives PASSWORD_RESET_TOKEN_TTL_MINUTES. Source: B44, Q-A51. */
    @Override
    public ResetToken issue(UUID accountId, long passwordChangedAtMillis) {
        Instant issuedAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(properties.passwordResetTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(accountId.toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim(CLAIM_PURPOSE, PURPOSE_PASSWORD_RESET)
                .claim(CLAIM_PASSWORD_CHANGED_AT, passwordChangedAtMillis)
                .build();
        String value = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new ResetToken(value, expiresAt);
    }

    /** Verifies signature and expiry, then requires purpose PASSWORD_RESET; anything else is ResetTokenInvalid. Source: B44, Q-A52. */
    @Override
    public ResetClaims read(String value) {
        try {
            Jwt jwt = decoder.decode(value);
            if (!PURPOSE_PASSWORD_RESET.equals(jwt.getClaimAsString(CLAIM_PURPOSE))) {
                throw new ResetTokenInvalid();
            }
            Number changedAt = jwt.getClaim(CLAIM_PASSWORD_CHANGED_AT);
            return new ResetClaims(UUID.fromString(jwt.getSubject()), changedAt.longValue());
        } catch (JwtException | IllegalArgumentException | NullPointerException malformed) {
            throw new ResetTokenInvalid();
        }
    }
}
