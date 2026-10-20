package vn.unipass.clearing.config;

import org.springframework.security.core.AuthenticationException;
import vn.unipass.clearing.domain.error.AuthError;

/** Carries a session rule failure through Spring Security to the entry point. Source: SPECS P19. */
public class SessionRejected extends AuthenticationException {

    private final transient AuthError reason;

    /** Wraps the domain failure, such as SessionReplaced. Source: P19. */
    public SessionRejected(AuthError reason) {
        super(reason.getMessage());
        this.reason = reason;
    }

    /** The domain failure to report. Source: P19. */
    public AuthError reason() {
        return reason;
    }
}
