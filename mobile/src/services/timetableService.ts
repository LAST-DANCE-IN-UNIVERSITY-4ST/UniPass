import { apiRequest } from "../lib/api/apiClient"
import type { MetroLine, MetroStationTimetable, TimetableDetail, TimetableRoute } from "../types/timetable"

/** Lists published terminal operating windows. */
export function listTimetables(): Promise<TimetableRoute[]> {
  return apiRequest<TimetableRoute[]>("/timetables")
}

/** Loads every published terminal departure of one route. */
export function getTimetable(routeCode: string): Promise<TimetableDetail> {
  return apiRequest<TimetableDetail>(`/timetables/${encodeURIComponent(routeCode)}`)
}

/** Lists published metro lines and their stations, without the departure boards. */
export function listMetroLines(): Promise<MetroLine[]> {
  return apiRequest<MetroLine[]>("/metro-timetables")
}

/** Loads published trains at one station for weekday or weekend. */
export function getMetroStation(lineCode: string, stationSlug: string, dayType: "weekday" | "weekend"): Promise<MetroStationTimetable> {
  const query = new URLSearchParams({ dayType })
  return apiRequest<MetroStationTimetable>(
    `/metro-timetables/${encodeURIComponent(lineCode)}/stations/${encodeURIComponent(stationSlug)}?${query.toString()}`,
  )
}
