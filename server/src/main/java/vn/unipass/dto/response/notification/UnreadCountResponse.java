package vn.unipass.dto.response.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Number of unread in-app notifications of the caller. Source: UNI-81 Q15, Q16 (a). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UnreadCountResponse {

    @Schema(description = "Unread in-app notifications.", example = "3")
    long unread;
}
