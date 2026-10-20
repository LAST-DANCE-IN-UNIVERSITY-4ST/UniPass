package vn.unipass.clearing.adapter.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Row of tblUserRole. Source: V04__staff.sql, docs/database/01-iam-rbac.md §4.9. */
@Entity
@Table(name = "tblUserRole")
public class UserRoleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "UserRoleId")
    private Long id;

    @Column(name = "UserAccountId", nullable = false, updatable = false)
    private UUID userAccountId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "RoleId", nullable = false, updatable = false)
    private RoleEntity role;

    @Column(name = "OrganizationId")
    private Integer organizationId;

    @Column(name = "ValidFrom", nullable = false)
    private Instant validFrom;

    @Column(name = "ValidTo")
    private Instant validTo;

    @Column(name = "GrantedBy", nullable = false, updatable = false)
    private UUID grantedBy;

    @Column(name = "Reason", length = 300)
    private String reason;

    @Column(name = "CreatedAt", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "CreatedBy", nullable = false, updatable = false)
    private UUID createdBy;

    @Column(name = "UpdatedAt", nullable = false)
    private Instant updatedAt;

    @Column(name = "UpdatedBy", nullable = false)
    private UUID updatedBy;

    @Version
    @Column(name = "RowVersion", nullable = false)
    private Integer rowVersion;

    /** Required by JPA. Source: rule unipass-spring-boot (Persistence). */
    protected UserRoleEntity() {
    }

    /** Builds a new grant row with its creation stamp. Source: 01 §4.9. */
    public UserRoleEntity(UUID userAccountId, RoleEntity role, Integer organizationId, Instant validFrom,
            Instant validTo, UUID grantedBy, Instant createdAt, UUID createdBy) {
        this.userAccountId = userAccountId;
        this.role = role;
        this.organizationId = organizationId;
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.grantedBy = grantedBy;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = createdAt;
        this.updatedBy = createdBy;
    }

    /** The granted role. Source: 01 §4.9. */
    public RoleEntity getRole() {
        return role;
    }

    /** Column OrganizationId. Source: 01 §4.9. */
    public Integer getOrganizationId() {
        return organizationId;
    }

    /** Column ValidFrom. Source: 01 §4.9. */
    public Instant getValidFrom() {
        return validFrom;
    }

    /** Column ValidTo. Source: 01 §4.9. */
    public Instant getValidTo() {
        return validTo;
    }
}
