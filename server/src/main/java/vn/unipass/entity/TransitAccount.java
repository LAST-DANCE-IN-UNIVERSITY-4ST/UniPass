package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.enums.TransitAccountType;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblTransitAccount")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TransitAccount extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "TransitAccountId", nullable = false, updatable = false)
    UUID transitAccountId;

    @Column(name = "PassengerId")
    UUID passengerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "AccountType", nullable = false, length = 15)
    TransitAccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 10)
    TransitAccountStatus status;

    @Column(name = "OpenedAt", nullable = false)
    OffsetDateTime openedAt;

    @Column(name = "ClosedAt")
    OffsetDateTime closedAt;
}
