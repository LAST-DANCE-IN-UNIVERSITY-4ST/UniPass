package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.OrganizationType;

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
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "OrganizationId")
    Integer organizationId;

    @Column(name = "OrganizationCode", nullable = false, unique = true, length = 30)
    String organizationCode;

    @Column(name = "OrganizationName", nullable = false, length = 200)
    String organizationName;

    @Enumerated(EnumType.STRING)
    @Column(name = "OrganizationType", nullable = false, length = 25)
    OrganizationType organizationType;

    @Column(name = "IsSettlementParty", nullable = false)
    Boolean isSettlementParty;

    @Column(name = "IsActive", nullable = false)
    Boolean isActive;
}
