package vn.unipass.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.service.SystemLogService;

// Runs before Spring Boot's ProblemDetailsExceptionHandler (spring.mvc.problemdetails.enabled), so validation
// errors also come back as ApiResponse with an ErrorCode message (unipass-spring-boot rule; UNI-13 TEST T47, T54, T82).
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler {

    private final SystemLogService systemLogService;

    // A browser closed the notification stream (tab closed, page reloaded): nothing failed, and no response can be written any more,
    // so it is neither an error row in tblSystemLog nor an ERROR line in the console (UNI-90).
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleClientGone(AsyncRequestNotUsableException exception) {
        log.debug("Client closed the connection: {}", exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleUncategorizedException(Exception exception) {
        log.error("Uncategorized error: ", exception);
        remember("ERROR", "uncaught", path() + " " + exception.getClass().getSimpleName() + ": " + exception.getMessage()
                + where(exception));
        return buildResponse(ErrorCode.UNCATEGORIZED_EXCEPTION);
    }

    // Opening a POST-only path in the browser is GET; that is 405, not an uncategorized 500.
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodNotAllowed(HttpRequestMethodNotSupportedException exception) {
        log.warn("HTTP method not allowed: {} {}", exception.getMethod(), exception.getMessage());
        return buildResponse(ErrorCode.HTTP_METHOD_NOT_ALLOWED);
    }

    // Two writers changed the same row at once (for example an operator answers a statement while the system auto-confirms
    // it): the one that commits second gets 409 and reloads. Source: .vibe/UNI-73/REVIEW.md R4, answered "duyệt".
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Object>> handleOptimisticLock(
            ObjectOptimisticLockingFailureException exception) {
        log.warn("Concurrent update: {}", exception.getMessage());
        remember("WARN", "concurrentUpdate", path() + " " + exception.getMessage());
        return buildResponse(ErrorCode.CONCURRENT_UPDATE);
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Object>> handleAppException(AppException exception) {
        log.warn("Business error: [code: {}] {}", exception.getErrorCode().getCode(), exception.getMessage());
        if (exception.getErrorCode() != ErrorCode.UNAUTHENTICATED) {
            int status = exception.getErrorCode().getStatusCode().value();
            remember(status >= 500 ? "ERROR" : "WARN", exception.getErrorCode().name(),
                    path() + " " + exception.getMessage());
        }
        if (exception.getData() != null) {
            return ResponseEntity.status(exception.getErrorCode().getStatusCode())
                    .body(ApiResponse.failure(exception.getErrorCode(), exception.getMessage(), exception.getData()));
        }
        return ResponseEntity.status(exception.getErrorCode().getStatusCode())
                .body(ApiResponse.failure(exception.getErrorCode(), exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidation(MethodArgumentNotValidException exception) {
        var fieldError = exception.getFieldError();
        if (fieldError == null) {
            remember("WARN", "validation", path() + " missing field");
            return buildResponse(ErrorCode.INVALID_KEY);
        }

        String enumKey = fieldError.getDefaultMessage();
        ErrorCode errorCode = ErrorCode.INVALID_KEY;
        Map<String, Object> attributes = null;

        try {
            if (enumKey != null) {
                errorCode = ErrorCode.valueOf(enumKey);
            }
            var validationErrors = exception.getBindingResult().getAllErrors();
            if (!validationErrors.isEmpty()) {
                var constraintViolation = validationErrors.get(0).unwrap(ConstraintViolation.class);
                @SuppressWarnings("unchecked")
                Map<String, Object> attrs = (Map<String, Object>) constraintViolation.getConstraintDescriptor().getAttributes();
                attributes = attrs;
            }
        } catch (IllegalArgumentException e) {
            log.warn("Validation error key '{}' not mapped to ErrorCode enum, using default message", enumKey);
            remember("WARN", "validation", path() + " " + fieldError.getField());
            return ResponseEntity.status(ErrorCode.INVALID_KEY.getStatusCode())
                    .body(ApiResponse.failure(ErrorCode.INVALID_KEY, fieldError.getField() + ": " + fieldError.getDefaultMessage()));
        }

        String message = errorCode.getMessage();
        if (Objects.nonNull(attributes)) {
            message = mapAttribute(message, attributes);
        }
        remember("WARN", "validation", path() + " " + fieldError.getField() + " " + message);
        return buildResponse(errorCode, message);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleAccessDeniedException(AccessDeniedException exception) {
        remember("WARN", "accessDenied", path());
        return buildResponse(ErrorCode.UNAUTHORIZED);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        log.error("Type Mismatch error: {}", exception.getMessage());
        remember("WARN", "typeMismatch", path() + " " + exception.getName());
        return buildResponse(ErrorCode.INVALID_KEY, "Kiểu dữ liệu tham số không hợp lệ: " + exception.getName());
    }

    // A body that is not valid JSON, or a number where an integer is required (1000.5), is a 400, not a 500 (UNI-24 D6).
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleUnreadableBody(HttpMessageNotReadableException exception) {
        log.warn("Unreadable request body: {}", exception.getMessage());
        remember("WARN", "unreadableBody", path());
        return buildResponse(ErrorCode.INVALID_KEY, "Nội dung yêu cầu không đúng định dạng hoặc sai kiểu dữ liệu");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Object>> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException exception) {
        log.warn("Uploaded file exceeds server multipart limit: {}", exception.getMessage());
        remember("WARN", "uploadTooLarge", path());
        return buildResponse(ErrorCode.EVIDENCE_FILE_SIZE_EXCEEDED);
    }

    private void remember(String level, String method, String detail) {
        try {
            if (skipCurrentRequest()) {
                return;
            }
            String text = detail == null ? "" : detail.replaceAll("\\s+", " ").trim();
            if (text.isEmpty()) {
                text = method;
            }
            if (text.length() > 12000) {
                text = text.substring(0, 12000);
            }
            systemLogService.log("System", method, level, text);
        } catch (Exception exception) {
            log.warn("Could not store system error log: {}", exception.getMessage());
        }
    }

    private static boolean skipCurrentRequest() {
        String uri = currentRequest() == null ? "" : currentRequest().getRequestURI();
        return uri.contains("/system-logs");
    }

    private static String path() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return "";
        }
        return request.getMethod() + " " + request.getRequestURI();
    }

    private static HttpServletRequest currentRequest() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        return attributes.getRequest();
    }

    private static String where(Exception exception) {
        StringBuilder frames = new StringBuilder();
        int kept = 0;
        for (StackTraceElement frame : exception.getStackTrace()) {
            if (!frame.getClassName().startsWith("vn.unipass.")) {
                continue;
            }
            frames.append(" @ ")
                    .append(frame.getClassName())
                    .append('.')
                    .append(frame.getMethodName())
                    .append(':')
                    .append(frame.getLineNumber());
            if (++kept >= 8) {
                break;
            }
        }
        return frames.toString();
    }

    private String mapAttribute(String message, Map<String, Object> attributes) {
        for (Map.Entry<String, Object> entry : attributes.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (value instanceof String || value instanceof Number) {
                message = message.replace("{" + key + "}", String.valueOf(value));
            }
        }
        return message;
    }

    private ResponseEntity<ApiResponse<Object>> buildResponse(ErrorCode errorCode) {
        return ResponseEntity.status(errorCode.getStatusCode())
                .body(ApiResponse.failure(errorCode));
    }

    private ResponseEntity<ApiResponse<Object>> buildResponse(ErrorCode errorCode, String message) {
        return ResponseEntity.status(errorCode.getStatusCode())
                .body(ApiResponse.failure(errorCode, message));
    }
}
