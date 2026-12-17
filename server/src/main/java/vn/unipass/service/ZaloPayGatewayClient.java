package vn.unipass.service;

import java.util.Map;

/**
 * Creates a ZaloPay order and asks ZaloPay for its status. The wallet is credited only from these answers or from a
 * signed callback, never from the browser redirect. Source: https://developer.zalopay.vn/v2/general/overview.html
 */
public interface ZaloPayGatewayClient {

    /**
     * @param orderUrl      https page the browser opens, empty when ZaloPay refused the order
     * @param zpTransToken  token the ZaloPay app uses in payOrder, empty when absent
     * @param appId         ZaloPay app id, 0 when absent
     */
    record CreatedOrder(boolean accepted, String orderUrl, String zpTransToken, int appId) {
        public static CreatedOrder rejected() {
            return new CreatedOrder(false, "", "", 0);
        }
    }

    /**
     * @param returnCode 1 paid, 2 failed, 3 not paid yet, 0 when ZaloPay could not be asked
     * @param amountVnd  amount ZaloPay says it received, in VND, 0 when absent
     */
    record QueryResult(int returnCode, long amountVnd) {
        public static QueryResult unavailable() {
            return new QueryResult(0, 0L);
        }
    }

    /** POSTs a signed create-order body. Returns rejected() when ZaloPay cannot be reached or refuses the order. */
    CreatedOrder createOrder(Map<String, Object> fields);

    /** POSTs a signed query. Returns unavailable() when ZaloPay cannot be reached. */
    QueryResult queryOrder(String appTransId);
}
