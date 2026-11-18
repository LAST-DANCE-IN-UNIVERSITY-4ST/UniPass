package vn.unipass.service.calculator;

import java.util.Optional;
import vn.unipass.enums.NotificationChannel;

/**
 * Whether a channel is on for a passenger. IN_APP is always on; any other channel is on unless the passenger turned it off.
 * Pure logic, no Spring state, no I/O. Source: .vibe/UNI-81/SPECS.md Q10 R (1), (3); docs/database/09-dispute-notification-report.md §4.6.
 */
public final class NotificationChannelPolicy {

    private NotificationChannelPolicy() {
    }

    /** IN_APP is true; others follow the stored IsEnabled, and true when the passenger has no row. Source: UNI-81 Q10 (1), (3). */
    public static boolean isEnabled(NotificationChannel channel, Optional<Boolean> storedEnabled) {
        return channel == NotificationChannel.IN_APP || storedEnabled.orElse(true);
    }

    /** Only EMAIL can be switched by the passenger (IN_APP always arrives; the rest are not built). Source: UNI-81 Q10 (3). */
    public static boolean isConfigurable(NotificationChannel channel) {
        return channel == NotificationChannel.EMAIL;
    }
}
