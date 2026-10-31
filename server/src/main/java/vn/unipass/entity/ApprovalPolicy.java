package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.ApprovalAppliesWhen;

/**
 * Who must approve one step of a settlement run, and when the row applies. Changed only by migration or seed
 * (UNI-55 Q100d). Source: V20 tblApprovalPolicy, docs/database/08-revenue-clearing.md §4.11.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblApprovalPolicy")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ApprovalPolicy extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ApprovalPolicyId", nullable = false, updatable = false)
    Short approvalPolicyId;

    @Column(name = "PolicyCode", nullable = false, length = 40)
    String policyCode;

    // Approval level, 1 or 2; two rows may share step 2 (UNI-55 Q93).
    @Column(name = "StepNo", nullable = false)
    Short stepNo;

    // A tblRole.RoleCode, kept as text like Role.roleCode (UNI-64 Q9f).
    @Column(name = "RequiredRoleCode", nullable = false, length = 50)
    String requiredRoleCode;

    // A tblOrganization.OrganizationType, kept as text like Organization.organizationType (UNI-64 Q9f).
    @Column(name = "RequiredOrganizationType", length = 25)
    String requiredOrganizationType;

    @Column(name = "IsMandatory", nullable = false)
    Boolean isMandatory;

    @Enumerated(EnumType.STRING)
    @Column(name = "AppliesWhen", nullable = false, length = 20)
    ApprovalAppliesWhen appliesWhen;
}
