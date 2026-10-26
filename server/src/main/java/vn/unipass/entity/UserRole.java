package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** A role granted to an account, scoped and dated. Source: docs/database/01-iam-rbac.md §4.9. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblUserRole")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserRole extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "UserRoleId", nullable = false, updatable = false)
    Long userRoleId;

    @Column(name = "UserAccountId", nullable = false)
    UUID userAccountId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "RoleId", nullable = false)
    Role role;

    @Column(name = "OrganizationId")
    Integer organizationId;

    @Column(name = "ValidFrom", nullable = false)
    OffsetDateTime validFrom;

    @Column(name = "ValidTo")
    OffsetDateTime validTo;

    @Column(name = "GrantedBy", nullable = false)
    UUID grantedBy;

    @Column(name = "Reason", length = 300)
    String reason;
}
