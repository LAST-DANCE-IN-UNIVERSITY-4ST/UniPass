package vn.unipass.entity;

import java.time.OffsetDateTime;
import jakarta.persistence.*;
import java.time.LocalTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.NotificationChannel;

/** A passenger's choice for one channel: on or off, and quiet hours for EMAIL. Source: docs/database/09-dispute-notification-report.md §4.6; UNI-81 Q10. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblNotificationPreference")
@IdClass(NotificationPreferenceId.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NotificationPreference {

    @Id
    @Column(name = "PassengerId", nullable = false, updatable = false)
    UUID passengerId;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "Channel", nullable = false, updatable = false, length = 10)
    NotificationChannel channel;

    @Column(name = "IsEnabled", nullable = false)
    boolean enabled;

    @Column(name = "QuietHoursStart")
    LocalTime quietHoursStart;

    @Column(name = "QuietHoursEnd")
    LocalTime quietHoursEnd;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
