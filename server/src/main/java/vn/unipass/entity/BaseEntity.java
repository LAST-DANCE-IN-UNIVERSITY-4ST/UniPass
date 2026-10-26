package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
@FieldDefaults(level = AccessLevel.PRIVATE)
public abstract class BaseEntity {

    @CreationTimestamp
    @Column(name = "CreatedAt", updatable = false, nullable = false)
    OffsetDateTime createdAt;

    @Column(name = "CreatedBy", updatable = false, nullable = false)
    UUID createdBy;

    @UpdateTimestamp
    @Column(name = "UpdatedAt", nullable = false)
    OffsetDateTime updatedAt;

    @Column(name = "UpdatedBy", nullable = false)
    UUID updatedBy;

    @Version
    @Column(name = "RowVersion", nullable = false)
    // Null for a new entity, so Spring Data persists it. A default of 1 made save() merge and fail.
    Integer rowVersion;
}
