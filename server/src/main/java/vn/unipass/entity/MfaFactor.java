package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.enums.FactorType;

/** One way to receive codes, with the single pending OTP. Source: docs/database/01-iam-rbac.md §4.5. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblMfaFactor")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MfaFactor extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "MfaFactorId", nullable = false, updatable = false)
    UUID mfaFactorId;

    @Column(name = "UserAccountId", nullable = false, updatable = false)
    UUID userAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "FactorType", nullable = false, length = 15)
    FactorType factorType;

    @Column(name = "SecretEnc")
    byte[] secretEnc;

    @Column(name = "Destination", length = 150)
    String destination;

    @Column(name = "IsVerified", nullable = false)
    @Builder.Default
    Boolean isVerified = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "OtpPurpose", length = 20)
    OtpPurpose otpPurpose;

    @Column(name = "OtpHash")
    String otpHash;

    @Column(name = "OtpExpiresAt")
    OffsetDateTime otpExpiresAt;

    @Column(name = "OtpFailedCount", nullable = false)
    @Builder.Default
    Short otpFailedCount = 0;

    @Column(name = "OtpSentAt")
    OffsetDateTime otpSentAt;

    @Column(name = "OtpSendCount", nullable = false)
    @Builder.Default
    Short otpSendCount = 0;

    @Column(name = "OtpSendWindowStartAt")
    OffsetDateTime otpSendWindowStartAt;
}
