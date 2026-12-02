import { describe, expect, it } from "vitest"
import { nextStatuses, describeReason, statusLabel } from "../../../src/features/fraud/lib/fraudView"
import { algorithmName, parseMetricsCard, percent, stageLabel } from "../../../src/features/aiModels/guard/guardView"
import type { AiGuardModel } from "../../../src/types/aiGuard"

const model = (over: Partial<AiGuardModel>): AiGuardModel => ({
  modelId: 1, modelCode: "FRAUD_GUARD", modelVersion: "g001", algorithm: "ISOLATION_FOREST", status: "SHADOW", trainType: "TRAIN",
  parentModelId: null, trainedBy: null, approvedBy: null, approvedAt: null, activatedAt: null, retiredAt: null, scoreType: "PERCENTILE",
  threshold: null, artifactSha256: null, metrics: null, createdAt: "2026-12-01T00:00:00Z", ...over,
})

describe("guardView (UNI-97)", () => {
  it("U19 percent shows one decimal and a dash when there is no number", () => {
    expect(percent(0.9935)).toBe("99.4%")
    expect(percent(undefined)).toBe("—")
  })

  it("algorithm names stay in English as in the literature; stages are plain Vietnamese", () => {
    expect(algorithmName("ISOLATION_FOREST")).toBe("Isolation Forest")
    expect(algorithmName("RANDOM_FOREST")).toBe("Random Forest")
    expect(stageLabel("ACTIVE")).toBe("Đang chạy")
    expect(stageLabel("SHADOW")).toBe("Chạy song song")
    expect(stageLabel("RETIRED")).toBe("Đã thay thế")
  })

  it("an unreadable model card gives an empty card, not an error", () => {
    expect(parseMetricsCard(model({ metrics: "{not json" }))).toEqual({})
    expect(parseMetricsCard(model({ metrics: null }))).toEqual({})
    expect(parseMetricsCard(model({ metrics: '{"metrics":{"recall":0.8}}' })).metrics?.recall).toBe(0.8)
  })
})

describe("fraudView (UNI-97 Q41 a)", () => {
  it("a final alert has no next status; NEW and UNDER_REVIEW keep their moves", () => {
    expect(nextStatuses("NEW")).toEqual(["UNDER_REVIEW", "CONFIRMED", "FALSE_POSITIVE", "DISMISSED"])
    expect(nextStatuses("UNDER_REVIEW")).toEqual(["CONFIRMED", "FALSE_POSITIVE", "DISMISSED"])
    expect(nextStatuses("CONFIRMED")).toEqual([])
    expect(nextStatuses("DISMISSED")).toEqual([])
  })

  it("reasons and statuses are in words, not codes", () => {
    expect(statusLabel("FALSE_POSITIVE")).toBe("Báo nhầm")
    expect(describeReason({ feature: "max_implied_speed_kmh", value: 120, kind: "z", z: 4.2 })).toContain("Tốc độ suy ra lớn nhất")
  })
})
