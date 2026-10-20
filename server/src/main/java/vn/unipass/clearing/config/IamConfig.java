package vn.unipass.clearing.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import vn.unipass.clearing.adapter.crypto.SecureRandomOtpCodeGenerator;
import vn.unipass.clearing.application.port.OtpCodeGenerator;

/** Beans for login: BCrypt, the HS256 JWT encoder and decoder, and the OTP code source. Source: srs-01 UP-IAM-02, UP-IAM-13, UP-IAM-14, Q31, Q32. */
@Configuration
@EnableConfigurationProperties({AuthProperties.class, OtpProperties.class, StaffSeedProperties.class})
public class IamConfig {

    private static final String HMAC_SHA256 = "HmacSHA256";

    /** BCrypt from Spring Security; no extra library. Source: Q32. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Signs tokens with the HS256 key from .env. Source: UP-IAM-14, Q31, SPECS Q-A14. */
    @Bean
    public JwtEncoder jwtEncoder(AuthProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey(properties)));
    }

    /** Accepts only HS256 and no clock skew, so a token lives exactly its configured lifetime. Source: UP-IAM-14, Q24. */
    @Bean
    public JwtDecoder jwtDecoder(AuthProperties properties, Clock clock) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(signingKey(properties))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        JwtTimestampValidator timestamps = new JwtTimestampValidator(Duration.ZERO);
        timestamps.setClock(clock);
        decoder.setJwtValidator(timestamps);
        return decoder;
    }

    /** Six-digit codes from SecureRandom. Source: UP-IAM-13. */
    @Bean
    public OtpCodeGenerator otpCodeGenerator() {
        return new SecureRandomOtpCodeGenerator(new SecureRandom());
    }

    /** HMAC key built from JWT_SECRET. Source: P14. */
    private static SecretKey signingKey(AuthProperties properties) {
        return new SecretKeySpec(properties.jwtKeyBytes(), HMAC_SHA256);
    }
}
