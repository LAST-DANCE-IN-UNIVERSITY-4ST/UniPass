/** User-facing date/time (Asia/Ho_Chi_Minh). Date-only `YYYY-MM-DD` → `DD/MM/YYYY`. */
export function formatUserWhen(raw?: string | null): string {
  if (!raw) return "—"
  const value = raw.trim()
  if (!value) return "—"
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [y, m, d] = value.split("-")
    return `${d}/${m}/${y}`
  }
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value
  return parsed.toLocaleString("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh",
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  })
}