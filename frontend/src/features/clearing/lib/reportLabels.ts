import type { SettlementApproval, SettlementRunStatus, StatementEvidence, StatementStatus } from "../../../types/clearing"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { formatFileSize, formatStaffDisplayName } from "./clearingFormat"

// The words a report prints for a status code. They are the same words the screens show (RunStatusTag, StatementStatusTag), so a
// printed report never shows a raw code such as CONFIRMED. An unknown code is printed as it came, never replaced by a guess.
// Source: .vibe/UNI-98/SPECS.md B10, G1.

const DASH = "-"

/** The status of a clearing run in words. */
export function runStatusLabel(status: SettlementRunStatus | string | undefined, t: Translate): string {
  switch (String(status ?? "").toUpperCase()) {
    case "APPROVED":
      return t("report.runStatusApproved", { fallback: "Đã phê duyệt" })
    case "LEVEL_1_APPROVED":
      return t("report.runStatusLevel1", { fallback: "Đã duyệt cấp 1" })
    case "PENDING_APPROVAL":
      return t("report.runStatusPending", { fallback: "Chờ duyệt" })
    case "CALCULATED":
      return t("report.runStatusCalculated", { fallback: "Đã tính toán" })
    case "CALCULATING":
      return t("report.runStatusCalculating", { fallback: "Đang tính toán" })
    case "REJECTED":
      return t("report.runStatusRejected", { fallback: "Bị từ chối" })
    case "VOID":
      return t("report.runStatusVoid", { fallback: "Đã hủy" })
    case "DRAFT":
      return t("report.runStatusDraft", { fallback: "Bản nháp" })
    default:
      return status ? String(status) : DASH
  }
}

/** The status of an operator statement in words; a statement the system confirmed says so. */
export function statementStatusLabel(status: StatementStatus | string | undefined, autoConfirmed: boolean | undefined, t: Translate): string {
  const code = String(status ?? "").toUpperCase().trim()
  if (autoConfirmed || code === "AUTO_CONFIRMED") return t("report.stmtStatusAuto", { fallback: "Hệ thống tự xác nhận" })
  switch (code) {
    case "CONFIRMED":
    case "FINAL":
    case "PAYOUT_SCHEDULED":
    case "PAID":
    case "PARTIALLY_PAID":
      return t("report.stmtStatusConfirmed", { fallback: "Đã xác nhận" })
    case "DISPUTED":
      return t("report.stmtStatusDisputed", { fallback: "Khiếu nại / Tranh chấp" })
    case "SUPERSEDED":
      return t("report.stmtStatusSuperseded", { fallback: "Đã thay thế (bản cũ)" })
    case "DRAFT":
      return t("report.stmtStatusDraft", { fallback: "Chờ đơn vị xác nhận" })
    default:
      return status ? String(status) : DASH
  }
}

/** The decision of one approval step in words. */
export function decisionLabel(decision: SettlementApproval["decision"] | string | undefined, t: Translate): string {
  switch (String(decision ?? "").toUpperCase()) {
    case "APPROVED":
      return t("report.decisionApproved", { fallback: "Đã duyệt" })
    case "REJECTED":
      return t("report.decisionRejected", { fallback: "Từ chối" })
    default:
      return decision ? String(decision) : DASH
  }
}

/** "Cấp 1" or "Cấp 2" from the step number the API sends. */
export function approvalLevelLabel(stepNo: number | undefined, t: Translate): string {
  return stepNo === undefined ? DASH : `${t("report.level", { fallback: "Cấp" })} ${stepNo}`
}

/** File names of the evidence with their size, one per line, or a dash when there is none. */
export function evidenceList(files: StatementEvidence[] | undefined): string {
  if (!files || files.length === 0) return DASH
  return files
    .map((file) => {
      const size = file.fileSizeBytes ?? file.sizeBytes
      return size ? `${file.fileName} (${formatFileSize(size)})` : file.fileName
    })
    .join("\n")
}

/**
 * Who decided an approval step: the name when the API sends one, otherwise the role and the organisation of the level, the same
 * words the approvals tab shows (formatStaffDisplayName with the level's default role). Source: ApprovalsTab.tsx; UNI-98 B13.
 */
export function approverDisplay(approval: SettlementApproval): { name: string; organization: string } {
  const levelOne = approval.stepNo === 1 || approval.approvalLevel === "LEVEL_1"
  return {
    name: formatStaffDisplayName(
      approval.decidedByName,
      approval.decidedBy,
      levelOne ? "Lãnh đạo Trung tâm QL&ĐH (Cấp 1)" : "Lãnh đạo Sở GTVT / STC (Cấp 2)"
    ),
    organization: levelOne
      ? "Trung tâm Quản lý & Điều hành Giao thông công cộng (FMC)"
      : approval.organizationCode || "Sở Giao thông Vận tải Hà Nội",
  }
}

/** The maker of a run for a caller who sees the maker; a dash for a caller who does not (the API sends no maker then). */
export function makerDisplay(calculatedByName: string | undefined, calculatedBy: string | undefined): string {
  if (!calculatedByName && !calculatedBy) return DASH
  return formatStaffDisplayName(calculatedByName, calculatedBy)
}

/** The confirmer of a statement: the name if the API sends one, otherwise the accountant of the operator, as the notifications say. */
export function confirmerDisplay(
  confirmedByName: string | undefined,
  confirmedBy: string | undefined,
  organizationName: string | undefined,
  t: Translate
): string {
  if (confirmedByName && confirmedByName.trim()) return confirmedByName.trim()
  if (!confirmedBy) return DASH
  return `${t("report.accountantOf", { fallback: "Kế toán" })} ${organizationName ?? ""}`.trim()
}
