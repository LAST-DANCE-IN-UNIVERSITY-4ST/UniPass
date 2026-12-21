import type { Translate } from "../../../lib/i18n/i18nContext"

export function formatRideDistance(metres: number | null, locale: string, t: Translate): string {
  if (metres == null) return t("ride.distanceUnknown", { fallback: "Chưa có" })
  const km = metres > 0 && metres < 10
    ? `< ${(0.01).toLocaleString(locale)}`
    : (metres / 1000).toLocaleString(locale, { maximumFractionDigits: 2 })
  return t("ride.distanceValue", { km, fallback: "{{km}} km" })
}
