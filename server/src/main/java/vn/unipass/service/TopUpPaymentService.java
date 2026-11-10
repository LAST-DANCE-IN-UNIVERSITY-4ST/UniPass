package vn.unipass.service;

import java.util.Map;
import java.util.UUID;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.dto.request.wallet.CreateTopUpRequest;
import vn.unipass.dto.response.payment.VnPayIpnResponse;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;

/**
 * A wallet top-up that goes through the VNPay gateway: create the request, then credit the wallet only when the gateway
 * confirms it (UNI-79 Q11, Q12, Q23). Source: .vibe/UNI-79/RESEARCH-payment.md §5.
 */
public interface TopUpPaymentService {

    // Creates a PENDING payment and the signed gateway URL; the wallet is not credited here (Q11).
    IdempotentResult<TopUpRequestResponse> createTopUp(UUID transitAccountId, CreateTopUpRequest request,
            String idempotencyKey, String clientIp);

    // The owner reads one request; a still-PENDING one is first checked with the gateway (QueryDr) or expired.
    TopUpRequestResponse getStatus(UUID transitAccountId, UUID paymentId, String clientIp);

    // The browser came back from VNPay: check the signature, then ask VNPay (QueryDr) instead of trusting the URL.
    TopUpRequestResponse confirmFromReturn(Map<String, String> params, String clientIp);

    // VNPay's server-to-server call: signature, order, amount, still pending, then credit (Q12).
    VnPayIpnResponse confirmFromIpn(Map<String, String> params);
}
