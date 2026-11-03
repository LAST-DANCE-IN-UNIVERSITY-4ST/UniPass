package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** Catalog row for passenger entitlements. Source: docs/database/03-passenger-identity-entitlement.md §4.4. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblEntitlementType")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EntitlementType extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EntitlementTypeId", nullable = false, updatable = false)
    Short entitlementTypeId;

    @Column(name = "EntitlementCode", nullable = false, length = 30)
    String entitlementCode;

    @Column(name = "EntitlementName", nullable = false, length = 150)
    String entitlementName;

    @Column(name = "EntitlementClass", nullable = false, length = 10)
    String entitlementClass;

    @Column(name = "AutoDerivedFromDob", nullable = false)
    Boolean autoDerivedFromDob;

    @Column(name = "MinAgeYears")
    Short minAgeYears;

    @Column(name = "MaxAgeYears")
    Short maxAgeYears;

    @Column(name = "RequiresEvidence", nullable = false)
    Boolean requiresEvidence;

    @Column(name = "DefaultValidityMonths")
    Short defaultValidityMonths;

    @Column(name = "LegalDocumentId", nullable = false)
    Integer legalDocumentId;
}
