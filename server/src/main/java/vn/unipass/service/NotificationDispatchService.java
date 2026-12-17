package vn.unipass.service;

/** Sends due EMAIL notifications and removes old rows. Source: .vibe/UNI-81/SPECS.md B10, Q3 A, Q12. */
public interface NotificationDispatchService {

    /** Sends the EMAIL rows whose time has come, retrying failures by the Q12 rule; returns how many rows it handled. Source: UNI-81 Q12. */
    int dispatchDue();

    /** Deletes notifications older than the retention days; returns how many rows went. Source: UNI-81 B10, Q4 B. */
    int purgeExpired();
}
