package vn.unipass.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME = "sessionCookie";
    private static final String ERROR_SCHEMA = "ErrorResponse";

    /** Describes the API once: title, session-cookie scheme (UNI-13 Q72), module tags, and the shared error body. */
    @Bean
    public OpenAPI customOpenAPI() {
        Schema<?> errorBody = new ObjectSchema()
                .description("Body of every failed call. `code` repeats the HTTP status. `message` comes from ErrorCode.")
                .addProperty("code", new IntegerSchema().example(400).description("HTTP status code"))
                .addProperty("message", new StringSchema().example("Invalid request"));

        return new OpenAPI()
                .info(new Info()
                        .title("UniPass Public Transport Fare API")
                        .version("1.0.0")
                        .description("""
                                Hanoi account-based ticketing and revenue settlement API.

                                Money is an integer number of VND. Distance is an integer number of metres.
                                Every response uses the envelope `{ code, message, data }`; `code` equals the HTTP status.
                                Modules: **Thu** (Collect: fare, wallet, ticket), **Đo** (Measure: route, passenger, ride), **Chia & Duyệt** (Clearing: auth, settlement).

                                Login keeps a server-side session in the `SESSION` cookie (HttpOnly). Every POST, PUT, PATCH and DELETE,
                                login included, sends the `XSRF-TOKEN` cookie value back in the `X-XSRF-TOKEN` header; call `GET /auth/csrf` first.
                                """))
                .servers(List.of(new Server().url("/").description("Same origin as this page")))
                .tags(List.of(
                        new Tag().name("Auth").description("Chia & Duyệt (Clearing): session login, staff email OTP, passenger sign-up, password reset, current user"),
                        new Tag().name("Fare").description("Thu (Collect): fare quote from mode and distance"),
                        new Tag().name("Wallet").description("Thu (Collect): balance and top-up"),
                        new Tag().name("FareMedium").description("Thu (Collect): the rider's cards and the 30-second QR of the virtual card"),
                        new Tag().name("TicketOrder").description("Thu (Collect): place a ticket order, pay it from the wallet, receive the tickets"),
                        new Tag().name("PassengerTicket").description("Thu (Collect): the rider's own purchased tickets"),
                        new Tag().name("SettlementRun").description("Chia & Duyệt (Clearing): open, calculate and read a monthly settlement run"),
                        new Tag().name("OperatorStatement").description("Chia & Duyệt (Clearing): confirm, dispute, read operator statements and manage dispute evidence"),
                        new Tag().name("SettlementTask").description("Chia & Duyệt (Clearing): the work waiting for the caller, by role"),
                        new Tag().name("Network").description("Đo (Measure): seeded routes, stops and AFC devices"),
                        new Tag().name("Tap").description("Đo (Measure): gate tap-in and tap-out"),
                        new Tag().name("Fraud").description("Đo (Measure): fraud alerts from tap rules"),
                        new Tag().name("Passenger").description("Đo (Measure): passenger profile for entitlements"),
                        new Tag().name("Ride").description("Đo (Measure): the logged-in passenger's own ride history"),
                        new Tag().name("Identity").description("Đo (Measure): counter identity verification via ID photo"),
                        new Tag().name("Entitlement").description("Đo (Measure): entitlement application and staff review")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME))
                .components(new Components()
                        .addSchemas(ERROR_SCHEMA, errorBody)
                        .addSecuritySchemes(SECURITY_SCHEME,
                                new SecurityScheme()
                                        .name("SESSION")
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.COOKIE)
                                        .description("Server-side session cookie set by a successful login (srs-01 UP-IAM-14).")));
    }

    /**
     * Adds the failures every call can have, so a controller only documents its own business errors
     * (404, 409, 422). A public endpoint marks itself with an empty @SecurityRequirements and gets no 401/403.
     */
    @Bean
    public OperationCustomizer commonErrorResponses() {
        return (operation, handlerMethod) -> {
            boolean publicEndpoint = operation.getSecurity() != null && operation.getSecurity().isEmpty();
            boolean hasInput = operation.getRequestBody() != null
                    || (operation.getParameters() != null && !operation.getParameters().isEmpty());
            if (hasInput) {
                addIfAbsent(operation.getResponses(), "400", "Invalid request: validation failed");
            }
            if (!publicEndpoint) {
                addIfAbsent(operation.getResponses(), "401", "Not logged in, or the session is missing or expired (UNAUTHENTICATED)");
                addIfAbsent(operation.getResponses(), "403", "The caller is not allowed to do this, must change the password first, or sent no valid CSRF token");
            }
            addIfAbsent(operation.getResponses(), "500", "Unexpected server error");
            return operation;
        };
    }

    private static void addIfAbsent(io.swagger.v3.oas.models.responses.ApiResponses responses, String status, String description) {
        if (responses.containsKey(status)) {
            return;
        }
        Schema<?> ref = new Schema<>().$ref("#/components/schemas/" + ERROR_SCHEMA);
        responses.addApiResponse(status, new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json", new MediaType().schema(ref))));
    }

    /** Whole API in one list. */
    @Bean
    public GroupedOpenApi allGroup(@Value("${api.base-path}") String base) {
        return GroupedOpenApi.builder().group("0-all").displayName("All").pathsToMatch(base + "/**").build();
    }

    /** Collect (Thu): fare and wallet. Add the new path prefix here when a Thu API ships. */
    @Bean
    public GroupedOpenApi collectGroup(@Value("${api.base-path}") String base) {
        return GroupedOpenApi.builder().group("1-thu").displayName("Collect (Thu)")
                .pathsToMatch(base + "/fares/**", base + "/wallets/**", base + "/fare-media/**", base + "/ticket-orders/**",
                        base + "/physical-card-requests/**", base + "/transit-accounts/**", base + "/ticket-recommendations/**",
                        base + "/passenger-tickets/**", base + "/refund-receipts/**")
                .build();
    }

    /** Measure (Đo): network and rides. Add the new path prefix here when a Đo API ships. */
    @Bean
    public GroupedOpenApi measureGroup(@Value("${api.base-path}") String base) {
        return GroupedOpenApi.builder().group("2-do").displayName("Measure (Đo)")
                .pathsToMatch(base + "/transit/**", base + "/routes/**", base + "/stops/**", base + "/timetables/**",
                        base + "/metro-timetables/**", base + "/afc-devices/**", base + "/afc/**", base + "/journeys/**",
                        base + "/taps/**", base + "/fraud-alerts/**", base + "/passengers/**", base + "/rides/**",
                        base + "/entitlement-types/**", base + "/entitlements/**", base + "/identities/**",
                        base + "/dashboard/**", base + "/ai-models/**")
                .build();
    }

    /** Clearing (Chia & Duyệt): auth and clearing. Add the new path prefix here when a Chia & Duyệt API ships. */
    @Bean
    public GroupedOpenApi clearingGroup(@Value("${api.base-path}") String base) {
        return GroupedOpenApi.builder().group("3-chia-duyet").displayName("Clearing (Chia & Duyệt)")
                .pathsToMatch(base + "/auth/**", base + "/settlement-runs/**", base + "/operator-statements/**",
                        base + "/settlement-tasks/**", base + "/system-logs/**", base + "/notifications/**").build();
    }
}
