package vn.unipass.clearing.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sign-in, password reset and registration are open; every other path needs a valid bearer token. Health stays open for the container check,
 * and the Swagger pages are open when enabled. Source: srs-01 UP-IAM-14, UP-IAM-17, SPECS P10, P19, Q-A25.
 */
@Configuration
public class SecurityConfig {

    private static final String[] OPEN_POSTS = {
        "/auth/sign-in",
        "/auth/sign-in/verify",
        "/auth/password-resets",
        "/auth/password-resets/verify",
        "/auth/password-resets/confirm",
        "/auth/registrations",
        "/auth/registrations/verify"
    };

    /** Swagger pages; they exist only when SWAGGER_ENABLED=true, otherwise these paths are 404. Source: SPECS Q-A25. */
    private static final String[] API_DOCS = {
        "/v3/api-docs",
        "/v3/api-docs/**",
        "/swagger-ui.html",
        "/swagger-ui/**"
    };

    /** Stateless filter chain: JWT resource server with the session converter and the problem entry point. Source: UP-IAM-14, P19. */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionJwtConverter sessionConverter,
            ProblemAuthenticationEntryPoint entryPoint) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, OPEN_POSTS).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers(API_DOCS).permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(sessionConverter))
                        .authenticationEntryPoint(entryPoint))
                .exceptionHandling(e -> e.authenticationEntryPoint(entryPoint));
        return http.build();
    }
}
