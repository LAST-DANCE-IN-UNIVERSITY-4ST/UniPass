package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.FareRoundingMode;
import vn.unipass.enums.PaymentClass;

/**
 * One fare rule, read only. Source: docs/database/04-fare-product-catalog.md §4.2.
 * ValidDuring (daterange) is not mapped: the date filter runs in SQL, see FareRuleRepository.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblFareRule")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FareRule extends BaseEntity {

    @Id
    @Column(name = "FareRuleId", nullable = false, updatable = false)
    Integer fareRuleId;

    @Column(name = "FareRuleCode", nullable = false, length = 40)
    String fareRuleCode;

    @Column(name = "ModeId", nullable = false)
    Short modeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "PaymentClass", nullable = false, length = 10)
    PaymentClass paymentClass;

    @Column(name = "BaseFareVnd", nullable = false)
    Integer baseFareVnd;

    @Column(name = "PerKmVnd", nullable = false)
    Integer perKmVnd;

    @Column(name = "DistanceBasis", nullable = false, length = 20)
    String distanceBasis;

    @Enumerated(EnumType.STRING)
    @Column(name = "RoundingMode", nullable = false, length = 10)
    FareRoundingMode roundingMode;

    @Column(name = "RoundingUnitVnd", nullable = false)
    Integer roundingUnitVnd;

    @Column(name = "LegalDocumentId", nullable = false)
    Integer legalDocumentId;

    @Column(name = "Status", nullable = false, length = 10)
    String status;
}
