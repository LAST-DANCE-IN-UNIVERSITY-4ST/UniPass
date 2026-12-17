import { describe, expect, it } from "vitest"
import { EMPTY_RIDE_FILTER, hasRideFilter, toRideQuery } from "../../../src/features/ride/lib/rideFilter"

describe("toRideQuery (UNI-80 U6, SPECS Q8)", () => {
  it("U6 a chosen day covers the whole day in Vietnam time", () => {
    const query = toRideQuery({ ...EMPTY_RIDE_FILTER, fromDay: "2026-10-20", toDay: "2026-10-21" })
    expect(query.from).toBe("2026-10-20T00:00:00.000+07:00")
    expect(query.to).toBe("2026-10-21T23:59:59.999+07:00")
  })

  it("U6 the text is trimmed and kept at 100 characters", () => {
    expect(toRideQuery({ ...EMPTY_RIDE_FILTER, text: "  Cát Linh  " }).q).toBe("Cát Linh")
    expect(toRideQuery({ ...EMPTY_RIDE_FILTER, text: "x".repeat(150) }).q).toHaveLength(100)
  })

  it.each([
    { id: "empty", text: "" },
    { id: "one character", text: "a" },
    { id: "only spaces", text: "     " },
  ])("U6 a $id text is left out", ({ text }) => {
    expect(toRideQuery({ ...EMPTY_RIDE_FILTER, text }).q).toBeUndefined()
  })

  it("U6 mode ALL sends nothing and BUS or METRO is sent as is", () => {
    expect(toRideQuery(EMPTY_RIDE_FILTER).mode).toBeUndefined()
    expect(toRideQuery({ ...EMPTY_RIDE_FILTER, mode: "METRO" }).mode).toBe("METRO")
  })

  it("U6 hasRideFilter is false for the empty filter and for a one character text", () => {
    expect(hasRideFilter(EMPTY_RIDE_FILTER)).toBe(false)
    expect(hasRideFilter({ ...EMPTY_RIDE_FILTER, text: "a" })).toBe(false)
    expect(hasRideFilter({ ...EMPTY_RIDE_FILTER, mode: "BUS" })).toBe(true)
  })
})
