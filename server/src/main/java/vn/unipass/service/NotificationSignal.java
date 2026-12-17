package vn.unipass.service;

import java.util.UUID;

/** Tells every running server that an account has a new notification. The signal holds only the account id. Source: .vibe/UNI-81/SPECS.md B7, Q13 (1). */
public interface NotificationSignal {

    /** Publishes the account id to the Redis channel; a Redis failure is logged and swallowed. Source: UNI-81 Q13 (2). */
    void send(UUID userAccountId);
}
