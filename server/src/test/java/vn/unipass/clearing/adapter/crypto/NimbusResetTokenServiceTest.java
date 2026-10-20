package vn.unipass.clearing.adapter.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import vn.unipass.clearing.application.port.ResetTokenService.ResetClaims;
import vn.unipass.clearing.application.port.ResetTokenService.ResetToken;
import vn.unipass.clearing.config.AuthProperties;

/** Unit behavior U28 of .vibe/UNI-13/TEST.md (B44, Q-A51: lifetime from configuration, purpose claim, PasswordChangedAt). */
class NimbusResetTokenServiceTest {

    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final Instant T0 = Instant.parse("2026-10-20T01:00:00Z");
    private static final Instant T1 = Instant.parse("2026-10-19T08:30:00.123Z");
    private static final UUID ACCOUNT = UUID.fromString("0192f0a0-0000-7000-8000-000000000042");

    @Test
    @DisplayName("U28 a 10-minute TTL gives exp − iat = 10 minutes; read returns the account and PasswordChangedAt; purpose is PASSWORD_RESET")
    void u28_issueThenRead() {
        AuthProperties properties = new AuthProperties(KEY, Duration.ofMinutes(15), Duration.ofMinutes(10));
        SecretKeySpec key = new SecretKeySpec(properties.jwtKeyBytes(), "HmacSHA256");
        Clock clock = Clock.fixed(T0, ZoneOffset.UTC);
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        JwtTimestampValidator timestamps = new JwtTimestampValidator(Duration.ZERO);
        timestamps.setClock(clock);
        decoder.setJwtValidator(timestamps);
        NimbusResetTokenService service = new NimbusResetTokenService(new NimbusJwtEncoder(new ImmutableSecret<>(key)),
                decoder, properties, clock);

        ResetToken token = service.issue(ACCOUNT, T1.toEpochMilli());
        ResetClaims claims = service.read(token.value());
        Jwt jwt = decoder.decode(token.value());

        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(10)); // Q-A51
        assertThat(token.expiresAt()).isEqualTo(T0.plus(Duration.ofMinutes(10)));
        assertThat(jwt.getClaimAsString("purpose")).isEqualTo("PASSWORD_RESET"); // B44
        assertThat(claims.accountId()).isEqualTo(ACCOUNT);
        assertThat(claims.passwordChangedAtMillis()).isEqualTo(T1.toEpochMilli());
    }
}
