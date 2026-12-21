import { expect, it } from "vitest"
import { getStaffExceptionSummary, listStaffExceptions, type StaffExceptionTableParams } from "../../../src/services/dashboardService"
import { installFakeApi, ok } from "../../support/fakeApi"

it("shares exception filters with the chart and keeps kind, sorting and pagination on the list", async () => {
  const query = { from: "2026-11-01", to: "2026-11-10", mode: "BUS" as const, routeIds: [1, 2], stopId: 3 }
  const table: StaffExceptionTableParams = {
    kinds: ["TAP_DENIED"], routeCodes: ["B1", "B2"], stopNames: ["Ga A"], details: ["__EMPTY__"],
    businessDates: ["2026-11-02"], sortBy: "kind", sortDir: "asc",
  }
  const counts = { TAP_DENIED: 5, RIDE_OVERDUE: 2, RIDE_EXIT_INFERRED: 0, FRAUD_ALERT: 0 }
  const url = "/api/v1/dashboard/exceptions"
  const filters = "from=2026-11-01&to=2026-11-10&mode=BUS&routeIds=1%2C2&stopId=3&routeCode=B1&routeCode=B2&stopName=Ga+A&detail=__EMPTY__&businessDate=2026-11-02"
  const calls = installFakeApi({
    [`GET ${url}/summary?${filters}`]: ok(counts),
    [`GET ${url}?${filters}&kind=TAP_DENIED&sortBy=kind&sortDir=asc&page=1&size=10`]: ok({ items: [], totalElements: 5 }),
  })

  expect(await getStaffExceptionSummary(query, table)).toEqual(counts)
  expect((await listStaffExceptions(query, table, 1, 10)).totalElements).toBe(5)
  expect(calls).toHaveLength(2)
})
