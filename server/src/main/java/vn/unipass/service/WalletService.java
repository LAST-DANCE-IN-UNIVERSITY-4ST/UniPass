package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.UUID;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.enums.LedgerCategory;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.dto.request.wallet.TopUpRequest;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.wallet.LedgerEntryResponse;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;

public interface WalletService {

    WalletBalanceResponse getBalance(UUID transitAccountId);

    /**
     * Adds a positive amount to the caller's own active wallet. Needs a non-blank Idempotency-Key; a repeat with the same key
     * and amount returns the first result, the same key with a different amount is IDEMPOTENCY_CONFLICT (UNI-72 Q8).
     */
    IdempotentResult<WalletBalanceResponse> topUp(UUID transitAccountId, TopUpRequest request, String idempotencyKey);

    /**
     * The caller's own statement, newest first, optionally limited to [from, to], one entry type and one chip (category). from after to is a 400. With no type, a hold
     * and its release on the same ride are one card (docs/database/05-account-wallet.md §6).
     */
    PageResponse<LedgerEntryResponse> getLedger(UUID transitAccountId, OffsetDateTime from, OffsetDateTime to,
            LedgerEntryType entryType, LedgerCategory category, int page, int size);
}
