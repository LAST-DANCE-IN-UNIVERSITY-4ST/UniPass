package vn.unipass.clearing.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/** Unit behavior U22 of .vibe/UNI-13/TEST.md (Q24: a missing variable stops startup). */
class AuthPropertiesTest {

    private static final String KEY_32_BYTES = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String KEY_31_BYTES = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZQ==";

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Bind.class);

    @Test
    @DisplayName("U22 a missing token lifetime stops the context")
    void u22_missingTtlFails() {
        runner.withPropertyValues("unipass.auth.jwt-secret=" + KEY_32_BYTES)
                .run(context -> assertThat(context).hasFailed()); // Q24
    }

    @Test
    @DisplayName("U22 a 31-byte signing key stops the context")
    void u22_shortKeyFails() {
        runner.withPropertyValues("unipass.auth.jwt-secret=" + KEY_31_BYTES, "unipass.auth.access-token-ttl=15m",
                        "unipass.auth.password-reset-ttl=10m")
                .run(context -> assertThat(context).hasFailed()); // HS256 ≥ 256 bit
    }

    @Test
    @DisplayName("U22 a missing reset-token lifetime stops the context; with it the context starts")
    void u22_resetTtlIsRequired() {
        runner.withPropertyValues("unipass.auth.jwt-secret=" + KEY_32_BYTES, "unipass.auth.access-token-ttl=15m")
                .run(context -> assertThat(context).hasFailed()); // Q-A51
        runner.withPropertyValues("unipass.auth.jwt-secret=" + KEY_32_BYTES, "unipass.auth.access-token-ttl=15m",
                        "unipass.auth.password-reset-ttl=10m")
                .run(context -> assertThat(context.getBean(AuthProperties.class).passwordResetTtl())
                        .hasMinutes(10));
    }

    @Configuration
    @EnableConfigurationProperties(AuthProperties.class)
    static class Bind {
    }
}
