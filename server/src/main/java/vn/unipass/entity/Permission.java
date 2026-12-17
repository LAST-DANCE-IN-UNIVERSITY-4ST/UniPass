package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One permission such as SETTLEMENT:APPROVE. Seeded by Flyway V17. Source: docs/database/01-iam-rbac.md §4.7. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPermission")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Permission extends BaseEntity {

    @Id
    @Column(name = "PermissionId", nullable = false, updatable = false)
    Short permissionId;

    @Column(name = "PermissionCode", nullable = false, length = 80)
    String permissionCode;

    @Column(name = "ResourceCode", nullable = false, length = 50)
    String resourceCode;

    @Column(name = "ActionCode", nullable = false, length = 30)
    String actionCode;

    @Column(name = "IsSensitive", nullable = false)
    Boolean isSensitive;

    @Column(name = "Description", length = 300)
    String description;
}
