import type { Locale } from "../../../lib/i18n/i18nContext"
import type { NotificationDto } from "../../../types/notification"

const VIETNAM = "Asia/Ho_Chi_Minh"

/** Writes a notification time in the viewer's language, in Vietnam time, for example 11/11/2026 14:05. Source: UNI-81 Q16. */
export function formatNotificationTime(iso: string, locale: Locale): string {
  return new Date(iso).toLocaleString(locale === "vi" ? "vi-VN" : "en-GB", {
    timeZone: VIETNAM,
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  })
}

/** "5 phút trước", "hôm qua", or the full date after a week. `now` is a parameter so the result can be tested. */
export function formatRelativeTime(iso: string, locale: Locale, now: number = Date.now()): string {
  const diffSeconds = Math.round((new Date(iso).getTime() - now) / 1000)
  const abs = Math.abs(diffSeconds)
  const formatter = new Intl.RelativeTimeFormat(locale === "vi" ? "vi" : "en", { numeric: "auto" })
  if (abs < 60) return formatter.format(0, "second")
  if (abs < 3_600) return formatter.format(Math.round(diffSeconds / 60), "minute")
  if (abs < 86_400) return formatter.format(Math.round(diffSeconds / 3_600), "hour")
  if (abs < 7 * 86_400) return formatter.format(Math.round(diffSeconds / 86_400), "day")
  return formatNotificationTime(iso, locale)
}

export type DayBucket = "today" | "yesterday" | "earlier"

export interface DayGroup {
  bucket: DayBucket
  items: NotificationDto[]
}

// The calendar day in Vietnam time, so "today" follows the business day and not the browser's zone.
function vietnamDay(time: number): string {
  return new Date(time).toLocaleDateString("en-CA", { timeZone: VIETNAM })
}

/** Splits a newest-first list into Today, Yesterday and Earlier, keeping the order and dropping empty groups. */
export function groupByDay(items: readonly NotificationDto[], now: number = Date.now()): DayGroup[] {
  const today = vietnamDay(now)
  const yesterday = vietnamDay(now - 86_400_000)
  const groups: DayGroup[] = []
  for (const item of items) {
    const day = vietnamDay(new Date(item.createdAt).getTime())
    const bucket: DayBucket = day === today ? "today" : day === yesterday ? "yesterday" : "earlier"
    const last = groups[groups.length - 1]
    if (last && last.bucket === bucket) {
      last.items.push(item)
    } else {
      groups.push({ bucket, items: [item] })
    }
  }
  return groups
}
