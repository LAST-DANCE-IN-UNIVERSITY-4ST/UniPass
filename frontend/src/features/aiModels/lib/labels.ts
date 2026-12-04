import type { Translate } from "../../../lib/i18n/i18nContext"
import type { DatasetSource } from "../../../types/aiModel"

/** Plain name of the one algorithm (UNI-91 SPECS Q64). */
export function algorithmName(t: Translate): string {
  return t("aiModels.algo.LOGIT.name", { fallback: "Mô hình lựa chọn" })
}

/** Short name of where a dataset comes from. */
export function sourceName(source: DatasetSource, t: Translate): string {
  const fallback: Record<DatasetSource, string> = { BUILT_IN: "Gốc", REAL: "Dữ liệu thật", SIMULATED: "Mô phỏng", UPLOADED: "Tải lên" }
  return t(`aiModels.source.${source}`, { fallback: fallback[source] })
}

/** Plain name of an entitlement type by its code (tblEntitlementType.EntitlementCode); an unknown code shows itself. UNI-91 SPECS 1.56. */
export function entitlementName(code: string, t: Translate): string {
  const fallback: Record<string, string> = {
    NONE: "Không có ưu đãi",
    NONE_PASS: "Có vé thời gian",
    FREE_ELDERLY: "Người từ 60 tuổi",
    FREE_CHILD_UNDER6: "Trẻ dưới 6 tuổi",
    FREE_DISABLED: "Người khuyết tật",
    FREE_MERIT: "Người có công",
    FREE_POOR: "Hộ nghèo",
    PRIORITY_STUDENT: "Học sinh, sinh viên",
    PRIORITY_IZ_WORKER: "Công nhân khu công nghiệp",
  }
  return t(`aiModels.entitlement.${code}`, { fallback: fallback[code] ?? code })
}

/** "Hộ nghèo: 225 · Người từ 60 tuổi: 220 ...": the queries of each entitlement type in one line. */
export function entitlementLine(counts: Record<string, number>, t: Translate): string {
  return Object.entries(counts)
    .map(([code, count]) => `${entitlementName(code, t)}: ${count}`)
    .join(" · ")
}

/** A list of entitlement codes as plain names; an empty list means the passenger had none. */
export function entitlementList(codes: readonly string[], t: Translate): string {
  return codes.length === 0 ? entitlementName("NONE", t) : codes.map((code) => entitlementName(code, t)).join(", ")
}

/** A date and time in the user's locale; an unreadable or missing value is shown as it came. */
export function formatDateTime(iso?: string | null): string {
  if (!iso) return "—"
  const date = new Date(iso)
  return Number.isNaN(date.getTime()) ? iso : date.toLocaleString()
}
