import { describe, expect, it } from "vitest"
import { activeFilterCount, completionPercent, dashboardPresetRange, initialDashboardFilter, isDashboardFilterDefault, toAnalyticsQuery } from "../../../src/features/dashboard/lib/dashboardFilter"
import { changeLabel, formatDuration } from "../../../src/features/dashboard/lib/dashboardFormat"
import { toCsv } from "../../../src/features/dashboard/lib/csv"

const TODAY = "2026-11-13"

describe("dashboard filter (UNI-89 SPECS 4.11)", () => {
  it("U20 the quick periods count from today and include today", () => {
    expect(dashboardPresetRange("today", TODAY)).toEqual({ from: "2026-11-13", to: "2026-11-13" })
    expect(dashboardPresetRange("last7", TODAY)).toEqual({ from: "2026-11-07", to: "2026-11-13" })
    expect(dashboardPresetRange("month", TODAY)).toEqual({ from: "2026-11-01", to: "2026-11-13" })
  })

  it("U21 the starting filter is the last 7 days, all modes, no route, no stop; an operator starts locked to its mode", () => {
    expect(initialDashboardFilter(TODAY, null)).toMatchObject({ preset: "last7", from: "2026-11-07", to: "2026-11-13", mode: "ALL", routeIds: [], stopId: null })
    expect(initialDashboardFilter(TODAY, "METRO").mode).toBe("METRO")
  })

  it("recognises the initial 7-day default for disabling Reset", () => {
    const base = initialDashboardFilter(TODAY, null)
    expect(isDashboardFilterDefault(base, TODAY, null)).toBe(true)
    expect(isDashboardFilterDefault({ ...base, routeIds: [1] }, TODAY, null)).toBe(false)
    expect(isDashboardFilterDefault({ ...base, preset: "today", ...dashboardPresetRange("today", TODAY) }, TODAY, null)).toBe(false)
  })

  it("U22 the number of active filters counts mode, routes and stop, not the period", () => {
    const base = initialDashboardFilter(TODAY, null)
    expect(activeFilterCount(base)).toBe(0)
    expect(activeFilterCount({ ...base, mode: "BUS", routeIds: [1, 2], stopId: 5 })).toBe(3)
  })

  it("the query for the API has the period, the mode, the routes and the stop", () => {
    const base = initialDashboardFilter(TODAY, null)
    expect(toAnalyticsQuery({ ...base, mode: "BUS", routeIds: [3], stopId: 9 })).toEqual({ from: "2026-11-07", to: "2026-11-13", mode: "BUS", routeIds: [3], stopId: 9 })
  })

  it("U23 the completion rate is completed over the rides that can be judged: 3 of 5 is 60 percent, and none to judge is no rate", () => {
    expect(completionPercent(3, 5)).toBe(60)
    expect(completionPercent(1, 3)).toBe(33.3)
    expect(completionPercent(0, 0)).toBeNull()
  })

  it("U24 the change against the period before shows the difference and the percent of the earlier number", () => {
    expect(changeLabel(4, 2)).toEqual({ text: "+2 (+100%)", direction: "up" })
    expect(changeLabel(3, 4)).toEqual({ text: "−1 (−25%)", direction: "down" })
    expect(changeLabel(5, 5)).toEqual({ text: "0", direction: "same" })
    expect(changeLabel(3, 0)).toEqual({ text: "+3", direction: "up" })
  })

  it("U25 a duration under an hour is in minutes, over an hour in hours and minutes", () => {
    expect(formatDuration(18)).toBe("18 phút")
    expect(formatDuration(65)).toBe("1 giờ 05 phút")
    expect(formatDuration(null)).toBe("—")
  })

  it("U27 a text cell that would run as a spreadsheet formula gets a leading quote; numbers stay as they are", () => {
    const csv = toCsv(["a", "b"], [["=SUM(A1)", -5], ["+1", "@x"]])
    expect(csv.split("\r\n")).toEqual(["a,b", "'=SUM(A1),-5", "'+1,'@x"])
  })

  it("U26 the CSV has the header and the rows, a cell with a comma or a quote is quoted, an empty cell stays empty", () => {
    const csv = toCsv(["id", "name"], [[1, 'Ga "A", Cầu Giấy'], [2, null]])
    expect(csv.split("\r\n")).toEqual(["id,name", '1,"Ga ""A"", Cầu Giấy"', "2,"])
  })
})
