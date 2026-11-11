package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.notification.NotificationPreferenceResponse;
import vn.unipass.entity.NotificationPreference;

/** Entity to DTO for a passenger's channel setting. No logic, no repository. Source: UNI-81 Q10; docs/database/09 §4.6. */
@Mapper(componentModel = "spring")
public interface NotificationPreferenceMapper {

    /** Copies channel, enabled and the two quiet-hour times. */
    NotificationPreferenceResponse toResponse(NotificationPreference preference);
}
