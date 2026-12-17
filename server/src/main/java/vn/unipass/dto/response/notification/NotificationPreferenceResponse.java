package vn.unipass.dto.response.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.NotificationChannel;

/** A passenger's setting for one channel. Source: docs/database/09-dispute-notification-report.md §4.6; UNI-81 Q10. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NotificationPreferenceResponse {

    @Schema(description = "Channel the setting applies to.", example = "EMAIL")
    NotificationChannel channel;

    @Schema(description = "True when the channel is on. A passenger with no saved row is on.", example = "true")
    boolean enabled;

    @Schema(description = "Quiet hours start (Vietnam time); EMAIL waits until the end of the window.", example = "22:00:00")
    LocalTime quietHoursStart;

    @Schema(description = "Quiet hours end (Vietnam time).", example = "06:00:00")
    LocalTime quietHoursEnd;
}
