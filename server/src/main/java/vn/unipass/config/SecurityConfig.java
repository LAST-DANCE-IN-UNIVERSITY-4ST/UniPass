package vn.unipass.config;

import java.time.Clock;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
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

    // Login, sign-up, OTP and password-reset calls happen before a session exists (srs-01 UP-IAM-13, 18, 21).
    static String[] PUBLIC_ENDPOINTS = {
            "/api/v1/auth/login",
            "/api/v1/auth/login/**",
            "/api/v1/auth/register",
            "/api/v1/auth/register/**",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/forgot-password/**",
            "/api/v1/auth/reset-password",
            "/api/v1/auth/csrf",
            "/api/v1/fares/**",
            "/api/v1/transit/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/actuator/**"
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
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
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .anyRequest().authenticated())
                // Runs after the session's security context is loaded and after CORS headers are set.
                .addFilterAfter(new SessionCheckFilter(authProperties.sessionLifetime(), clock,
                        currentUserService, userSessionService, restSecurityErrorHandler), CorsFilter.class);

        return http.build();
    }

    // Only the web origins in CORS_ALLOWED_ORIGINS may send the session cookie (UNI-13 Q73).
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration corsConfiguration = new CorsConfiguration();
        corsConfiguration.setAllowedOrigins(authProperties.corsAllowedOrigins());
        corsConfiguration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        corsConfiguration.setAllowedHeaders(List.of("*"));
        corsConfiguration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfiguration);
        return source;
    }
}
