package vn.unipass.dto.response.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.enums.NotificationStatus;

/** One notification in an inbox. Leaves out the provider id and the error text, which are for operations only. Source: UNI-81 Q15; docs/database/09 §4.5. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NotificationResponse {

    @Schema(description = "Notification id.", example = "1042")
    Long notificationId;

    @Schema(description = "Channel the notification arrived on.", example = "IN_APP")
    NotificationChannel channel;

    @Schema(description = "Rendered title.", example = "Nạp ví thành công")
    String title;

    @Schema(description = "Rendered body.", example = "Ví của bạn vừa được nạp 100.000đ.")
    String body;

    @Schema(description = "JSON text with the event code and ids for a deep link.", example = "{\"code\":\"WALLET_TOPUP\"}")
    String payload;

    @Schema(description = "SENT means unread, READ means the person opened it.", example = "SENT")
    NotificationStatus status;

    @Schema(description = "When the notification was created.")
    OffsetDateTime createdAt;

    @Schema(description = "When it was marked read; absent while unread.")
    OffsetDateTime readAt;
}
