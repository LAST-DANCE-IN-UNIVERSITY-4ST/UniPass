import type { AfcDeviceDto } from "../../../types/network"

/**
 * Picks the AFC device hosted at a stop for the gate form.
 * Source: UNI-104 SPECS Q3 a / Q4 a — ACTIVE only; if several, smallest deviceId.
 */
export function pickDeviceForStop(
  devices: AfcDeviceDto[],
  stopId: number,
): AfcDeviceDto | undefined {
  const matches = devices.filter((d) => d.stopId === stopId && d.status === "ACTIVE")
  if (matches.length === 0) return undefined
  return matches.reduce((best, d) => (d.deviceId < best.deviceId ? d : best))
}
