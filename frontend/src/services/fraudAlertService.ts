import { apiRequest } from "../lib/api/apiClient"
import type { FraudAlertDto } from "../types/fraud"

export function listFraudAlerts(): Promise<FraudAlertDto[]> {
  return apiRequest<FraudAlertDto[]>("/fraud-alerts")
}
