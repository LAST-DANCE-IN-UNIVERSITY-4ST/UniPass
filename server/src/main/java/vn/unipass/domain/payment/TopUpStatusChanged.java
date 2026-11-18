package vn.unipass.domain.payment;

import vn.unipass.enums.PaymentStatus;

/**
 * A gateway top-up left PENDING (credited, or ended as failed). Published inside the transaction that wrote it and
 * delivered to listeners only after that transaction commits, so a screen is told only about a result that is stored
 * (UNI-83 W4). Carries no wallet id and no payment id.
 *
 * @param appTransId the ZaloPay order code of the top-up
 * @param status     the new status
 */
public record TopUpStatusChanged(String appTransId, PaymentStatus status) {
}
