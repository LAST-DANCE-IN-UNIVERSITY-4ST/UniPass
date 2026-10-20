package vn.unipass.clearing.application.port;

import java.util.Optional;
import vn.unipass.clearing.application.usecase.SessionUser;

/** The session of the request being served. Source: docs/specs/architecture/03-giao-dien-module.md §2 (AuthZ). */
public interface CurrentSession {

    /** The signed-in user of this request, empty when there is none. Source: 03-giao-dien-module.md §2. */
    Optional<SessionUser> user();
}
