package vn.unipass.clearing.adapter.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Row of tblStaff; StaffId is the account id. Source: V04__staff.sql, docs/database/01-iam-rbac.md §4.2. */
@Entity
@Table(name = "tblStaff")
public class StaffEntity {

    @Id
    @Column(name = "StaffId")
    private UUID id;

    @Column(name = "OrganizationId", nullable = false)
    private Integer organizationId;

    @Column(name = "StaffCode", nullable = false, length = 30)
    private String staffCode;

    @Column(name = "FullName", nullable = false, length = 150)
    private String fullName;

    @Column(name = "Email")
    private String email;

    @Column(name = "PhoneNumber")
    private String phoneNumber;

    @Column(name = "JobTitle", length = 100)
    private String jobTitle;

    @Column(name = "IsActive", nullable = false)
    private boolean active;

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
    protected StaffEntity() {
    }

    /** Builds a new staff row with its creation stamp. Source: 01 §4.2, UP-IAM-03. */
    public StaffEntity(UUID id, Integer organizationId, String staffCode, String fullName, String email,
            String jobTitle, boolean active, Instant createdAt, UUID createdBy) {
        this.id = id;
        this.organizationId = organizationId;
        this.staffCode = staffCode;
        this.fullName = fullName;
        this.email = email;
        this.jobTitle = jobTitle;
        this.active = active;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = createdAt;
        this.updatedBy = createdBy;
    }

    /** Column OrganizationId. Source: 01 §4.2. */
    public Integer getOrganizationId() {
        return organizationId;
    }
}
