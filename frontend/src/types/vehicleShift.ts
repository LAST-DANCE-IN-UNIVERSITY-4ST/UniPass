/** One shift of a bus: a vehicle running one scheduled departure. Its id is the trip key of every ride boarded on it (UNI-90 U1). */
export type VehicleShiftDto = {
  shiftId: number
  tripKey: string
  vehicleId: number
  /** A demo label such as "Xe 01-01", not a real plate. */
  plateNo: string
  routeId: number
  routeCode: string
  routeName: string
  routeVariantId: number
  variantName: string | null
  directionCode: "OUT" | "IN"
  /** Scheduled departure, HH:mm. */
  departTime: string
  startAt: string
  endAt: string | null
  endReason: string | null
  active: boolean
}

export type StartShiftBody = {
  vehicleId: number
  routeVariantId: number
  /** HH:mm of a published terminal departure. */
  departTime: string
}
