package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.request.notification.UpdateNotificationPreferenceRequest;
import vn.unipass.dto.response.notification.NotificationPreferenceResponse;
import vn.unipass.enums.NotificationChannel;

/** A passenger's channel settings; staff have none and always receive. Source: docs/database/09 §4.6; .vibe/UNI-81/SPECS.md Q10. */
public interface NotificationPreferenceService {

    /** One setting per channel the passenger can change, with the default for a channel not yet saved. Source: UNI-81 Q10 (1). */
    List<NotificationPreferenceResponse> list();

    /** Saves the passenger's choice for one configurable channel (EMAIL only). Source: UNI-81 Q10 (3). */
    NotificationPreferenceResponse update(NotificationChannel channel, UpdateNotificationPreferenceRequest request);
}
