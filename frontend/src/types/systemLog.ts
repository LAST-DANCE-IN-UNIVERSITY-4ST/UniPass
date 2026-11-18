export const LOG_FEATURES = ["wallet", "ticket", "ride", "gate", "clearing", "docker", "system"] as const

export type LogFeature = (typeof LOG_FEATURES)[number]

export const LOG_LEVELS = ["INFO", "WARN", "ERROR"] as const

export type LogLevel = (typeof LOG_LEVELS)[number]

export interface SystemLogRow {
  logId: number
  createdAt: string
  logLevel: string
  feature: string
  serviceName: string
  methodName: string
  message: string
}

export interface SystemLogQuery {
  feature?: string
  levels: readonly string[]
  from?: string
  to?: string
  q?: string
  page: number
  size: number
}
