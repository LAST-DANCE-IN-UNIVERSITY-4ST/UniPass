import { describe, expect, it } from "vitest"
import { pickDeviceForStop } from "../../../src/features/gate/lib/routeStopFilter"
import type { AfcDeviceDto } from "../../../src/types/network"

/** UNI-104 TEST.md U1–U4 — SPECS Q4 a. */
function device(partial: Partial<AfcDeviceDto> & Pick<AfcDeviceDto, "deviceId" | "stopId" | "status">): AfcDeviceDto {
  return {
    deviceSerial: `SER-${partial.deviceId}`,
    deviceType: "BUS_VALIDATOR",
    organizationId: 1,
    ...partial,
  }
}

describe("pickDeviceForStop", () => {
  it("U1 returns the single ACTIVE device at the stop", () => {
    const only = device({ deviceId: 10, stopId: 1, status: "ACTIVE" })
    expect(pickDeviceForStop([only], 1)).toEqual(only)
  })

  it("U2 returns undefined when no device matches the stop", () => {
    const elsewhere = device({ deviceId: 10, stopId: 1, status: "ACTIVE" })
    expect(pickDeviceForStop([elsewhere], 9)).toBeUndefined()
  })

  it("U3 picks the smallest deviceId when several ACTIVE share a stop", () => {
    const a = device({ deviceId: 5, stopId: 2, status: "ACTIVE" })
    const b = device({ deviceId: 3, stopId: 2, status: "ACTIVE" })
    expect(pickDeviceForStop([a, b], 2)?.deviceId).toBe(3)
  })

  it("U4 ignores non-ACTIVE devices at the stop", () => {
    const faulty = device({ deviceId: 7, stopId: 4, status: "FAULTY" })
    expect(pickDeviceForStop([faulty], 4)).toBeUndefined()
  })
})
