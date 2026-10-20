package vn.unipass.config;

import java.net.URI;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import vn.unipass.clearing.domain.error.AccountDisabled;
import vn.unipass.clearing.domain.error.AccountLocked;
import vn.unipass.clearing.domain.error.AccountPending;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.ContactTaken;
import vn.unipass.clearing.domain.error.IdentifierTaken;
import vn.unipass.clearing.domain.error.InvalidEmail;
import vn.unipass.clearing.domain.error.InvalidProfile;
import vn.unipass.clearing.domain.error.MethodAlreadyLinked;
import vn.unipass.clearing.domain.error.NotAPassenger;
import vn.unipass.clearing.domain.error.ProfileNotFound;
import vn.unipass.clearing.domain.error.InvalidPhoneNumber;
import vn.unipass.clearing.domain.error.NotSignedIn;
import vn.unipass.clearing.domain.error.OtpExpired;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.error.OtpResendTooSoon;
import vn.unipass.clearing.domain.error.OtpWrong;
import vn.unipass.clearing.domain.error.PermissionDenied;
import vn.unipass.clearing.domain.error.ResetTokenInvalid;
import vn.unipass.clearing.domain.error.RoleAssignmentRejected;
import vn.unipass.clearing.domain.error.SessionReplaced;
import vn.unipass.clearing.domain.error.WeakPassword;
import vn.unipass.clearing.domain.error.WrongPassword;

/** Maps each login rule failure to an RFC 9457 problem; the body has no stack trace or SQL. Source: SPECS P18, Q-A19, rule unipass-backend (Errors). */
public final class AuthProblems {

    public static final String CODE = "code";
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter LOCK_TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(VIETNAM);

    private AuthProblems() {
    }

    /** Builds the problem: status per P18, a stable code, the Vietnamese message, and the extra fields P18 names. Source: P18, Q-A19. */
    public static ProblemDetail toProblem(AuthError error) {
        return switch (error) {
            case WrongPassword e -> {
                ProblemDetail p = problem(HttpStatus.UNAUTHORIZED, "WRONG_PASSWORD", e);
                e.remainingAttempts().ifPresent(n -> p.setProperty("remainingAttempts", n));
                yield p;
            }
            case AccountLocked e -> {
                ProblemDetail p = problem(HttpStatus.LOCKED, "ACCOUNT_LOCKED", e);
                p.setDetail(e.getMessage() + ". Mở khóa lúc " + LOCK_TIME.format(e.lockedUntil()) + ".");
                p.setProperty("lockedUntil", e.lockedUntil().atZone(VIETNAM).toOffsetDateTime().toString());
                yield p;
            }
            case AccountPending e -> problem(HttpStatus.FORBIDDEN, "ACCOUNT_PENDING", e);
            case AccountDisabled e -> problem(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", e);
            case SessionReplaced e -> problem(HttpStatus.UNAUTHORIZED, "SESSION_REPLACED", e);
            case NotSignedIn e -> problem(HttpStatus.UNAUTHORIZED, "NOT_SIGNED_IN", e);
            case OtpWrong e -> {
                ProblemDetail p = problem(HttpStatus.BAD_REQUEST, "OTP_WRONG", e);
                p.setProperty("remainingAttempts", e.remainingAttempts());
                yield p;
            }
            case OtpExpired e -> problem(HttpStatus.BAD_REQUEST, "OTP_EXPIRED", e);
            case OtpNotPending e -> problem(HttpStatus.BAD_REQUEST, "OTP_NOT_PENDING", e);
            case OtpResendTooSoon e -> problem(HttpStatus.TOO_MANY_REQUESTS, "OTP_RESEND_TOO_SOON", e);
            case WeakPassword e -> problem(HttpStatus.BAD_REQUEST, "WEAK_PASSWORD", e);
            case InvalidPhoneNumber e -> problem(HttpStatus.BAD_REQUEST, "INVALID_PHONE_NUMBER", e);
            case IdentifierTaken e -> problem(HttpStatus.CONFLICT, "IDENTIFIER_TAKEN", e);
            case PermissionDenied e -> problem(HttpStatus.FORBIDDEN, "PERMISSION_DENIED", e);
            case RoleAssignmentRejected e -> problem(HttpStatus.UNPROCESSABLE_ENTITY, "ROLE_ASSIGNMENT_REJECTED", e);
            case InvalidEmail e -> problem(HttpStatus.BAD_REQUEST, "INVALID_EMAIL", e);
            case InvalidProfile e -> {
                ProblemDetail p = problem(HttpStatus.BAD_REQUEST, "INVALID_PROFILE", e);
                p.setProperty("field", e.field());
                yield p;
            }
            case ProfileNotFound e -> problem(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", e);
            case NotAPassenger e -> problem(HttpStatus.FORBIDDEN, "NOT_A_PASSENGER", e);
            case ContactTaken e -> problem(HttpStatus.CONFLICT, "CONTACT_TAKEN", e);
            case MethodAlreadyLinked e -> problem(HttpStatus.CONFLICT, "METHOD_ALREADY_LINKED", e);
            case ResetTokenInvalid e -> problem(HttpStatus.UNAUTHORIZED, "RESET_TOKEN_INVALID", e);
            default -> problem(HttpStatus.BAD_REQUEST, "AUTH_ERROR", error);
        };
    }

    /** A problem with status, title, message as detail, and the code property. Source: RFC 9457 §3. */
    private static ProblemDetail problem(HttpStatus status, String code, AuthError error) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, error.getMessage());
        p.setType(URI.create("about:blank"));
        p.setProperty(CODE, code);
        return p;
    }
}
