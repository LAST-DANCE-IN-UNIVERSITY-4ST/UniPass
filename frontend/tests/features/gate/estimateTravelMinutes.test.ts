import { describe, expect, it } from "vitest"
import { estimateTravelMinutes } from "../../../src/features/gate/lib/estimateTravelMinutes"

describe("estimateTravelMinutes", () => {
  it("returns 0 for non-positive distance", () => {
    expect(estimateTravelMinutes(0, "BUS")).toBe(0)
    expect(estimateTravelMinutes(-100, "METRO")).toBe(0)
  })

  it("estimates bus minutes from metres", () => {
    // 6 km at 18 km/h → 20 minutes
    expect(estimateTravelMinutes(6000, "BUS")).toBe(20)
  })

  it("estimates metro minutes from metres", () => {
    // 12.5 km at 32 km/h → ~23 minutes
    expect(estimateTravelMinutes(12_500, "METRO")).toBe(23)
  })
})
