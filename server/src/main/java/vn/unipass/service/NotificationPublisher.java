package vn.unipass.service;

import java.util.Map;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;

/**
 * The interface other modules call to send a notification: one call after their business write, in the same transaction.
 * Source: docs/specs/architecture/03-giao-dien-module.md; .vibe/UNI-81/SPECS.md B12, B16, Q6.
 */
public interface NotificationPublisher {

    /** Turns one business event into the notification rows of every channel that is on; never throws a business error. Source: UNI-81 B4, B15, Q11. */
    void publish(NotificationEvent event);

    /** Sends the same staff event to every active account that holds the permission, for a queue whose owners are the holders. Source: UNI-81 B15, Q7. */
    void publishToPermissionHolders(String permissionCode, NotificationTemplateCode code, Map<String, String> text, Map<String, Object> payload);
}
