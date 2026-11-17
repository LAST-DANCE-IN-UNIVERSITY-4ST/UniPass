package vn.unipass.service;

import java.util.UUID;
import vn.unipass.dto.response.refund.ConcessionRefundReceiptResponse;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.PassengerEntitlement;

/**
 * Refunds the price difference of month passes bought before a concession was approved, and shows the refund bill.
 * Source: .vibe/UNI-90/SPECS.md sections 4b and 4c; docs/database/06-ticket-sales.md change log of 17/11/2026.
 */
public interface ConcessionRefundService {

    /**
     * Refunds every eligible month pass of the entitlement's passenger to the wallet in its own transaction (the caller runs it after
     * the approval has committed, so a refund error never undoes the approval), writes the
     * bill and tells the passenger. Returns the receipt id, or an empty Optional when nothing is eligible and so no bill exists. A pass that cannot be refunded for a known reason is skipped and logged; the approval is never refused.
     */
    java.util.Optional<UUID> refundOnApproval(PassengerEntitlement entitlement, EntitlementType type, UUID reviewerUserAccountId);

    /** The bill, only when it belongs to the logged-in passenger; otherwise REFUND_RECEIPT_NOT_FOUND. Source: UNI-90 R9. */
    ConcessionRefundReceiptResponse getMyReceipt(UUID receiptId);

    /** The bill of any owner, for the mail renderer that runs without a logged-in user. Source: UNI-90 R8. */
    ConcessionRefundReceiptResponse getReceiptForMail(UUID receiptId);
}
