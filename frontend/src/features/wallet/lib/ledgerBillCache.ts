import type { LedgerEntryDto } from "../../../types/wallet"

const PREFIX = "unipass.ledgerBill."

/** Keeps the line the passenger just opened so the bill page shows it at once, also after a reload of that tab (UNI-89 S3). */
export function rememberLedgerEntry(entry: LedgerEntryDto): void {
  try {
    window.sessionStorage.setItem(`${PREFIX}${entry.ledgerEntryId}`, JSON.stringify(entry))
  } catch {
    // Storage can be blocked; the bill page then loads the line from the statement instead.
  }
}

function isLedgerEntry(value: unknown): value is LedgerEntryDto {
  const entry = value as Partial<LedgerEntryDto> | null
  return (
    entry !== null &&
    typeof entry === "object" &&
    typeof entry.ledgerEntryId === "number" &&
    typeof entry.amountVnd === "number" &&
    typeof entry.postedAt === "string" &&
    typeof entry.entryType === "string"
  )
}

/** The remembered line with this id, or null when there is none. */
export function recallLedgerEntry(ledgerEntryId: number): LedgerEntryDto | null {
  try {
    const raw = window.sessionStorage.getItem(`${PREFIX}${ledgerEntryId}`)
    if (!raw) return null
    const parsed: unknown = JSON.parse(raw)
    return isLedgerEntry(parsed) ? parsed : null
  } catch {
    return null
  }
}
