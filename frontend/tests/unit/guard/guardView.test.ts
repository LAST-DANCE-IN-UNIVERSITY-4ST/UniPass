import { describe, expect, it } from "vitest"
import { fillPhrase, listReasonPhrases, whyPhrases } from "../../../src/features/fraud/lib/fraudExplain"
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
    expect(describeReason({ feature: "max_implied_speed_kmh", value: 120, kind: "z", z: 4.2 })).not.toContain("độ lệch chuẩn")
  })

  it("a cross-mode alert says which modes, the implied speed and the ceiling", () => {
    const text = sentences(whyPhrases({
      speedKmh: 120,
      ceilingKmh: 80,
      firstMode: "BUS",
      secondMode: "METRO",
      firstTapAt: "2026-12-06T06:00:00+07:00",
      secondTapAt: "2026-12-06T06:05:00+07:00",
    }, "IMPOSSIBLE_TRAVEL"))
    expect(text).toContain("xe buýt")
    expect(text).toContain("metro")
    expect(text).toContain("120")
    expect(text).toContain("80")
    expect(text).not.toContain("Không có lý do")
    expect(listReasonPhrases({ speedKmh: 120, ceilingKmh: 80, firstMode: "BUS", secondMode: "METRO" }, "IMPOSSIBLE_TRAVEL")[0].key).toBe("fraud.why.travel")
  })

  it("a dense-refusal alert says how many refusals and in how many minutes", () => {
    const text = sentences(whyPhrases({
      refusedTaps: 5,
      windowMinutes: 10,
      firstAt: "2026-12-06T06:00:00+07:00",
      lastAt: "2026-12-06T06:10:00+07:00",
    }, "VELOCITY"))
    expect(text).toContain("5")
    expect(text).toContain("10")
    expect(text).toContain("từ chối")
    expect(text).not.toContain("Không có lý do")
  })
})

function sentences(lines: ReturnType<typeof whyPhrases>): string {
  return lines.map((line) => fillPhrase(line.fallback, line.params)).join(" ")
}
