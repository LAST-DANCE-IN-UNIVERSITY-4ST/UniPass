import { describe, expect, it } from "vitest"
import type { Translate } from "../../../src/lib/i18n/i18nContext"
import type { SettlementLine } from "../../../src/types/clearing"
import { lineSums } from "../../../src/features/clearing/lib/reportDocs"
import {
  approverDisplay,
  confirmerDisplay,
  decisionLabel,
  evidenceList,
  makerDisplay,
  runStatusLabel,
  statementStatusLabel,
} from "../../../src/features/clearing/lib/reportLabels"

// UNI-98 TEST.md U12, U13: the words the reports print for a code, and the sums that never net a debit line.

const t: Translate = (key, options) => (options?.fallback ? String(options.fallback) : key)

describe("report labels (U12)", () => {
  it.each([
    ["APPROVED", "Đã phê duyệt"],
    ["LEVEL_1_APPROVED", "Đã duyệt cấp 1"],
    ["PENDING_APPROVAL", "Chờ duyệt"],
    ["CALCULATED", "Đã tính toán"],
    ["CALCULATING", "Đang tính toán"],
    ["REJECTED", "Bị từ chối"],
    ["VOID", "Đã hủy"],
    ["DRAFT", "Bản nháp"],
  ])("U12 the run status %s is printed as %s (the words of RunStatusTag)", (code, label) => {
    expect(runStatusLabel(code, t)).toBe(label)
  })

  it.each([
    ["CONFIRMED", false, "Đã xác nhận"],
    ["FINAL", false, "Đã xác nhận"],
    ["PAID", false, "Đã xác nhận"],
    ["AUTO_CONFIRMED", false, "Hệ thống tự xác nhận"],
    ["CONFIRMED", true, "Hệ thống tự xác nhận"],
    ["DISPUTED", false, "Khiếu nại / Tranh chấp"],
    ["SUPERSEDED", false, "Đã thay thế (bản cũ)"],
    ["DRAFT", false, "Chờ đơn vị xác nhận"],
  ])("U12 the statement status %s (auto %s) is printed as %s (the words of StatementStatusTag)", (code, auto, label) => {
    expect(statementStatusLabel(code, auto, t)).toBe(label)
  })

  it("U12 the decision is printed in words", () => {
    expect(decisionLabel("APPROVED", t)).toBe("Đã duyệt")
    expect(decisionLabel("REJECTED", t)).toBe("Từ chối")
  })

  it("U12 an unknown code is printed as it came, and a missing one as a dash; nothing is guessed", () => {
    expect(runStatusLabel("SOMETHING_NEW", t)).toBe("SOMETHING_NEW")
    expect(statementStatusLabel("SOMETHING_NEW", undefined, t)).toBe("SOMETHING_NEW")
    expect(runStatusLabel(undefined, t)).toBe("-")
  })

  it("T27 the files of a statement are printed with name and size, one per line, and a dash when there are none", () => {
    expect(evidenceList([{ evidenceId: 1, fileName: "doi-chieu.pdf", fileSizeBytes: 123456, uploadedAt: "2026-11-05T03:00:00Z" }])).toBe("doi-chieu.pdf (120.6 KB)")
    expect(evidenceList([])).toBe("-")
    expect(evidenceList(undefined)).toBe("-")
  })
})

describe("who is printed (T28, T29)", () => {
  it("T28 a level 1 approval with no name is printed with the role and the organisation of the level, as the approvals tab shows", () => {
    const who = approverDisplay({
      settlementApprovalId: 1, settlementRunId: "r", stepNo: 1, approvalLevel: "LEVEL_1", runVersion: 1, decision: "APPROVED", decidedBy: "u", decidedAt: "2026-11-06T02:00:00Z",
    })

    expect(who.name).toBe("Lãnh đạo Trung tâm QL&ĐH (Cấp 1)")
    expect(who.organization).toContain("Trung tâm Quản lý & Điều hành Giao thông công cộng")
  })

  it("T28 a name sent by the API wins over the role", () => {
    const who = approverDisplay({
      settlementApprovalId: 1, settlementRunId: "r", stepNo: 2, approvalLevel: "LEVEL_2", runVersion: 1, decision: "APPROVED", decidedBy: "u", decidedByName: "Nguyễn Văn An", decidedAt: "2026-11-06T02:00:00Z",
    })

    expect(who.name).toBe("Nguyễn Văn An")
  })

  it("T29 a caller who does not see the maker gets a dash, not a made-up maker", () => {
    expect(makerDisplay(undefined, undefined)).toBe("-")
    expect(makerDisplay("Lê Văn Cường", "u")).toBe("Lê Văn Cường")
  })

  it("T27 the confirmer is the name when the API sends it, the operator's accountant otherwise, a dash when nobody confirmed", () => {
    expect(confirmerDisplay("Trần Thị Bình", "u", "Metro", t)).toBe("Trần Thị Bình")
    expect(confirmerDisplay(undefined, "u", "Hà Nội Metro", t)).toBe("Kế toán Hà Nội Metro")
    expect(confirmerDisplay(undefined, undefined, "Hà Nội Metro", t)).toBe("-")
  })
})

function line(over: Partial<SettlementLine>): SettlementLine {
  return {
    settlementLineId: 1, settlementRunId: "r", organizationId: 1, revenueClass: "SINGLE_BUS", fundingSource: "USER", amountVnd: 0, ...over,
  }
}

describe("lineSums (U13, T30)", () => {
  it("T30 U13 credit lines add up and the debit line stays apart, never netted: 50.000 + 100.000 = 150.000 and DR 150.000 apart", () => {
    const sums = lineSums([
      line({ amountVnd: 50_000, aiBoardings: 10, biDistanceKm: 12.5 }),
      line({ amountVnd: 100_000, aiBoardings: 20, biDistanceKm: 25 }),
      line({ amountVnd: 150_000, direction: "DR", aiBoardings: 30, biDistanceKm: 37.5 }),
    ])

    expect(sums.creditAmountVnd).toBe(150_000)
    expect(sums.debitAmountVnd).toBe(150_000)
    expect(sums.creditCount).toBe(2)
    expect(sums.debitCount).toBe(1)
    expect(sums.boardings).toBe(30)
    expect(sums.distanceKm).toBe(37.5)
  })

  it("U13 a line with no boardings or distance leaves the total undefined (printed as a dash), not zero", () => {
    const sums = lineSums([line({ amountVnd: 1_000 })])

    expect(sums.boardings).toBeUndefined()
    expect(sums.distanceKm).toBeUndefined()
    expect(sums.creditAmountVnd).toBe(1_000)
  })

  it("U13 the distance falls back to metres divided by 1000 when kilometres are missing", () => {
    expect(lineSums([line({ totalDistanceM: 6_700 })]).distanceKm).toBe(6.7)
  })
})
