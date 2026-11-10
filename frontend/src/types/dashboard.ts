export type StaffTapTodayKpi = {
  tapIn: number
  tapOut: number
  tapDenied: number
  ridesOpen: number
  ridesCompleted: number
  ridesTotal: number
}

export type StaffTapDailyPoint = {
  date: string
  tapIn: number
  tapOut: number
  rides: number
}

export type StaffTapRoutePoint = {
  routeId: number
  routeCode: string
  routeName: string
  rideCount: number
}

export type StaffTapHourPoint = {
  hour: number
  tapCount: number
}

export type StaffTapModePoint = {
  modeCode: string
  modeName: string
  rideCount: number
}

export type StaffTapHighlights = {
  busiestDay: string | null
  busiestDayRides: number
  busiestRouteCode: string | null
  busiestRouteName: string | null
  busiestRouteRides: number
  peakHour: number | null
  peakHourTaps: number
}

export type StaffTapDashboard = {
  asOfDate: string
  fromDate: string
  toDate: string
  days: number
  /** ALL = whole network; BUS / METRO = mode filter or operator lock. */
  scopeCode: "ALL" | "BUS" | "METRO" | string
  scopeLabel: string
  organizationCode: string | null
  /** FMC / non-operator: show mode filter. Operator staff: locked to bus or metro. */
  modeFilterAllowed: boolean
  today: StaffTapTodayKpi
  daily: StaffTapDailyPoint[]
  topRoutes: StaffTapRoutePoint[]
  hourly: StaffTapHourPoint[]
  byMode: StaffTapModePoint[]
  highlights: StaffTapHighlights
}
