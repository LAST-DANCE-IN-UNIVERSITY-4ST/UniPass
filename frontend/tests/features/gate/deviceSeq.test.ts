import { describe, expect, it } from "vitest"
import { nextDeviceSeq } from "../../../src/features/gate/lib/deviceSeq"

describe("nextDeviceSeq (UNI-89 Q18)", () => {
  it("starts from the clock, never from 1, so a reloaded page does not repeat an old number", () => {
    expect(nextDeviceSeq(1_800_000_000_000)).toBe(1_800_000_000_000)
  })

  it("rises by at least one when two calls fall in the same millisecond", () => {
    const first = nextDeviceSeq(1_900_000_000_000)
    const second = nextDeviceSeq(1_900_000_000_000)
    expect(second).toBe(first + 1)
  })

  it("never goes back when the clock does", () => {
    const first = nextDeviceSeq(2_000_000_000_000)
    expect(nextDeviceSeq(1_000)).toBeGreaterThan(first)
  })
})
