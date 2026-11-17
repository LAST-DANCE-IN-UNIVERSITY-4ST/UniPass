package vn.unipass.entity;

import java.time.OffsetDateTime;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.NotificationChannel;

/** A notification text with {{name}} placeholders, for one event and one channel. Source: docs/database/09-dispute-notification-report.md §4.4. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblNotificationTemplate")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NotificationTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "NotificationTemplateId", nullable = false, updatable = false)
    Integer notificationTemplateId;

    @Column(name = "TemplateCode", nullable = false, length = 50)
    String templateCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "Channel", nullable = false, length = 10)
    NotificationChannel channel;

    @Column(name = "TitleTemplate", nullable = false, length = 200)
    String titleTemplate;

    @Column(name = "BodyTemplate", nullable = false, columnDefinition = "text")
    String bodyTemplate;

    @Column(name = "IsActive", nullable = false)
    boolean active;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
