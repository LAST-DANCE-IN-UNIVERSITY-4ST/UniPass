import dayjs from "dayjs"

export type SpendingPreset = "today" | "last7" | "thisMonth" | "lastMonth"

export type SpendingRange = { from: string; to: string }

const DAY = "YYYY-MM-DD"

/** The days a quick button stands for, counted from `today` (UNI-89 4.8). Both ends are included. */
export function spendingRangePreset(preset: SpendingPreset, today: string | Date): SpendingRange {
  const now = dayjs(today)
  switch (preset) {
    case "today":
      return { from: now.format(DAY), to: now.format(DAY) }
    case "last7":
      return { from: now.subtract(6, "day").format(DAY), to: now.format(DAY) }
    case "thisMonth":
      return { from: now.startOf("month").format(DAY), to: now.format(DAY) }
    case "lastMonth": {
      const previous = now.subtract(1, "month")
      return { from: previous.startOf("month").format(DAY), to: previous.endOf("month").format(DAY) }
    }
  }
}

/** The whole calendar month of a "yyyy-MM" value, as a range. */
export function spendingMonthRange(month: string): SpendingRange {
  const first = dayjs(`${month}-01`)
  return { from: first.format(DAY), to: first.endOf("month").format(DAY) }
}

/** The longest period the statistics API accepts, in days (SpendingPeriodCalculator.MAX_DAYS, UNI-89 PLAN section 2). */
export const MAX_SPENDING_DAYS = 366

/** True when from..to, both included, is at most {@link MAX_SPENDING_DAYS} days. */
export function isWithinSpendingLimit(from: string, to: string): boolean {
  const days = dayjs(to).diff(dayjs(from), "day") + 1
  return days >= 1 && days <= MAX_SPENDING_DAYS
}
