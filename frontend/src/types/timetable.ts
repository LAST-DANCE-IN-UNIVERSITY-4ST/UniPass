/** Published terminal timetable. Field names match the Spring Boot response. */
export interface TimetableRoute {
  routeCode: string
  routeName: string
  terminalAName: string
  terminalBName: string
  headwayMinutes: string | null
  terminalAFirst: string
  terminalALast: string
  terminalBFirst: string
  terminalBLast: string
  tripsPerDay: number
  vehicleCount: number
  effectiveFrom: string
  publishedOn: string
  noticeNumber: string
  sourceUrl: string
}

export interface TerminalDeparture {
  directionCode: "A" | "B"
  terminalName: string
  vehicleNo: number
  departTime: string
  sortOrder: number
}

export interface TimetableDetail extends TimetableRoute {
  departures: TerminalDeparture[]
}

/** Published metro line copied from metrohanoi.vn. Field names match the Spring Boot response. */
export interface MetroStationSummary {
  stationSlug: string
  stationName: string
  sortOrder: number
  hoursStart: string | null
  hoursEnd: string | null
  frequencyText: string | null
}

export interface MetroLine {
  lineCode: string
  lineName: string
  operatingHoursText: string | null
  status: string
  fetchedOn: string
  sourceUrl: string
  stations: MetroStationSummary[]
}

export interface MetroDeparture {
  directionCode: "inbound" | "outbound"
  departTime: string
  originName: string | null
  destName: string | null
  sortOrder: number
}

export interface MetroStationTimetable {
  lineCode: string
  lineName: string
  stationSlug: string
  stationName: string
  address: string | null
  hoursStart: string | null
  hoursEnd: string | null
  frequencyText: string | null
  dayType: "weekday" | "weekend"
  hasParking: boolean
  hasElevator: boolean
  hasWc: boolean
  hasWifi: boolean
  sourceUrl: string
  departures: MetroDeparture[]
}
