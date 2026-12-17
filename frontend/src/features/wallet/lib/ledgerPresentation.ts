import type { LedgerEntryDto } from "../../../types/wallet"

const VIETNAM = "Asia/Ho_Chi_Minh"

/** The calendar day (yyyy-MM-dd) of an instant in Vietnam time, so 23:30 and 00:30 do not fall on the wrong day (UNI-89 S1). */
export function vietnamDay(value: string | number | Date): string {
  const parts = new Intl.DateTimeFormat("en-CA", { timeZone: VIETNAM, year: "numeric", month: "2-digit", day: "2-digit" }).formatToParts(
    new Date(value),
  )
  const pick = (type: string) => parts.find((part) => part.type === type)?.value ?? ""
  return `${pick("year")}-${pick("month")}-${pick("day")}`
}

export type LedgerDayGroup = {
  /** yyyy-MM-dd in Vietnam time. */
  day: string
  kind: "today" | "yesterday" | "date"
  items: LedgerEntryDto[]
}

/** Groups statement lines under their day, keeping the order the server sent (newest first). `now` is the clock of the screen. */
export function groupByDay(items: readonly LedgerEntryDto[], now: Date = new Date()): LedgerDayGroup[] {
  const today = vietnamDay(now)
  const yesterday = vietnamDay(new Date(now.getTime() - 24 * 60 * 60 * 1000))
  const groups: LedgerDayGroup[] = []
  for (const item of items) {
    const day = vietnamDay(item.postedAt)
    const last = groups[groups.length - 1]
    if (last && last.day === day) {
      last.items.push(item)
    } else {
      groups.push({ day, kind: day === today ? "today" : day === yesterday ? "yesterday" : "date", items: [item] })
    }
  }
  return groups
}

export type LedgerTone = "in" | "out" | "hold"

/** The sign, the amount and the tone to show for one line. The amount is a number the API sent; nothing is added or computed. */
export function ledgerDisplayAmount(entry: LedgerEntryDto): { sign: "+" | "−"; amountVnd: number; tone: LedgerTone } {
  if (entry.cardKind === "TRIP") {
    const settled = entry.paidVnd
    if (settled != null) return { sign: "−", amountVnd: settled, tone: "out" }
    return { sign: "−", amountVnd: entry.heldVnd ?? entry.amountVnd, tone: "hold" }
  }
  if (entry.direction === "CR") return { sign: "+", amountVnd: entry.amountVnd, tone: "in" }
  return { sign: "−", amountVnd: entry.amountVnd, tone: entry.entryType === "FARE_HOLD" ? "hold" : "out" }
}

export type LedgerStatus = "holding" | "settled" | "success"

/** HOLD_OPEN is still held, HOLD_KEPT was closed without a release, everything else is done. */
export function ledgerStatus(entry: LedgerEntryDto): LedgerStatus {
  if (entry.summaryCode === "HOLD_OPEN") return "holding"
  if (entry.summaryCode === "HOLD_KEPT") return "settled"
  return "success"
}
