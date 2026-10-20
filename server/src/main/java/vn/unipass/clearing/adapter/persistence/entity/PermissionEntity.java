package vn.unipass.clearing.adapter.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/** Row of tblPermission, read only; seeded by V14. Source: V02__iam.sql, docs/database/01-iam-rbac.md §4.7. */
@Entity
@Immutable
@Table(name = "tblPermission")
public class PermissionEntity {

    @Id
    @Column(name = "PermissionId")
    private Short id;

    @Column(name = "PermissionCode", nullable = false, length = 80)
    private String code;

    /** Required by JPA. Source: rule unipass-spring-boot (Persistence). */
    protected PermissionEntity() {
    }

    /** Column PermissionCode. Source: 01 §4.7. */
    public String getCode() {
        return code;
    }
}
