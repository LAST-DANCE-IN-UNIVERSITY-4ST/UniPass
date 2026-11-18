package vn.unipass.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.unipass.service.SystemLogService;

/**
 * One system-log row per request: the person, then every JPA member and JDBC column touched.
 * Runs inside the security filter so the session is still present when the row is written.
 */
@Component
@Order(0)
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RequestEntityDebugFilter extends OncePerRequestFilter {

    SystemLogService systemLogService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI().toLowerCase(Locale.ROOT);
        return uri.contains("/system-logs") || uri.contains("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        DebugEntityBuffer.start();
        Throwable failure = null;
        try {
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException exception) {
            failure = exception;
            throw exception;
        } finally {
            String dump = DebugEntityBuffer.drain();
            if (!dump.isBlank() || failure != null) {
                int status = response.getStatus();
                String level = status >= 500 || failure != null ? "ERROR" : status >= 400 ? "WARN" : "INFO";
                String path = request.getRequestURI();
                if (request.getQueryString() != null && !request.getQueryString().isBlank()) {
                    path = path + "?" + request.getQueryString();
                }
                String message = request.getMethod() + " " + path + " status=" + status;
                if (failure != null) {
                    message = message + " lỗi=" + failure.getClass().getSimpleName() + ": " + failure.getMessage();
                }
                if (!dump.isBlank()) {
                    message = message + "\n" + dump;
                }
                systemLogService.log("HttpTrace", request.getMethod().toLowerCase(Locale.ROOT), level, message);
            }
        }
    }
}
