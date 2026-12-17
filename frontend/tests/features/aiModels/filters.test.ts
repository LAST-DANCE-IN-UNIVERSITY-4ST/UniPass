import { describe, expect, it } from "vitest"
import { EMPTY_DATASET_FILTER, EMPTY_VERSION_FILTER, filterDatasets, filterVersions, vietnamDay } from "../../../src/features/aiModels/lib/filters"
import type { DatasetCard, JourneyModelCard } from "../../../src/types/aiModel"

function dataset(id: string, name: string, source: DatasetCard["source"], createdAt: string): DatasetCard {
  return { datasetId: id, name, source, createdAt, builtIn: false, nQueries: 1, nRows: 2 } as DatasetCard
}

function version(id: string, label: string, active: boolean, datasetId: string, datasetName: string, trainedAt: string): JourneyModelCard {
  return { versionId: id, modelVersion: id, label, active, datasetId, datasetName, trainedAt } as JourneyModelCard
}

/** UNI-91 TEST.md U69: the filters of the datasets and versions tabs. Days are Vietnam time (UTC+7), both ends included. */
describe("filters of the datasets and versions tabs", () => {
  const datasets = [
    dataset("real", "Dữ liệu thật", "REAL", "2026-12-01T10:00:00Z"),
    dataset("ds-1", "Tháng 12", "UPLOADED", "2026-12-03T10:00:00Z"),
    dataset("ds-2", "Thử nghiệm", "UPLOADED", "2026-12-05T10:00:00Z"),
  ]

  it("U69: an empty filter keeps every dataset", () => {
    expect(filterDatasets(datasets, EMPTY_DATASET_FILTER)).toHaveLength(3)
  })

  it("U69: the text matches the name in any case", () => {
    expect(filterDatasets(datasets, { ...EMPTY_DATASET_FILTER, text: " THÁNG " }).map((d) => d.datasetId)).toEqual(["ds-1"])
  })

  it("U69: the source keeps only that source", () => {
    expect(filterDatasets(datasets, { ...EMPTY_DATASET_FILTER, source: "UPLOADED" }).map((d) => d.datasetId)).toEqual(["ds-1", "ds-2"])
  })

  it("U69: the day range includes both ends and reads the day in Vietnam time", () => {
    // 2026-12-03T20:00Z is already 2026-12-04 in Vietnam.
    const late = dataset("ds-3", "Khuya", "UPLOADED", "2026-12-03T20:00:00Z")
    expect(vietnamDay(late.createdAt)).toBe("2026-12-04")
    expect(filterDatasets([...datasets, late], { ...EMPTY_DATASET_FILTER, from: "2026-12-03", to: "2026-12-04" }).map((d) => d.datasetId)).toEqual(["ds-1", "ds-3"])
  })

  const versions = [
    version("v001-logit", "Bản gốc", true, "", "", "2026-11-20T01:00:00Z"),
    version("v002-logit", "Thử A", false, "ds-1", "Tháng 12", "2026-12-03T01:00:00Z"),
    version("v003-logit", "Thử B", false, "ds-2", "Thử nghiệm", "2026-12-04T01:00:00Z"),
  ]

  it("U69: the text matches the name, the code or the dataset name", () => {
    expect(filterVersions(versions, { ...EMPTY_VERSION_FILTER, text: "v003" }).map((v) => v.versionId)).toEqual(["v003-logit"])
    expect(filterVersions(versions, { ...EMPTY_VERSION_FILTER, text: "tháng" }).map((v) => v.versionId)).toEqual(["v002-logit"])
  })

  it("U69: the status keeps the version in service or the others", () => {
    expect(filterVersions(versions, { ...EMPTY_VERSION_FILTER, status: "ACTIVE" }).map((v) => v.versionId)).toEqual(["v001-logit"])
    expect(filterVersions(versions, { ...EMPTY_VERSION_FILTER, status: "INACTIVE" })).toHaveLength(2)
  })

  it("U69: the dataset and the day range narrow the list together", () => {
    expect(filterVersions(versions, { ...EMPTY_VERSION_FILTER, datasetId: "ds-2" }).map((v) => v.versionId)).toEqual(["v003-logit"])
    expect(filterVersions(versions, { ...EMPTY_VERSION_FILTER, from: "2026-12-03", to: "2026-12-03" }).map((v) => v.versionId)).toEqual(["v002-logit"])
  })
})
