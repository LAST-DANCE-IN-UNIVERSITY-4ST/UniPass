package vn.unipass.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    // Users authenticate with the SESSION cookie, not a bearer token (srs-01 UP-IAM-14, UNI-13 Q72).
    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "sessionCookie";
        return new OpenAPI()
                .info(new Info()
                        .title("UniPass Public Transport Fare API")
                        .version("1.0.0")
                        .description("Hanoi Account-Based Ticketing & Revenue Settlement API"))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name("SESSION")
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.COOKIE)));
    }
}
