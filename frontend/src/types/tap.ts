import type { GateDirection } from "./network"

export type TapResponseDto = {
  allowed: boolean
  resultCode: string
  denyReason: string | null
  tapEventId: number | null
  rideId: number | null
  rideStatus: string | null
  /** BOARD wallet: held amount. ALIGHT: actual trip fare. */
  fareAmountVnd: number | null
  /** Balance after this tap (after hold / after release). */
  balanceVnd: number | null
  /** ALIGHT wallet: surplus returned when not riding to terminal. */
  releasedAmountVnd: number | null
}

export type TapRequestDto = {
  deviceId: number
  deviceSeq: number
  qrCode: string
  routeId: number
  stopId: number
  direction: GateDirection
}
