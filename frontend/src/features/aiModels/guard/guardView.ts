import type { AiGuardModel, GuardMetricsCard } from "../../../types/aiGuard"

/** Parses the model card JSON of a version; unreadable text gives an empty card. */
export function parseMetricsCard(model: AiGuardModel): GuardMetricsCard {
  if (!model.metrics) return {}
  try {
    const parsed: unknown = JSON.parse(model.metrics)
    return parsed && typeof parsed === "object" ? (parsed as GuardMetricsCard) : {}
  } catch {
    return {}
  }
}

/** A 0 to 1 number as a percent with one decimal, or a dash. */
export function percent(value: number | undefined | null): string {
  return typeof value === "number" ? `${(value * 100).toFixed(1)}%` : "—"
}

/** The algorithm name in English, as in the literature. */
export function algorithmName(algorithm: AiGuardModel["algorithm"]): string {
  return algorithm === "ISOLATION_FOREST" ? "Isolation Forest" : "Random Forest"
}

/** The name of a stage in plain words (registry stage: in service, running beside, replaced). */
export function stageLabel(status: AiGuardModel["status"]): string {
  if (status === "ACTIVE") return "Đang chạy"
  if (status === "SHADOW") return "Chạy song song"
  return "Đã thay thế"
}

/** Plain Vietnamese for how a version was made. */
export function trainTypeLabel(type: AiGuardModel["trainType"]): string {
  return type === "RETRAIN" ? "Huấn luyện lại" : "Huấn luyện mới"
}

/** Names of the two AI roles as the login box shows them (not the role codes). */
export const TRAINER_NAME = "Người huấn luyện AI"
export const APPROVER_NAME = "Người duyệt model AI"
