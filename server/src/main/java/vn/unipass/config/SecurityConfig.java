package vn.unipass.config;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import vn.unipass.security.RestSecurityErrorHandler;
import vn.unipass.security.SessionCheckFilter;
import vn.unipass.security.SpaCsrfTokenRequestHandler;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.UserSessionService;

/**
 * HTTP security with server-side sessions instead of JWT: CSRF on, CORS limited to .env origins,
 * session age and effective-role checks on every request.
 * Source: srs-01 UP-IAM-04, UP-IAM-09, UP-IAM-14, UP-IAM-23, UP-IAM-24; UNI-13 Q72, Q73.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SecurityConfig {

    SecurityContextRepository securityContextRepository;
    RestSecurityErrorHandler restSecurityErrorHandler;
    CurrentUserService currentUserService;
    UserSessionService userSessionService;
    AuthProperties authProperties;
    Clock clock;

    // Resource paths under the API base path (API_BASE_PATH in .env). Login, sign-up, OTP and password-reset
    // calls happen before a session exists (srs-01 UP-IAM-13, 18, 21).
    static String[] PUBLIC_API_RESOURCES = {
            "/auth/login",
            "/auth/login/**",
            "/auth/register",
            "/auth/register/**",
            "/auth/forgot-password",
            "/auth/forgot-password/**",
            "/auth/reset-password",
            "/auth/csrf",
            "/fares/**",
            "/transit/**",
            "/physical-card-requests",
            "/physical-card-requests/**",
            "/routes/**",
            "/stops/**",
            "/journeys/**",
            "/timetables",
            "/timetables/**",
            "/metro-timetables",
            "/metro-timetables/**",
            "/afc-devices/**",
            // ZaloPay calls these without a session. The callback is checked with key2 (UNI-79).
            "/payments/zalopay/return",
            "/payments/zalopay/callback"
    };

    static String[] PUBLIC_TOOLING = {
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/actuator/**"
    };

    /** Builds the public path list: API resources get the configured base path, tooling paths stay as they are. */
    private static String[] publicEndpoints(String apiBasePath) {
        return Stream.concat(
                        Arrays.stream(PUBLIC_API_RESOURCES).map(resource -> apiBasePath + resource),
                        Arrays.stream(PUBLIC_TOOLING))
                .toArray(String[]::new);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, @Value("${api.base-path}") String apiBasePath) throws Exception {
        http.csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                        .ignoringRequestMatchers(apiBasePath + "/payments/zalopay/callback"))
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                // An anonymous request must not create a session row (tblUserSession holds logged-in users only).
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(restSecurityErrorHandler)
                        .accessDeniedHandler(restSecurityErrorHandler))
                .authorizeHttpRequests(request -> request
                        .requestMatchers(publicEndpoints(apiBasePath)).permitAll()
                        .anyRequest().authenticated())
                // Runs after the session's security context is loaded and after CORS headers are set.
                .addFilterAfter(new SessionCheckFilter(authProperties.sessionLifetime(), clock,
                        currentUserService, userSessionService, restSecurityErrorHandler, apiBasePath), CorsFilter.class);

        return http.build();
    }

    // Only the web origins in CORS_ALLOWED_ORIGINS may send the session cookie (UNI-13 Q73).
    // A value containing "*" must use allowedOriginPatterns: allowedOrigins("*") plus
    // allowCredentials throws 500. The same call accepts a LAN pattern such as http://10.110.*:3000.
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration corsConfiguration = new CorsConfiguration();
        List<String> origins = authProperties.corsAllowedOrigins();
        boolean needsPatterns = origins.stream().anyMatch(origin -> origin != null && origin.contains("*"));
        if (needsPatterns) {
            corsConfiguration.setAllowedOriginPatterns(origins);
        } else {
            corsConfiguration.setAllowedOrigins(origins);
        }
        corsConfiguration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        corsConfiguration.setAllowedHeaders(List.of("*"));
        corsConfiguration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfiguration);
        return source;
    }
}
