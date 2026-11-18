package vn.unipass.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.SystemLogService;

/**
 * Security errors in the ApiResponse envelope: 401 without a valid session, 403 for a missing permission
 * or CSRF token. Source: srs-01 UP-IAM-04, UP-IAM-14.
 */
@Component
@RequiredArgsConstructor
public class RestSecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final SystemLogService systemLogService;

    // Rejects a request without a session, with a fake session ID, or with an expired session (UP-IAM-14).
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        write(response, ErrorCode.UNAUTHENTICATED);
    }

    // Rejects a call the caller's roles do not allow, or a state-changing call without a valid CSRF token.
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        String uri = request.getRequestURI();
        if (!uri.contains("/system-logs")) {
            systemLogService.log("System", "accessDenied", "WARN", request.getMethod() + " " + uri);
        }
        write(response, ErrorCode.UNAUTHORIZED);
    }

    // Writes an error body with the HTTP status of the error code; also used by the session check filter.
    public void write(HttpServletResponse response, ErrorCode errorCode) throws IOException {
        response.setStatus(errorCode.getStatusCode().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.failure(errorCode)));
        response.flushBuffer();
    }
}
