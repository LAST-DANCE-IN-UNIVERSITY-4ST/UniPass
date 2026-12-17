package vn.unipass.dto.response.wallet;

/** Result of a hold. balanceVnd is the balance when the call ended; replayed is true when the ride had the hold already. */
public record FareHoldResult(long ledgerEntryId, long heldAmountVnd, int fareRuleId, long balanceVnd, boolean replayed) {
}
