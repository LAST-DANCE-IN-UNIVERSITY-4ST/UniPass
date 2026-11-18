package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.enums.NotificationStatus;

/**
 * One notification already rendered for one recipient and one channel; it is also the send queue while Status is PENDING.
 * Source: docs/database/09-dispute-notification-report.md §4.5; UNI-81 Q3 A, Q4 B.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblNotification")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "NotificationId", nullable = false, updatable = false)
    Long notificationId;

    @Column(name = "BusinessDate", nullable = false, updatable = false)
    LocalDate businessDate;

    @Column(name = "CreatedAt", nullable = false, updatable = false)
    OffsetDateTime createdAt;

    @Column(name = "NotificationTemplateId", nullable = false, updatable = false)
    Integer notificationTemplateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "Channel", nullable = false, updatable = false, length = 10)
    NotificationChannel channel;

    @Column(name = "PassengerId", updatable = false)
    UUID passengerId;

    @Column(name = "UserAccountId", updatable = false)
    UUID userAccountId;

    @Column(name = "Title", nullable = false, length = 200)
    String title;

    @Column(name = "Body", nullable = false, columnDefinition = "text")
    String body;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "Payload", columnDefinition = "jsonb")
    String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 12)
    NotificationStatus status;

    @Column(name = "ScheduledAt")
    OffsetDateTime scheduledAt;

    @Column(name = "SentAt")
    OffsetDateTime sentAt;

    @Column(name = "ReadAt")
    OffsetDateTime readAt;

    @Column(name = "ProviderMsgId", length = 80)
    String providerMsgId;

    @Column(name = "ErrorMessage", length = 300)
    String errorMessage;

    @Column(name = "AttemptCount", nullable = false)
    short attemptCount;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
