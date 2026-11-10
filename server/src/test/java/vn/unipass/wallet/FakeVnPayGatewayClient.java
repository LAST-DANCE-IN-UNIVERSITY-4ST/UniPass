package vn.unipass.wallet;

import java.time.OffsetDateTime;
import vn.unipass.service.VnPayGatewayClient;

/** A VNPay QueryDr stand-in for scenario tests: answers whatever the test set, and records the last question. */
class FakeVnPayGatewayClient implements VnPayGatewayClient {

    volatile QueryResult next = QueryResult.unavailable();
    volatile String lastTxnRef;

    @Override
    public QueryResult queryTransaction(String txnRef, OffsetDateTime transactionDate, String clientIp) {
        this.lastTxnRef = txnRef;
        return next;
    }
}
