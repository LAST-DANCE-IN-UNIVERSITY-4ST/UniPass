import { describe, expect, it } from "vitest"
import { formatDistanceMetres } from "../../../src/features/gate/lib/formatDistance"

describe("formatDistanceMetres", () => {
  it("formats metres under 1000", () => {
    expect(formatDistanceMetres(700)).toBe("700 m")
  })

  it("formats kilometres", () => {
    expect(formatDistanceMetres(6000)).toContain("km")
  })
})
