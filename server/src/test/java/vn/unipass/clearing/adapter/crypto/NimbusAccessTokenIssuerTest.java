package vn.unipass.clearing.adapter.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import vn.unipass.clearing.application.port.AccessTokenIssuer.AccessToken;
import vn.unipass.clearing.application.port.AccessTokenIssuer.TokenClaims;
import vn.unipass.clearing.config.AuthProperties;

/** Unit behavior U21 of .vibe/UNI-13/TEST.md (UP-IAM-14: lifetime from configuration). */
class NimbusAccessTokenIssuerTest {

    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final Instant T0 = Instant.parse("2026-10-20T01:00:00Z");
    private static final UUID ACCOUNT = UUID.fromString("0192f0a0-0000-7000-8000-000000000042");

    @Test
    @DisplayName("U21 a 7-minute TTL gives exp − iat = 7 minutes, with sub, roles, org and login_at")
    void u21_ttlComesFromConfiguration() {
        AuthProperties properties = new AuthProperties(KEY, Duration.ofMinutes(7), Duration.ofMinutes(10));
        SecretKeySpec key = new SecretKeySpec(properties.jwtKeyBytes(), "HmacSHA256");
        NimbusAccessTokenIssuer issuer = new NimbusAccessTokenIssuer(new NimbusJwtEncoder(new ImmutableSecret<>(key)),
                properties, Clock.fixed(T0, ZoneOffset.UTC));
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(jwt -> OAuth2TokenValidatorResult.success());

        AccessToken token = issuer.issue(new TokenClaims(ACCOUNT, List.of("OPERATOR_ACCOUNTANT"), OptionalInt.of(4), T0));
        Jwt jwt = decoder.decode(token.value());

        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(7)); // UP-IAM-14
        assertThat(jwt.getSubject()).isEqualTo(ACCOUNT.toString());
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("OPERATOR_ACCOUNTANT");
        assertThat(((Number) jwt.getClaim("org")).intValue()).isEqualTo(4);
        assertThat(((Number) jwt.getClaim("login_at")).longValue()).isEqualTo(T0.toEpochMilli());
    }
}
