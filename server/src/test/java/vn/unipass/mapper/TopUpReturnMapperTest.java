package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.wallet.TopUpReturnResponse;
import vn.unipass.entity.Payment;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;

/** UNI-80 TEST.md U3: the public return view carries status, amount and the order code only. */
class TopUpReturnMapperTest {

    private final TopUpPaymentMapper mapper = Mappers.getMapper(TopUpPaymentMapper.class);

    @Test
    @DisplayName("UNI-80 U3 each field equals its source and the response has no payment id, wallet id or token")
    void u3_mapsOnlyThePublicFields() {
        Payment payment = Payment.builder()
                .paymentId(UUID.randomUUID())
                .transitAccountId(UUID.randomUUID())
                .purpose(PaymentPurpose.WALLET_TOPUP)
                .method(PaymentMethod.PAYMENT_GATEWAY)
                .status(PaymentStatus.SUCCEEDED)
                .amountVnd(100_000L)
                .providerCode("ZALOPAY")
                .providerTxnId("261111_abc123")
                .build();

        TopUpReturnResponse response = mapper.toReturnResponse(payment);

        assertThat(response.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(response.getAmountVnd()).isEqualTo(100_000L);
        assertThat(response.getAppTransId()).isEqualTo("261111_abc123");
        assertThat(Arrays.stream(TopUpReturnResponse.class.getDeclaredFields()).map(f -> f.getName()))
                .doesNotContain("paymentId", "transitAccountId", "zpTransToken", "providerCode");
    }
}
