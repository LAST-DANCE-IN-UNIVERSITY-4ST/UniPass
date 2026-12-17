import { describe, expect, it } from "vitest"
import { isWithinSpendingLimit, MAX_SPENDING_DAYS, spendingMonthRange, spendingRangePreset } from "../../../src/features/spending/lib/spendingRange"

const TODAY = "2026-11-13"

describe("spendingRangePreset (UNI-89 U8, SPECS 4.8)", () => {
  it("U8 this month runs from the 1st to today", () => {
    expect(spendingRangePreset("thisMonth", TODAY)).toEqual({ from: "2026-11-01", to: "2026-11-13" })
  })

  it("U8 last month is the whole of October", () => {
    expect(spendingRangePreset("lastMonth", TODAY)).toEqual({ from: "2026-10-01", to: "2026-10-31" })
  })

  it("U8 seven days ends today and counts today", () => {
    expect(spendingRangePreset("last7", TODAY)).toEqual({ from: "2026-11-07", to: "2026-11-13" })
  })

  it("today is one day", () => {
    expect(spendingRangePreset("today", TODAY)).toEqual({ from: "2026-11-13", to: "2026-11-13" })
  })

  it("a picked month covers the whole month, February of a non-leap year included", () => {
    expect(spendingMonthRange("2026-02")).toEqual({ from: "2026-02-01", to: "2026-02-28" })
  })

  it("U28 a period of 366 days is allowed, 367 days is not, and a period that ends before it starts is not", () => {
    expect(MAX_SPENDING_DAYS).toBe(366)
    // 31 December 2025 to 31 December 2026, both included, is 366 days; one day earlier makes 367.
    expect(isWithinSpendingLimit("2025-12-31", "2026-12-31")).toBe(true)
    expect(isWithinSpendingLimit("2025-12-30", "2026-12-31")).toBe(false)
    expect(isWithinSpendingLimit("2026-11-30", "2026-11-01")).toBe(false)
  })
})
