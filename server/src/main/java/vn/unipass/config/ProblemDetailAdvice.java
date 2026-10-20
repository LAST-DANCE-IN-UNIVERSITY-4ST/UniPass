package vn.unipass.config;

import java.net.URI;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import vn.unipass.clearing.domain.error.AuthError;

/** The one place that turns domain errors into HTTP; Spring's handler still covers validation errors (400). Source: rule unipass-spring-boot (Web), SPECS P18. */
@RestControllerAdvice
public class ProblemDetailAdvice extends ResponseEntityExceptionHandler {

    static final String CONCURRENT_UPDATE_DETAIL = "Yêu cầu bị xử lý trùng, hãy thử lại";

    /** Maps a login or permission rule failure to its problem response. Source: P18. */
    @ExceptionHandler(AuthError.class)
    public ResponseEntity<ProblemDetail> handleAuthError(AuthError error) {
        ProblemDetail problem = AuthProblems.toProblem(error);
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    /** Two requests changed the same row at once; the loser gets 409 instead of 500, without a stack trace. Source: SPECS §4.12 (B48, Q-A58). */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> handleConcurrentUpdate(OptimisticLockingFailureException error) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, CONCURRENT_UPDATE_DETAIL);
        problem.setType(URI.create("about:blank"));
        problem.setProperty(AuthProblems.CODE, "CONCURRENT_UPDATE");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }
}
