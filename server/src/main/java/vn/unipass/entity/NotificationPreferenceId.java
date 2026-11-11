package vn.unipass.entity;

import java.io.Serializable;
import java.util.UUID;
import lombok.*;
import vn.unipass.enums.NotificationChannel;

/** Composite key (PassengerId, Channel) of a notification preference. Source: docs/database/09-dispute-notification-report.md §4.6. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class NotificationPreferenceId implements Serializable {

    private UUID passengerId;
    private NotificationChannel channel;
}
