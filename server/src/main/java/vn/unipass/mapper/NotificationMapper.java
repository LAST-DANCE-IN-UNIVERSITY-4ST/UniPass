package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.notification.NotificationResponse;
import vn.unipass.entity.Notification;

/** Entity to DTO for the inbox. No logic, no repository; ProviderMsgId and ErrorMessage stay out. Source: UNI-81 Q15; docs/database/09 §4.5. */
@Mapper(componentModel = "spring")
public interface NotificationMapper {

    /** Copies id, channel, title, body, payload, status, createdAt and readAt. */
    NotificationResponse toResponse(Notification notification);
}
