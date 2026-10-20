package vn.unipass.config;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import vn.unipass.clearing.domain.error.AuthError;

/** The one place that turns domain errors into HTTP; Spring's handler still covers validation errors (400). Source: rule unipass-spring-boot (Web), SPECS P18. */
@RestControllerAdvice
public class ProblemDetailAdvice extends ResponseEntityExceptionHandler {

    /** Maps a login or permission rule failure to its problem response. Source: P18. */
    @ExceptionHandler(AuthError.class)
    public ResponseEntity<ProblemDetail> handleAuthError(AuthError error) {
        ProblemDetail problem = AuthProblems.toProblem(error);
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }
}
