package vn.unipass.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI document of the API with the Bearer JWT scheme used by the Authorize button. Source: .vibe/UNI-13/SPECS.md §4.4 (B37, B38, Q-A26). */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    /** Title, English description, and the HTTP bearer (JWT) security scheme. Source: B37, B38, srs-01 UP-IAM-14. */
    @Bean
    public OpenAPI uniPassOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("UniPass API")
                        .version("0.1")
                        .description("""
                                UniPass backend API. Errors follow RFC 9457 (application/problem+json) with a stable `code` field.
                                Staff sign in with password then a mail OTP; passengers sign in with phone and password.
                                Use the access token with the Authorize button (Bearer).
                                """))
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Access token from /auth/sign-in or /auth/sign-in/verify. Lives 15 minutes.")));
    }
}
