import { describe, expect, it } from "vitest"
import { boundsOf, drawablePoints, isValidCoordinate } from "../../../src/features/gate/lib/mapGeometry"

describe("mapGeometry (UNI-79 U11, U12)", () => {
  it("U11 the bounds hold every point, and one point still gets a usable box", () => {
    const box = boundsOf([
      { latitude: 21.028169, longitude: 105.827364 },
      { latitude: 20.949796, longitude: 105.748407 },
    ])
    expect(box).toEqual([
      [20.949796, 105.748407],
      [21.028169, 105.827364],
    ])
    const single = boundsOf([{ latitude: 21, longitude: 105.8 }])
    expect(single).not.toBeNull()
    expect(single![0][0]).toBeLessThan(21)
    expect(single![1][0]).toBeGreaterThan(21)
    expect(boundsOf([])).toBeNull()
  })

  it("U12 refuses NaN and out-of-range coordinates", () => {
    expect(isValidCoordinate(Number.NaN, 105)).toBe(false)
    expect(isValidCoordinate(91, 105)).toBe(false)
    expect(isValidCoordinate(21, 181)).toBe(false)
    expect(isValidCoordinate(21.0, 105.8)).toBe(true)
    expect(drawablePoints([{ latitude: 21, longitude: 105 }, { latitude: 200, longitude: 105 }])).toHaveLength(1)
  })
})
