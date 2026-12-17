import { apiRequest } from "../lib/api/apiClient"
import type { FraudAlertDetailDto, FraudAlertDto, FraudAlertStatus } from "../types/fraud"
import type { PageResponse } from "../types/page"

/** One page of alerts, optionally of one status. Needs FRAUD:VIEW or AI:FRAUD_REVIEW. */
export function listFraudAlerts(page = 0, size = 20, status?: FraudAlertStatus): Promise<PageResponse<FraudAlertDto>> {
  const filter = status ? `&status=${status}` : ""
  return apiRequest<PageResponse<FraudAlertDto>>(`/fraud-alerts?page=${page}&size=${size}${filter}`)
}

/** One alert with its reasons and evidence rides. Needs FRAUD:VIEW or AI:FRAUD_REVIEW. */
export function getFraudAlert(alertId: string): Promise<FraudAlertDetailDto> {
  return apiRequest<FraudAlertDetailDto>(`/fraud-alerts/${encodeURIComponent(alertId)}`)
}

/** Staff decision on one alert (the status only; no card is blocked). Needs AI:FRAUD_REVIEW. UNI-97 Q21, Q41. */
export function reviewFraudAlert(alertId: string, status: Exclude<FraudAlertStatus, "NEW">): Promise<FraudAlertDto> {
  return apiRequest<FraudAlertDto>(`/fraud-alerts/${encodeURIComponent(alertId)}/review`, { method: "PUT", body: { status } })
}

/** Dismisses many alerts at once (at most 200). Needs AI:FRAUD_REVIEW. UNI-97 Q22. */
export function dismissFraudAlerts(alertIds: string[]): Promise<FraudAlertDto[]> {
  return apiRequest<FraudAlertDto[]>("/fraud-alerts/dismiss", { method: "POST", body: { alertIds } })
}
