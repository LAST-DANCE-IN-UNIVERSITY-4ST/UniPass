import type { Translate } from "../../../lib/i18n/i18nContext"

/** Names passengers read. The screen never shows the stored code. */
const NAMES: Record<string, string> = {
  FREE_ELDERLY: "Người từ 60 tuổi",
  FREE_CHILD_UNDER6: "Trẻ em dưới 6 tuổi",
  FREE_POOR: "Hộ nghèo",
  FREE_DISABLED: "Người khuyết tật",
  FREE_MERIT: "Người có công",
  PRIORITY_STUDENT: "Học sinh, sinh viên",
  PRIORITY_IZ_WORKER: "Công nhân khu công nghiệp",
}

export function entitlementDisplayName(code: string | null | undefined, t: Translate): string {
  const known = code ? NAMES[code] : undefined
  if (!code || !known) {
    return t("entitlement.unknownType", { fallback: "Đối tượng ưu tiên" })
  }
  return t(`entitlement.code.${code}`, { fallback: known })
}
