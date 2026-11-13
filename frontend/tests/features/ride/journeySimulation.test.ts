import { describe, expect, it } from "vitest"
import { DEFAULT_SECONDS_PER_STAGE, resolveSecondsPerStage, simulatedPosition } from "../../../src/features/ride/lib/journeySimulation"

// Three stops on a straight line: stop 0 (0, 0), stop 1 (0, 10), stop 2 (0, 20). One stage = 5 seconds (SPECS Q9b (1), default 5).
const STOPS = [
  { latitude: 0, longitude: 0 },
  { latitude: 0, longitude: 10 },
  { latitude: 0, longitude: 20 },
]

describe("simulatedPosition (UNI-89 U3 to U7)", () => {
  it("U3 starts at the boarding stop", () => {
    expect(simulatedPosition(STOPS, 0, 5)).toMatchObject({ latitude: 0, longitude: 0, stageIndex: 0, done: false })
  })

  it("U4 stands half way between the first two stops after half a stage", () => {
    expect(simulatedPosition(STOPS, 2_500, 5)).toMatchObject({ latitude: 0, longitude: 5, stageIndex: 0, done: false })
  })

  it("U5 stops at the last stop and does not run past the end of the route", () => {
    expect(simulatedPosition(STOPS, 600_000, 5)).toMatchObject({ longitude: 20, stageIndex: 2, done: true })
  })

  it("U6 stands at the alighting stop at once after a tap-out, whatever the clock says", () => {
    expect(simulatedPosition(STOPS, 1_000, 5, 1)).toMatchObject({ longitude: 10, stageIndex: 1, done: true })
  })

  it("U7 an unusable setting falls back to the default of 5 seconds per stage", () => {
    expect(resolveSecondsPerStage(0)).toBe(DEFAULT_SECONDS_PER_STAGE)
    expect(resolveSecondsPerStage("abc")).toBe(DEFAULT_SECONDS_PER_STAGE)
    expect(resolveSecondsPerStage(undefined)).toBe(DEFAULT_SECONDS_PER_STAGE)
    expect(resolveSecondsPerStage("3")).toBe(3)
    expect(simulatedPosition(STOPS, 2_500, 0)).toMatchObject({ longitude: 5 })
  })

  it("has no position when there is no stop", () => {
    expect(simulatedPosition([], 1_000, 5)).toBeNull()
  })
})
