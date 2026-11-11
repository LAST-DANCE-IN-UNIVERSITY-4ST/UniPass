package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;
import vn.unipass.entity.Payment;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;

/** UNI-79 TEST.md U10: a payment line as a top-up request, provider fields stay internal. */
class TopUpPaymentMapperTest {

    private final TopUpPaymentMapper mapper = Mappers.getMapper(TopUpPaymentMapper.class);

    @Test
    @DisplayName("UNI-79 U10 each response field equals its source field and the provider reference is not exposed")
    void u10_mapsPaymentWithoutProviderFields() {
        UUID paymentId = UUID.randomUUID();
        UUID account = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-11-10T03:00:00Z");
        Payment payment = Payment.builder()
                .paymentId(paymentId)
                .transitAccountId(account)
                .purpose(PaymentPurpose.WALLET_TOPUP)
                .method(PaymentMethod.PAYMENT_GATEWAY)
                .status(PaymentStatus.PENDING)
                .amountVnd(100_000L)
                .providerCode("ZALOPAY")
                .providerTxnId("abc123")
                .createdAt(createdAt)
                .build();

        TopUpRequestResponse response = mapper.toResponse(payment);

        assertThat(response.getPaymentId()).isEqualTo(paymentId);
        assertThat(response.getTransitAccountId()).isEqualTo(account);
        assertThat(response.getAmountVnd()).isEqualTo(100_000L);
        assertThat(response.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(response.getCreatedAt()).isEqualTo(createdAt);
        assertThat(response.getPaymentUrl()).isNull();
    }
}
