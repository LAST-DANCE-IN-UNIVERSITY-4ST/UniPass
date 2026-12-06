const VIETNAM = "Asia/Ho_Chi_Minh"

/** ISO calendar date yyyy-MM-dd as dd/MM/yyyy for filter labels. */
export function formatBusinessDate(isoDate: string): string {
  const [y, m, d] = isoDate.split("-")
  if (!y || !m || !d) return isoDate
  return `${d.padStart(2, "0")}/${m.padStart(2, "0")}/${y}`
}

/** dd/MM/yyyy HH:mm in Vietnam time, or "—". */
export function formatWhen(iso: string | null | undefined): string {
  if (!iso) return "—"
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return "—"
  return date.toLocaleString("vi-VN", { timeZone: VIETNAM, day: "2-digit", month: "2-digit", year: "numeric", hour: "2-digit", minute: "2-digit", hour12: false })
}

/** HH:mm:ss in Vietnam time, or "—". */
export function formatClockTime(iso: string | null | undefined): string {
  if (!iso) return "—"
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return "—"
  return date.toLocaleTimeString("vi-VN", { timeZone: VIETNAM, hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false })
}

/** "18 phút" or "1 giờ 05 phút" for a whole number of minutes. */
export function formatDuration(minutes: number | null | undefined): string {
  if (minutes == null) return "—"
  if (minutes < 60) return `${minutes} phút`
  return `${Math.floor(minutes / 60)} giờ ${String(minutes % 60).padStart(2, "0")} phút`
}

/**
 * The change against the period before as text: "+12" or "−3" and, when the earlier number is not zero, the percent to one
 * decimal. Both numbers come from the server; this only compares them for display.
 */
export function changeLabel(current: number, previous: number): { text: string; direction: "up" | "down" | "same" } {
  const diff = current - previous
  if (diff === 0) return { text: "0", direction: "same" }
  const sign = diff > 0 ? "+" : "−"
  const percent = previous === 0 ? "" : ` (${sign}${(Math.round((Math.abs(diff) * 1000) / previous) / 10).toLocaleString("vi-VN")}%)`
  return { text: `${sign}${Math.abs(diff).toLocaleString("vi-VN")}${percent}`, direction: diff > 0 ? "up" : "down" }
}
