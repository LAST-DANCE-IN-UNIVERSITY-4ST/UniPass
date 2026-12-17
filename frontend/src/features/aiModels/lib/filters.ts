import type { DatasetCard, DatasetSource, JourneyModelCard } from "../../../types/aiModel"

const VIETNAM_DAY = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh", year: "numeric", month: "2-digit", day: "2-digit" })

/** The Vietnam-time day (yyyy-mm-dd) of an ISO instant; empty when there is none or it cannot be read. */
export function vietnamDay(iso?: string | null): string {
  if (!iso) return ""
  const date = new Date(iso)
  return Number.isNaN(date.getTime()) ? "" : VIETNAM_DAY.format(date)
}

function includesText(haystack: ReadonlyArray<string | null | undefined>, needle: string): boolean {
  const wanted = needle.trim().toLowerCase()
  return wanted === "" || haystack.some((part) => (part ?? "").toLowerCase().includes(wanted))
}

function inRange(iso: string | null | undefined, from: string, to: string): boolean {
  if (from === "" && to === "") return true
  const day = vietnamDay(iso)
  return day !== "" && (from === "" || day >= from) && (to === "" || day <= to)
}

export type DatasetFilter = { text: string; source: DatasetSource | ""; from: string; to: string }
export const EMPTY_DATASET_FILTER: DatasetFilter = { text: "", source: "", from: "", to: "" }

/** Datasets whose name matches the text, whose source is the one chosen and which were created in the day range (Vietnam time, both days included). */
export function filterDatasets(datasets: readonly DatasetCard[], filter: DatasetFilter): DatasetCard[] {
  return datasets.filter(
    (d) => includesText([d.name], filter.text) && (filter.source === "" || d.source === filter.source) && inRange(d.createdAt, filter.from, filter.to),
  )
}

export type VersionStatus = "" | "ACTIVE" | "INACTIVE"
export type VersionFilter = { text: string; status: VersionStatus; datasetId: string; from: string; to: string }
export const EMPTY_VERSION_FILTER: VersionFilter = { text: "", status: "", datasetId: "", from: "", to: "" }

/** Versions whose name, code or dataset matches the text, with the status and dataset chosen, trained in the day range. */
export function filterVersions(versions: readonly JourneyModelCard[], filter: VersionFilter): JourneyModelCard[] {
  return versions.filter(
    (v) =>
      includesText([v.label, v.modelVersion, v.datasetName, v.description], filter.text) &&
      (filter.status === "" || (filter.status === "ACTIVE") === v.active) &&
      (filter.datasetId === "" || v.datasetId === filter.datasetId) &&
      inRange(v.trainedAt, filter.from, filter.to),
  )
}
