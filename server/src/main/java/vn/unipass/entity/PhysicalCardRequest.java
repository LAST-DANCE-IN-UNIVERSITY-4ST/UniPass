package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.CardDeliveryMethod;
import vn.unipass.enums.PhysicalCardChannel;
import vn.unipass.enums.PhysicalCardRequestStatus;
import vn.unipass.enums.RequestedRiderClass;

/** A request to receive a physical chip card without the app. Source: V08 tblPhysicalCardRequest, docs/database/06-ticket-sales.md §4.6. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPhysicalCardRequest")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PhysicalCardRequest extends BaseEntity {

    @Id
    @Column(name = "PhysicalCardRequestId", nullable = false, updatable = false)
    UUID physicalCardRequestId;

    @Column(name = "RequestNo", nullable = false, length = 30)
    String requestNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "Channel", nullable = false, length = 10)
    PhysicalCardChannel channel;

    @Column(name = "PassengerId")
    UUID passengerId;

    @Column(name = "PhoneNumber", nullable = false, length = 20)
    String phoneNumber;

    @Column(name = "IdNumberHash", nullable = false)
    byte[] idNumberHash;

    @Column(name = "PhotoFrontKey", nullable = false, length = 300)
    String photoFrontKey;

    @Column(name = "PhotoBackKey", nullable = false, length = 300)
    String photoBackKey;

    @Column(name = "PortraitKey", nullable = false, length = 300)
    String portraitKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "RequestedClass", nullable = false, length = 10)
    RequestedRiderClass requestedClass;

    @Column(name = "PassengerEntitlementId")
    UUID passengerEntitlementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "DeliveryMethod", nullable = false, length = 15)
    CardDeliveryMethod deliveryMethod;

    @Column(name = "DeliveryAddress", length = 300)
    String deliveryAddress;

    @Column(name = "TicketOrderId")
    UUID ticketOrderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 15)
    PhysicalCardRequestStatus status;

    @Column(name = "FareMediumId")
    UUID fareMediumId;

    @Column(name = "SubmittedAt", nullable = false)
    OffsetDateTime submittedAt;

    @Column(name = "ActivatedAt")
    OffsetDateTime activatedAt;
}
