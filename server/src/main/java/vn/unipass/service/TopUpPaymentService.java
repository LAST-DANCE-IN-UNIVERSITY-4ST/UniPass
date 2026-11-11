package vn.unipass.service;

import java.util.UUID;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.dto.request.payment.ZaloPayCallbackRequest;
import vn.unipass.dto.request.wallet.CreateTopUpRequest;
import vn.unipass.dto.response.payment.ZaloPayCallbackResponse;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;
import vn.unipass.dto.response.wallet.TopUpReturnResponse;

/**
 * A wallet top-up through the ZaloPay gateway: create the order, then credit the wallet only when ZaloPay confirms it.
 * Source: https://developer.zalopay.vn/v2/general/overview.html ; UNI-79 Q11, Q12.
 */
public interface TopUpPaymentService {

    /** Creates a PENDING payment and the ZaloPay order URL. The wallet is not credited here. */
    IdempotentResult<TopUpRequestResponse> createTopUp(UUID transitAccountId, CreateTopUpRequest request,
            String idempotencyKey, String clientIp);

    /** The owner reads one request. A still-PENDING one is checked with ZaloPay, or expired after 15 minutes. */
    TopUpRequestResponse getStatus(UUID transitAccountId, UUID paymentId, String clientIp);

    /**
     * The browser came back. The result is taken from a server query, not from the redirect query string. The answer has
     * no payment id or wallet id, and ZaloPay is asked at most once every 2 seconds per order (UNI-80 G6, G7).
     */
    TopUpReturnResponse confirmFromReturn(String appTransId, String clientIp);

    /** ZaloPay's callback. The MAC is checked before any credit. A repeat never credits twice. */
    ZaloPayCallbackResponse confirmFromCallback(ZaloPayCallbackRequest callback);
}
