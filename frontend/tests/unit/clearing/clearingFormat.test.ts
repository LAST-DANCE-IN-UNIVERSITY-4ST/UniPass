import { describe, expect, it } from "vitest"
import {
  formatDate,
  formatDateTime,
  formatMoneyVnd,
  formatPeriodMonth,
} from "../../../src/features/clearing/lib/clearingFormat"

// Expected strings come from UNI-79 SPECS Answers Q1, Q3 and Q5, not from the code's own output.
describe("clearing display formats (UNI-79)", () => {
  it("U1 shows an integer VND amount with dots and the đ sign", () => {
    expect(formatMoneyVnd(1234567)).toBe("1.234.567 đ")
  })

  it("U2 shows a period start date as MM/yyyy", () => {
    expect(formatPeriodMonth("2026-10-01")).toBe("10/2026")
  })

  it("U3 falls back to the run number when there is no period start", () => {
    expect(formatPeriodMonth(undefined, "CLR-20261001-001")).toBe("10/2026")
  })

  it("U4 shows a date-only value as dd/MM/yyyy without any time-zone shift", () => {
    expect(formatDate("2026-10-01")).toBe("01/10/2026")
  })

  it("U5 shows an instant in Vietnam time, dd/MM/yyyy HH:mm", () => {
    expect(formatDateTime("2026-10-31T17:30:00Z")).toBe("01/11/2026 00:30")
  })
})
