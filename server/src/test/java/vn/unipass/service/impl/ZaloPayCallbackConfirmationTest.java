package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import vn.unipass.config.ZaloPayProperties;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.request.payment.ZaloPayCallbackRequest;
import vn.unipass.entity.Payment;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.LedgerService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.ZaloPayGatewayClient;
import vn.unipass.service.ZaloPayGatewayClient.QueryResult;

class ZaloPayCallbackConfirmationTest {

    private static final String ORDER = "261220_test_order";
    private static final String CALLBACK_KEY = "unit-test-only";
    private static final long AMOUNT = 100_000L;
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final ZaloPayGatewayClient gateway = mock(ZaloPayGatewayClient.class);
    private final LedgerService ledger = mock(LedgerService.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final Payment payment = Payment.builder().paymentId(UUID.randomUUID()).transitAccountId(UUID.randomUUID())
            .purpose(PaymentPurpose.WALLET_TOPUP).providerCode("ZALOPAY").providerTxnId(ORDER)
            .status(PaymentStatus.PENDING).amountVnd(AMOUNT).build();

    @BeforeEach
    void setUp() {
        when(payments.findByProviderCodeAndProviderTxnId("ZALOPAY", ORDER)).thenReturn(Optional.of(payment));
        when(payments.findByIdForUpdate(payment.getPaymentId())).thenReturn(Optional.of(payment));
        when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        OffsetDateTime now = OffsetDateTime.now();
        LedgerEntryRecord entry = new LedgerEntryRecord(1L, now.toLocalDate(), now, payment.getTransitAccountId(),
                LedgerEntryType.TOPUP, LedgerDirection.CR, AMOUNT, AMOUNT, LedgerSource.ofPayment(payment.getPaymentId()), null, null);
        when(ledger.post(payment.getTransitAccountId(), LedgerEntryType.TOPUP, LedgerDirection.CR, AMOUNT,
                LedgerSource.ofPayment(payment.getPaymentId()))).thenReturn(entry);
    }

    private int callback(int appId) throws Exception {
        ZaloPayProperties config = new ZaloPayProperties(true, Integer.toString(appId), "test", CALLBACK_KEY,
                "https://sb-openapi.zalopay.vn/v2/create", "https://sb-openapi.zalopay.vn/v2/query", "", "", 15, false);
        TopUpPaymentServiceImpl service = new TopUpPaymentServiceImpl(mock(TransitAccountRepository.class), payments,
                null, null, null, null, ledger, mock(SystemLogService.class), null, config, gateway,
                new TransactionTemplate(transactions), Clock.systemUTC(), mock(ApplicationEventPublisher.class), null);
        String data = "{\"app_id\":" + appId + ",\"app_trans_id\":\"" + ORDER + "\",\"amount\":" + AMOUNT + "}";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(CALLBACK_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        return service.confirmFromCallback(new ZaloPayCallbackRequest(data, signature, 1)).getReturnCode();
    }

    @Test
    void sharedAppCreditsOnceAfterMatchingPaidQuery() throws Exception {
        when(gateway.queryOrder(ORDER)).thenReturn(new QueryResult(1, AMOUNT));

        assertThat(callback(553)).isEqualTo(1);
        assertThat(callback(553)).isEqualTo(2);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        var order = inOrder(gateway, payments, ledger);
        order.verify(gateway).queryOrder(ORDER);
        order.verify(payments).findByIdForUpdate(payment.getPaymentId());
        order.verify(ledger).post(payment.getTransitAccountId(), LedgerEntryType.TOPUP, LedgerDirection.CR, AMOUNT,
                LedgerSource.ofPayment(payment.getPaymentId()));
        verify(gateway).queryOrder(ORDER);
    }

    @ParameterizedTest
    @CsvSource({"0, 0, 0", "3, 100000, 0", "2, 100000, 0", "1, 50000, -1"})
    void sharedAppLeavesWalletUntouchedWithoutConfirmation(int code, long amount, int response) throws Exception {
        when(gateway.queryOrder(ORDER)).thenReturn(new QueryResult(code, amount));

        assertThat(callback(553)).isEqualTo(response);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        verify(gateway).queryOrder(ORDER);
        verifyNoInteractions(transactions, ledger);
    }

    @Test
    void otherMerchantsKeepTheSignedCallbackFlow() throws Exception {
        assertThat(callback(999)).isEqualTo(1);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        verifyNoInteractions(gateway);
    }
}
