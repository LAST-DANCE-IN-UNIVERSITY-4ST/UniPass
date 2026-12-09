import { ApiError, apiBasePath, apiFormRequest, apiRequest } from "../lib/api/apiClient"
import type {
  DatasetCard,
  DatasetRowsPage,
  DateRange,
  JourneyModelCard,
  RowFilter,
  TrainModelRequest,
  TrainingProgress,
  UpdateVersionRequest,
} from "../types/aiModel"

const BASE = "/ai-models/journey-ranking"

/** Query string of a day range; an empty end is left out (Vietnam time, both end days included). UNI-91 SPECS 1.53. */
function rangeQuery(range: DateRange): string {
  const parts: string[] = []
  if (range.fromDate) parts.push(`fromDate=${encodeURIComponent(range.fromDate)}`)
  if (range.toDate) parts.push(`toDate=${encodeURIComponent(range.toDate)}`)
  return parts.join("&")
}

/** The card of the version in service. Needs AI:READ. UNI-91 SPECS 1.55. */
export function getActiveCard(): Promise<JourneyModelCard> {
  return apiRequest<JourneyModelCard>(BASE)
}

/** Every trained version newest first, then the base version of the image. Needs AI:READ. SPECS 1.55. */
export function listVersions(): Promise<JourneyModelCard[]> {
  return apiRequest<JourneyModelCard[]>(`${BASE}/versions`)
}

/** Puts a version in service; choosing the base version or an older one goes back to it. Needs AI:MANAGE. SPECS 1.55, Q47. */
export function activateVersion(versionId: string): Promise<JourneyModelCard> {
  return apiRequest<JourneyModelCard>(`${BASE}/versions/${encodeURIComponent(versionId)}/activate`, { method: "POST" })
}

/** Changes only the display name and the note of a trained version. Needs AI:MANAGE. SPECS 1.55. */
export function updateVersion(versionId: string, request: UpdateVersionRequest): Promise<JourneyModelCard> {
  return apiRequest<JourneyModelCard>(`${BASE}/versions/${encodeURIComponent(versionId)}`, { method: "PATCH", body: request })
}

/** Deletes a trained version that is not in service. Needs AI:MANAGE. SPECS 1.55. */
export function deleteVersion(versionId: string): Promise<void> {
  return apiRequest<void>(`${BASE}/versions/${encodeURIComponent(versionId)}`, { method: "DELETE" })
}

/** Trains LOGIT on the chosen dataset and optional day range into a new version. Needs AI:MANAGE. SPECS 1.54. */
export function trainModel(request: TrainModelRequest): Promise<JourneyModelCard> {
  return apiRequest<JourneyModelCard>(`${BASE}/train`, { method: "POST", body: request })
}

/** The step the latest training run is on; polled while a run is going on. Needs AI:READ. SPECS 1.60. */
export function getTrainingProgress(): Promise<TrainingProgress> {
  return apiRequest<TrainingProgress>(`${BASE}/train/status`)
}

/** The datasets a model can be trained on. Needs AI:READ. SPECS 1.53. */
export function listDatasets(): Promise<DatasetCard[]> {
  return apiRequest<DatasetCard[]>(`${BASE}/datasets`)
}

/** One page of the rows of a dataset inside an optional day range (page counts from 0). Needs AI:READ. SPECS 1.53. */
export function getDatasetRows(datasetId: string, page: number, size: number, range: DateRange = {}, filter: RowFilter = {}): Promise<DatasetRowsPage> {
  const query = [
    `page=${page}`,
    `size=${size}`,
    rangeQuery(range),
    filter.query ? `query=${encodeURIComponent(filter.query)}` : "",
    filter.entitlement ? `entitlement=${encodeURIComponent(filter.entitlement)}` : "",
  ]
    .filter(Boolean)
    .join("&")
  return apiRequest<DatasetRowsPage>(`${BASE}/datasets/${encodeURIComponent(datasetId)}/rows?${query}`)
}

/** Changes only the name of a dataset other than the base set and the real data. Needs AI:MANAGE. SPECS 1.47, Q81. */
export function renameDataset(datasetId: string, name: string): Promise<DatasetCard> {
  return apiRequest<DatasetCard>(`${BASE}/datasets/${encodeURIComponent(datasetId)}`, { method: "PATCH", body: { name } })
}

/** Deletes a dataset that is neither the base set nor the real data. Needs AI:MANAGE. SPECS 1.53. */
export function deleteDataset(datasetId: string): Promise<void> {
  return apiRequest<void>(`${BASE}/datasets/${encodeURIComponent(datasetId)}`, { method: "DELETE" })
}

/** Deletes every row of one query from a dataset (not the base set). Needs AI:MANAGE. SPECS 1.53. */
export function deleteQuery(datasetId: string, queryId: string): Promise<void> {
  return apiRequest<void>(`${BASE}/datasets/${encodeURIComponent(datasetId)}/queries/${encodeURIComponent(queryId)}`, {
    method: "DELETE",
  })
}

/** A new dataset from a CSV file. Needs AI:MANAGE. SPECS 1.39, Q45. */
export function uploadDataset(name: string, file: File): Promise<DatasetCard> {
  const form = new FormData()
  form.append("file", file)
  form.append("name", name)
  return apiFormRequest<DatasetCard>(`${BASE}/datasets/upload`, form)
}

/** Downloads the dataset inside an optional day range as a CSV file the upload accepts again. Needs AI:MANAGE. SPECS 1.53. */
export async function downloadDataset(datasetId: string, range: DateRange = {}): Promise<void> {
  const query = rangeQuery(range)
  let response: Response
  try {
    response = await fetch(`${apiBasePath()}${BASE}/datasets/${encodeURIComponent(datasetId)}/download${query ? `?${query}` : ""}`, {
      credentials: "same-origin",
    })
  } catch {
    throw new ApiError(0, "")
  }
  if (!response.ok) throw new ApiError(response.status, "")
  const url = URL.createObjectURL(await response.blob())
  const link = document.createElement("a")
  link.href = url
  link.download = `${datasetId}.csv`
  link.click()
  URL.revokeObjectURL(url)
}
