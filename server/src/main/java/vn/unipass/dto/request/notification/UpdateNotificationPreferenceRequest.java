package vn.unipass.dto.request.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** New setting for one channel. Quiet hours are both set or both empty. Source: docs/database/09 §4.6; UNI-81 Q10. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdateNotificationPreferenceRequest {

    @NotNull
    @Schema(description = "True to receive the channel, false to turn it off.", example = "true")
    Boolean enabled;

    @Schema(description = "Quiet hours start, HH:mm:ss, Vietnam time. Empty together with quietHoursEnd for no quiet hours.", example = "22:00:00")
    LocalTime quietHoursStart;

    @Schema(description = "Quiet hours end, HH:mm:ss, Vietnam time.", example = "06:00:00")
    LocalTime quietHoursEnd;
}
