package vn.unipass.domain.ledger;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;

/** A ledger line as read back. Lines are never changed after they are written (docs/database/05-account-wallet.md §4.5). */
public record LedgerEntryRecord(long ledgerEntryId, LocalDate businessDate, OffsetDateTime postedAt,
        UUID transitAccountId, LedgerEntryType entryType, LedgerDirection direction, long amountVnd,
        long balanceAfterVnd, LedgerSource source, Long reversalOfLedgerEntryId, LocalDate reversalOfBusinessDate) {
}
