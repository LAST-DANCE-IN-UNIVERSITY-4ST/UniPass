package vn.unipass.clearing.config;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.CurrentSession;
import vn.unipass.clearing.application.usecase.SessionUser;

/** CurrentSession read from Spring Security's context. Source: docs/specs/architecture/03-giao-dien-module.md §2. */
@Component
public class SecurityContextCurrentSession implements CurrentSession {

    /** The user that SessionJwtConverter stored for this request. Source: SPECS P20. */
    @Override
    public Optional<SessionUser> user() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof SessionAuthentication session) {
            return Optional.of(session.user());
        }
        return Optional.empty();
    }
}
