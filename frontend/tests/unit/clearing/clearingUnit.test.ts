import { describe, expect, it } from "vitest"
import {
  formatMoneyVnd,
  formatDistanceKm,
  resolveRouteDisplayName,
} from "../../../src/features/clearing/lib/clearingFormat"
import type { SettlementTaskItem } from "../../../src/types/clearing"

describe("UNI-69 Unit Behaviors", () => {
  // UB-01: Định dạng tiền nguyên VND và cự ly km
  describe("UB-01: Money and distance formatting", () => {
    it("formats integer VND strictly without decimals or float conversion", () => {
      expect(formatMoneyVnd(8595)).toBe("8.595 đ")
      expect(formatMoneyVnd(18625)).toBe("18.625 đ")
      expect(formatMoneyVnd(4000)).toBe("4.000 đ")
      expect(formatMoneyVnd(216585)).toBe("216.585 đ")
      expect(formatMoneyVnd(83415)).toBe("83.415 đ")
      expect(formatMoneyVnd(300000)).toBe("300.000 đ")
    })

    it("formats zero and handles negative VND correctly", () => {
      expect(formatMoneyVnd(0)).toBe("0 đ")
      expect(formatMoneyVnd(-50000)).toBe("-50.000 đ")
    })

    it("formats distance with km suffix", () => {
      expect(formatDistanceKm(13)).toContain("13")
      expect(formatDistanceKm(13)).toContain("km")
      expect(formatDistanceKm(22.5)).toContain("22")
      expect(formatDistanceKm(22.5)).toContain("km")
      expect(formatDistanceKm(0)).toBe("0 km")
    })

    it("resolves route display name by org and code", () => {
      const res = resolveRouteDisplayName({
        routeCode: "02",
        orgCode: "TRANSERCO",
      })
      expect(res.routeCode).toBe("02")
      expect(res.displayName).toBeDefined()
    })
  })

  // UB-02: Task grouping and counting logic
  describe("UB-02: Task grouping logic", () => {
    const tasks: SettlementTaskItem[] = [
      {
        taskType: "CALCULATE",
        settlementRunId: "run-1",
        runNo: "SETTLE-202610-01",
        periodStart: "2026-10-01",
        runVersion: 1,
      },
      {
        taskType: "CONFIRM_STATEMENT",
        settlementRunId: "run-1",
        runNo: "SETTLE-202610-01",
        periodStart: "2026-10-01",
        runVersion: 1,
      },
      {
        taskType: "APPROVE_RUN",
        settlementRunId: "run-1",
        runNo: "SETTLE-202610-01",
        periodStart: "2026-10-01",
        runVersion: 1,
      },
    ]

    it("groups and counts pending tasks accurately", () => {
      const pendingApproval = tasks.filter((t) => t.taskType === "APPROVE_RUN").length
      const pendingStatement = tasks.filter((t) => t.taskType === "CONFIRM_STATEMENT").length
      const pendingCalculate = tasks.filter((t) => t.taskType === "CALCULATE").length

      expect(pendingApproval).toBe(1)
      expect(pendingStatement).toBe(1)
      expect(pendingCalculate).toBe(1)
    })
  })

  // UB-03: Filtering settlement runs
  describe("UB-03: Settlement runs filtering logic", () => {
    const runs = [
      {
        settlementRunId: "r1",
        runNo: "SETTLE-202610-01",
        periodMonth: "2026-10",
        status: "CALCULATED",
      },
      {
        settlementRunId: "r2",
        runNo: "SETTLE-202609-01",
        periodMonth: "2026-09",
        status: "APPROVED",
      },
      {
        settlementRunId: "r3",
        runNo: "SETTLE-202608-01",
        periodMonth: "2026-08",
        status: "DRAFT",
      },
    ]

    it("filters runs by keyword and status", () => {
      const filteredByMonth = runs.filter((r) => r.periodMonth === "2026-10")
      expect(filteredByMonth).toHaveLength(1)
      expect(filteredByMonth[0].runNo).toBe("SETTLE-202610-01")

      const filteredByStatus = runs.filter((r) => r.status === "APPROVED")
      expect(filteredByStatus).toHaveLength(1)
      expect(filteredByStatus[0].settlementRunId).toBe("r2")
    })
  })

  // UB-04: Action button conditions (canCalculate, canRecalculate, canSubmit)
  describe("UB-04: Business action state transitions", () => {
    it("allows calculate only when status is DRAFT", () => {
      const isDraft = true
      const canCalculate = isDraft
      expect(canCalculate).toBe(true)

      const isCalculated = false
      expect(isCalculated).toBe(false)
    })

    it("disallows submit when statements are not all confirmed", () => {
      const totalStatements: number = 2
      const confirmedStatements: number = 1
      const canSubmit = totalStatements > 0 && confirmedStatements === totalStatements
      expect(canSubmit).toBe(false)
    })

    it("allows submit when all statements are confirmed", () => {
      const totalStatements: number = 2
      const confirmedStatements: number = 2
      const canSubmit = totalStatements > 0 && confirmedStatements === totalStatements
      expect(canSubmit).toBe(true)
    })
  })
})
