package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.DataScope;
import vn.unipass.enums.RoleScopeType;

/** A role and its permissions (tblRolePermission). Seeded by Flyway V17. Source: docs/database/01-iam-rbac.md §4.6, §4.8. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblRole")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Role extends BaseEntity {

    @Id
    @Column(name = "RoleId", nullable = false, updatable = false)
    Short roleId;

    @Column(name = "RoleCode", nullable = false, length = 50)
    String roleCode;

    @Column(name = "RoleName", nullable = false, length = 150)
    String roleName;

    @Enumerated(EnumType.STRING)
    @Column(name = "RoleScopeType", nullable = false, length = 15)
    RoleScopeType roleScopeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "DataScope", nullable = false, length = 20)
    DataScope dataScope;

    @Column(name = "IsSystemRole", nullable = false)
    Boolean isSystemRole;

    @Column(name = "PermissionsUpdatedAt", nullable = false)
    OffsetDateTime permissionsUpdatedAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "tblRolePermission",
            joinColumns = @JoinColumn(name = "RoleId"),
            inverseJoinColumns = @JoinColumn(name = "PermissionId"))
    @Builder.Default
    Set<Permission> permissions = new HashSet<>();
}
