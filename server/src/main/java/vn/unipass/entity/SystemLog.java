package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;

/**
 * Entity lưu vết log các thao tác nghiệp vụ của service.
 * Được quản lý schema thông qua Flyway migration V14__system_log.sql.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblSystemLog")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SystemLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LogId", nullable = false, updatable = false)
    Long logId;

    @Column(name = "ServiceName", nullable = false, length = 100)
    String serviceName;

    @Column(name = "MethodName", nullable = false, length = 100)
    String methodName;

    @Column(name = "LogLevel", nullable = false, length = 20)
    @Builder.Default
    String logLevel = "INFO";

    @Column(name = "Message", nullable = false, columnDefinition = "TEXT")
    String message;

    @Column(name = "CreatedAt", nullable = false, updatable = false)
    @Builder.Default
    OffsetDateTime createdAt = OffsetDateTime.now();

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
