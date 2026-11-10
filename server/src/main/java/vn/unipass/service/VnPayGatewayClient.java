package vn.unipass.service;

import java.time.OffsetDateTime;

/**
 * Asks VNPay for the final state of one transaction (QueryDr), the server-to-server answer that does not depend on the
 * browser or on a public IPN URL (UNI-79 Q23, D1). Source: https://sandbox.vnpayment.vn/apis/docs/truy-van-hoan-tien/querydr&refund.html
 */
public interface VnPayGatewayClient {

    /**
     * What QueryDr answered.
     *
     * @param lookupOk          VNPay accepted the question (vnp_ResponseCode 00)
     * @param transactionStatus vnp_TransactionStatus: 00 paid, 01 not finished, 02 error, 04 reversed, 07 suspected fraud
     * @param vnpAmount         vnp_Amount as sent by VNPay (VND x 100), 0 when absent
     */
    record QueryResult(boolean lookupOk, String transactionStatus, long vnpAmount) {
        public static QueryResult unavailable() {
            return new QueryResult(false, "", 0L);
        }
    }

    // Asks about the payment sent with this reference at this creation time; returns unavailable() when VNPay cannot be reached.
    QueryResult queryTransaction(String txnRef, OffsetDateTime transactionDate, String clientIp);
}
