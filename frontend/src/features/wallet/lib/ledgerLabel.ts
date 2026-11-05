import type { Translate } from "../../../lib/i18n/i18nContext"
import type { LedgerEntryType } from "../../../types/wallet"

const ENTRY_LABEL: Record<LedgerEntryType, { key: string; fallback: string }> = {
  TOPUP: { key: "wallet.entryTopup", fallback: "Nạp tiền" },
  TICKET_PURCHASE: { key: "wallet.entryTicketPurchase", fallback: "Mua vé" },
  FARE_HOLD: { key: "wallet.entryFareHold", fallback: "Tạm giữ cước" },
  FARE_RELEASE: { key: "wallet.entryFareRelease", fallback: "Hoàn tạm giữ" },
  FARE_CHARGE: { key: "wallet.entryFareCharge", fallback: "Trừ cước" },
  SUPPLEMENT_CHARGE: { key: "wallet.entrySupplementCharge", fallback: "Phụ thu" },
  REFUND: { key: "wallet.entryRefund", fallback: "Hoàn tiền" },
  ADJUSTMENT: { key: "wallet.entryAdjustment", fallback: "Điều chỉnh" },
  REVERSAL: { key: "wallet.entryReversal", fallback: "Bút toán đảo" },
}

/** The display name of a ledger entry type, falling back to the raw code for one the dictionary does not list. */
export function ledgerEntryLabel(t: Translate, entryType: LedgerEntryType): string {
  const label = ENTRY_LABEL[entryType]
  return label ? t(label.key, { fallback: label.fallback }) : entryType
}
