package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.dto.request.payment.ZaloPayCallbackRequest;
import vn.unipass.dto.request.wallet.CreateTopUpRequest;
import vn.unipass.dto.response.payment.ZaloPayCallbackResponse;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;
import vn.unipass.dto.response.wallet.TopUpReturnResponse;
import vn.unipass.enums.PaymentStatus;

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
     * The owner's top-up requests that are still PENDING and inside the payment window, newest first, each with the QR
     * link, so a rider who left the QR screen can continue. Only PENDING is accepted (UNI-83 Q5, G3).
     */
    List<TopUpRequestResponse> listPending(UUID transitAccountId, PaymentStatus status);

    /**
     * The browser came back. The result is taken from a server query, not from the redirect query string. The answer has
     * no payment id or wallet id, and ZaloPay is asked at most once every 2 seconds per order (UNI-80 G6, G7).
     */
    TopUpReturnResponse confirmFromReturn(String appTransId, String clientIp, boolean fresh);

    /** True when the top-up with this ZaloPay order code belongs to a wallet this user owns; used by the WebSocket (UNI-83). */
    boolean canWatch(UUID userId, String appTransId);

    /**
     * Background check: asks ZaloPay about open gateway top-ups so a rider who paid and left still gets the money, and an
     * unpaid order ends as FAILED once its window is over. Returns how many left PENDING. One query per order per
     * 10 seconds at most (UNI-83).
     */
    int reconcilePending(int batchSize);

    /** ZaloPay's callback. The MAC is checked before any credit. A repeat never credits twice. */
    ZaloPayCallbackResponse confirmFromCallback(ZaloPayCallbackRequest callback);
}
