package vn.unipass.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.unipass.config.SessionConfig;
import vn.unipass.domain.auth.SessionLifetime;
import vn.unipass.enums.SessionRevokeReason;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.CurrentUserService.EffectiveAccess;
import vn.unipass.service.UserSessionService;

/**
 * Checks every request that carries a session, in this order:
 * (1) absolute age: staff 8 hours, passenger 30 days from creation, which Spring Session does not enforce;
 * (2) account still ACTIVE, otherwise every session of the user is deleted;
 * (3) authorities = ROLE_<RoleCode> and permission codes of the role grants valid now;
 * (4) while MustChangePassword is true, only change-password and logout are allowed.
 * Source: srs-01 UP-IAM-04, UP-IAM-09, UP-IAM-23, UP-IAM-24, UP-IAM-25, UP-IAM-27; docs/database/01-iam-rbac.md §4.4, §6.
 */
@Slf4j
@RequiredArgsConstructor
public class SessionCheckFilter extends OncePerRequestFilter {

    // srs-01 UP-IAM-23: the only calls allowed before the first password change, under API_BASE_PATH.
    private static final Set<String> MUST_CHANGE_PASSWORD_ALLOWED = Set.of("/auth/change-password", "/auth/logout");

    private final SessionLifetime sessionLifetime;
    private final Clock clock;
    private final CurrentUserService currentUserService;
    private final UserSessionService userSessionService;
    private final RestSecurityErrorHandler errorHandler;
    private final String apiBasePath;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isPastMaximumLifetime(request)) {
            errorHandler.write(response, ErrorCode.UNAUTHENTICATED);
            return;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            chain.doFilter(request, response);
            return;
        }

        Optional<EffectiveAccess> access = currentUserService.loadEffectiveAccess(user.userAccountId());
        if (access.isEmpty() || access.get().status() != UserAccountStatus.ACTIVE) {
            log.warn("[SessionCheckFilter] Account {} is no longer active, ending its sessions", user.userAccountId());
            userSessionService.endCurrentSession(request);
            userSessionService.revokeAll(user.userAccountId(), SessionRevokeReason.ACCOUNT_DISABLED, null);
            errorHandler.write(response, ErrorCode.UNAUTHENTICATED);
            return;
        }

        applyEffectiveAuthorities(user, access.get());

        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (access.get().mustChangePassword() && !isAllowedBeforePasswordChange(path)) {
            errorHandler.write(response, ErrorCode.PASSWORD_CHANGE_REQUIRED);
            return;
        }
        chain.doFilter(request, response);
    }

    // True for change-password and logout under API_BASE_PATH, the only calls open while MustChangePassword is set (UP-IAM-23).
    private boolean isAllowedBeforePasswordChange(String path) {
        return path.startsWith(apiBasePath)
                && MUST_CHANGE_PASSWORD_ALLOWED.contains(path.substring(apiBasePath.length()));
    }

    // Deletes the session when its CREATION_TIME is past the limit, even if it is in use (UP-IAM-23 (3), UP-IAM-24).
    private boolean isPastMaximumLifetime(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object userType = session == null ? null : session.getAttribute(SessionConfig.USER_TYPE_ATTRIBUTE);
        if (!(userType instanceof String type)) {
            return false;
        }
        Instant createdAt = Instant.ofEpochMilli(session.getCreationTime());
        if (!sessionLifetime.isExpired(createdAt, UserType.valueOf(type), clock.instant())) {
            return false;
        }
        log.info("[SessionCheckFilter] {} session reached its maximum lifetime", type);
        session.invalidate();
        SecurityContextHolder.clearContext();
        return true;
    }

    // A fresh context for this request only; the session keeps the principal without authorities (UP-IAM-04, UP-IAM-09).
    private static void applyEffectiveAuthorities(AuthenticatedUser user, EffectiveAccess access) {
        List<GrantedAuthority> authorities = Stream.concat(
                        access.roleCodes().stream().map(code -> "ROLE_" + code),
                        access.permissionCodes().stream())
                .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, authorities));
        SecurityContextHolder.setContext(context);
    }
}
