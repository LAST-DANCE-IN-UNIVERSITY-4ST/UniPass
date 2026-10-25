package vn.unipass.service.impl;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import vn.unipass.config.AuthProperties;
import vn.unipass.config.SessionConfig;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.SessionRevokeReason;
import vn.unipass.enums.UserType;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.UserSessionService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserSessionServiceImpl implements UserSessionService {

    FindByIndexNameSessionRepository<? extends Session> sessionRepository;
    SecurityContextRepository securityContextRepository;
    CurrentUserService currentUserService;
    AuthProperties authProperties;
    SystemLogService systemLogService;

    // Creates the session after a successful login: new session ID, principal = UserAccountId (UP-IAM-14).
    // Staff: one session (old ones deleted, NEW_LOGIN), 30-minute idle timeout, cookie without Max-Age (UP-IAM-23).
    // Passenger: no session limit, lifetime as idle interval and as cookie Max-Age (UP-IAM-24, Q47, Q74).
    @Override
    public void startSession(UserAccount account, HttpServletRequest request, HttpServletResponse response) {
        UUID userId = account.getUserAccountId();
        UserType userType = account.getUserType();
        log.info("[UserSessionService.startSession] Starting {} session for user: {}", userType, userId);

        if (userType == UserType.STAFF) {
            revokeAll(userId, SessionRevokeReason.NEW_LOGIN, null);
        }

        HttpSession previous = request.getSession(false);
        if (previous != null) {
            previous.invalidate();
        }
        HttpSession session = request.getSession(true);
        Duration interval = userType == UserType.PASSENGER
                ? authProperties.passengerSessionMaxLifetime()
                : authProperties.staffSessionIdleTimeout();
        int seconds = Math.toIntExact(interval.toSeconds());
        session.setMaxInactiveInterval(seconds);
        session.setAttribute(SessionConfig.USER_TYPE_ATTRIBUTE, userType.name());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthenticatedUser(userId, userType), null, List.of()));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        if (userType == UserType.PASSENGER) {
            request.setAttribute(SessionConfig.PERSISTENT_COOKIE_MAX_AGE_ATTRIBUTE, seconds);
        }

        log.info("[UserSessionService.startSession] Session started for user: {}", userId);
        systemLogService.log("UserSessionService", "startSession", "INFO",
                "Session started for user " + userId + ", type=" + userType);
    }

    // Ends the session of this request and clears the security context; returns the owner if there was one.
    @Override
    public Optional<UUID> endCurrentSession(HttpServletRequest request) {
        Optional<UUID> owner = currentUserService.currentUser().map(AuthenticatedUser::userAccountId);
        log.info("[UserSessionService.endCurrentSession] Ending current session of user: {}", owner.orElse(null));
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return owner;
    }

    // Deletes every session of the user except keepSessionId, found by PRINCIPAL_NAME, and logs the reason
    // to tblSystemLog because the library deletes the row (UP-IAM-25, 01 §4.4).
    @Override
    public int revokeAll(UUID userAccountId, SessionRevokeReason reason, String keepSessionId) {
        log.info("[UserSessionService.revokeAll] Revoking sessions of user {} for reason {}", userAccountId, reason);
        Map<String, ? extends Session> sessions = sessionRepository.findByPrincipalName(userAccountId.toString());
        List<String> toDelete = sessions.keySet().stream()
                .filter(sessionId -> !sessionId.equals(keepSessionId))
                .toList();
        toDelete.forEach(sessionRepository::deleteById);
        if (!toDelete.isEmpty()) {
            systemLogService.log("UserSessionService", "revokeAll", "INFO",
                    "Revoked " + toDelete.size() + " session(s) of user " + userAccountId + ", reason=" + reason);
        }
        log.info("[UserSessionService.revokeAll] Revoked {} session(s) of user {}", toDelete.size(), userAccountId);
        return toDelete.size();
    }
}
