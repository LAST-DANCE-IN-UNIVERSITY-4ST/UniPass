package vn.unipass.clearing.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import vn.unipass.config.AuthProblems;

/** Writes a missing, invalid, expired or replaced token as an RFC 9457 problem. Source: srs-01 UP-IAM-14, SPECS P18, P19. */
@Component
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    /** Wires Boot's ObjectMapper, which knows ProblemDetail. Source: rule unipass-spring-boot (Web). */
    public ProblemAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** A session rule failure keeps its own problem (e.g. SESSION_REPLACED); any other token failure is 401 sign-in-again. Source: UP-IAM-14, P19. */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        ProblemDetail problem;
        if (exception instanceof SessionRejected rejected) {
            problem = AuthProblems.toProblem(rejected.reason());
        } else {
            problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                    "Phiên đăng nhập không hợp lệ hoặc đã hết hạn, hãy đăng nhập lại");
            problem.setProperty(AuthProblems.CODE, "TOKEN_INVALID");
        }
        response.setStatus(problem.getStatus());
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
