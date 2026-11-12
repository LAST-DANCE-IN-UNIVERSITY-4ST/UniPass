import type { Translate } from "../../../lib/i18n/i18nContext"
import type { LedgerEntryType, LedgerSummaryCode } from "../../../types/wallet"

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

const STORY: Record<LedgerSummaryCode, { key: string; fallback: string }> = {
  HOLD_OPEN: {
    key: "wallet.storyHoldOpen",
    fallback: "Giữ đến cuối tuyến xe buýt. Xuống xe sẽ hoàn phần không đi.",
  },
  HOLD_KEPT: {
    key: "wallet.storyKept",
    fallback: "Quên quẹt xuống, khoản giữ không được hoàn.",
  },
  RELEASE: {
    key: "wallet.storyRelease",
    fallback: "Hoàn phần thừa vì xuống trước cuối tuyến.",
  },
  CHARGE: {
    key: "wallet.storyCharge",
    fallback: "Metro trừ một lần vì giá đã biết lúc vào cổng.",
  },
  TICKET: {
    key: "wallet.storyTicket",
    fallback: "Đã mua vé tháng. Các chuyến sau không trừ ví.",
  },
  TRIP: {
    key: "wallet.storyTrip",
    fallback: "Đã xuống xe. Phần không đi đã hoàn vào ví.",
  },
}

/** The business sentence for a statement line. The API chooses the code; this only translates it. */
export function ledgerStory(t: Translate, summaryCode: LedgerSummaryCode | null): string | null {
  if (!summaryCode) return null
  const story = STORY[summaryCode]
  return story ? t(story.key, { fallback: story.fallback }) : null
}

export function formatVnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")}đ`
}
