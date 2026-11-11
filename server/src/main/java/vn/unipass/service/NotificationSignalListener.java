package vn.unipass.service;

import java.util.UUID;

/** Receives the signal that an account has a new notification and pushes it to the open web streams. Source: .vibe/UNI-81/SPECS.md B7, Q14. */
public interface NotificationSignalListener {

    /** Called for every signal read from Redis. */
    void onSignal(UUID userAccountId);
}
