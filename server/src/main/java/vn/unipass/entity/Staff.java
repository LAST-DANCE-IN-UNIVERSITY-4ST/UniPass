package vn.unipass.entity;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** Staff profile; StaffId equals UserAccountId. Source: docs/database/01-iam-rbac.md §4.2. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblStaff")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Staff extends BaseEntity {

    @Id
    @Column(name = "StaffId", nullable = false, updatable = false)
    UUID staffId;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Column(name = "StaffCode", nullable = false, length = 30)
    String staffCode;

    @Column(name = "FullName", nullable = false, length = 150)
    String fullName;

    @Column(name = "Email")
    String email;

    @Column(name = "PhoneNumber")
    String phoneNumber;

    @Column(name = "JobTitle", length = 100)
    String jobTitle;

    @Column(name = "IsActive", nullable = false)
    Boolean isActive;
}
