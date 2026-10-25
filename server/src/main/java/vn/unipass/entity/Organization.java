package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** An organization of the network. Seeded by Flyway V17. Source: docs/database/02-organization-network.md §4.1. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblOrganization")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Organization extends BaseEntity {

    @Id
    @Column(name = "OrganizationId", nullable = false, updatable = false)
    Integer organizationId;

    @Column(name = "OrganizationCode", nullable = false, length = 30)
    String organizationCode;

    @Column(name = "OrganizationName", nullable = false, length = 200)
    String organizationName;

    @Column(name = "OrganizationType", nullable = false, length = 25)
    String organizationType;

    @Column(name = "ParentOrganizationId")
    Integer parentOrganizationId;

    @Column(name = "TaxCode", length = 20)
    String taxCode;

    @Column(name = "IsSettlementParty", nullable = false)
    Boolean isSettlementParty;

    @Column(name = "IsActive", nullable = false)
    Boolean isActive;
}
