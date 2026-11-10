import { apiRequest } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type { SystemLogQuery, SystemLogRow } from "../types/systemLog"

/** Staff-only read of tblSystemLog. The log host never sends a delete. */
export function listSystemLogs(query: SystemLogQuery): Promise<PageResponse<SystemLogRow>> {
  const params = new URLSearchParams()
  if (query.feature) params.set("feature", query.feature)
  for (const level of query.levels) params.append("level", level)
  if (query.from) params.set("from", query.from)
  if (query.to) params.set("to", query.to)
  if (query.q) params.set("q", query.q)
  params.set("page", String(query.page))
  params.set("size", String(query.size))
  return apiRequest<PageResponse<SystemLogRow>>(`/system-logs?${params.toString()}`)
}
