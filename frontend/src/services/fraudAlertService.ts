import { apiRequest } from "../lib/api/apiClient"
import type { FraudAlertDto } from "../types/fraud"
import type { PageResponse } from "../types/page"

export function listFraudAlerts(page = 0, size = 20): Promise<PageResponse<FraudAlertDto>> {
  return apiRequest<PageResponse<FraudAlertDto>>(`/fraud-alerts?page=${page}&size=${size}`)
}
