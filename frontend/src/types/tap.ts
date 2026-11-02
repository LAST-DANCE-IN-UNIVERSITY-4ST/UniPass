import type { GateDirection } from "./network"

export type TapResponseDto = {
  allowed: boolean
  resultCode: string
  denyReason: string | null
  tapEventId: number | null
  rideId: number | null
  rideStatus: string | null
  fareAmountVnd: number | null
  balanceVnd: number | null
}

export type TapRequestDto = {
  deviceId: number
  deviceSeq: number
  qrCode: string
  routeId: number
  stopId: number
  direction: GateDirection
}
