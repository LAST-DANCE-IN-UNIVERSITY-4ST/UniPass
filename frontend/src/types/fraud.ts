export type FraudAlertDto = {
  fraudAlertId: string
  modelId: number
  alertType: string
  severity: string
  riskScore: number
  fareMediumId: string | null
  transitAccountId: string | null
  passengerId: string | null
  explanation: string
  status: string
  createdAt: string
}
