package vn.unipass.wallet;

import java.util.Map;
import vn.unipass.service.ZaloPayGatewayClient;

/** A ZaloPay stand-in for scenario tests: accepts every order and answers whatever status the test set. */
class FakeZaloPayGatewayClient implements ZaloPayGatewayClient {

    volatile QueryResult next = QueryResult.unavailable();
    volatile String lastAppTransId;
    volatile String lastAmount;
    volatile String lastExpireSeconds;
    /** How many times ZaloPay was asked about an order. */
    final java.util.concurrent.atomic.AtomicInteger queries = new java.util.concurrent.atomic.AtomicInteger();

    /** How many times ZaloPay was asked about each order code. */
    final java.util.Map<String, java.util.concurrent.atomic.AtomicInteger> queriesByOrder = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public CreatedOrder createOrder(Map<String, Object> fields) {
        lastAppTransId = String.valueOf(fields.get("app_trans_id"));
        lastAmount = String.valueOf(fields.get("amount"));
        lastExpireSeconds = String.valueOf(fields.get("expire_duration_seconds"));
        return new CreatedOrder(true, "https://qcgateway.zalopay.vn/pay?app_trans_id=" + lastAppTransId, "test-token", 553);
    }

    @Override
    public QueryResult queryOrder(String appTransId) {
        lastAppTransId = appTransId;
        queries.incrementAndGet();
        queriesByOrder.computeIfAbsent(appTransId, key -> new java.util.concurrent.atomic.AtomicInteger()).incrementAndGet();
        return next;
    }
}
