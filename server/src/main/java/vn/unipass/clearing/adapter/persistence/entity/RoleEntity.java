package vn.unipass.clearing.adapter.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.Immutable;
import vn.unipass.clearing.domain.model.DataScope;
import vn.unipass.clearing.domain.model.RoleScopeType;

/** Row of tblRole with its permissions through tblRolePermission, read only; seeded by V14. Source: V02__iam.sql, docs/database/01-iam-rbac.md §4.6, §4.8. */
@Entity
@Immutable
@Table(name = "tblRole")
public class RoleEntity {

    @Id
    @Column(name = "RoleId")
    private Short id;

    @Column(name = "RoleCode", nullable = false, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "RoleScopeType", nullable = false, length = 15)
    private RoleScopeType scopeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "DataScope", nullable = false, length = 20)
    private DataScope dataScope;

    @ManyToMany
    @JoinTable(name = "tblRolePermission",
            joinColumns = @JoinColumn(name = "RoleId"),
            inverseJoinColumns = @JoinColumn(name = "PermissionId"))
    private Set<PermissionEntity> permissions = new HashSet<>();

    /** Required by JPA. Source: rule unipass-spring-boot (Persistence). */
    protected RoleEntity() {
    }

    /** Column RoleId. Source: 01 §4.6. */
    public Short getId() {
        return id;
    }

    /** Column RoleCode. Source: 01 §4.6. */
    public String getCode() {
        return code;
    }

    /** Column RoleScopeType. Source: 01 §4.6. */
    public RoleScopeType getScopeType() {
        return scopeType;
    }

    /** Column DataScope. Source: 01 §4.6. */
    public DataScope getDataScope() {
        return dataScope;
    }

    /** Permissions joined through tblRolePermission. Source: 01 §4.8. */
    public Set<PermissionEntity> getPermissions() {
        return permissions;
    }
}
