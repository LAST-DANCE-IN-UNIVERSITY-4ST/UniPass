package vn.unipass.dto.response.wallet;

/** Result of a one-time charge. balanceVnd is the balance when the call ended; replayed is true when the ride was charged already. */
public record FareChargeResult(long ledgerEntryId, long chargedAmountVnd, int fareRuleId, long balanceVnd, boolean replayed) {
}
