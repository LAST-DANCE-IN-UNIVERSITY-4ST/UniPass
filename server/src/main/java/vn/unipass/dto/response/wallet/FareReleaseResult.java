package vn.unipass.dto.response.wallet;

/**
 * Result of a release. ledgerEntryId is empty when nothing was given back (the real fare used the whole hold, or the rider
 * never alighted and the caller did not call at all). balanceVnd is the balance when the call ended.
 */
public record FareReleaseResult(long releasedAmountVnd, Long ledgerEntryId, long balanceVnd, boolean replayed) {
}
