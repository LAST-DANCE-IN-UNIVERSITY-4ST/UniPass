import { apiFormRequest, apiRequest } from "../lib/api/apiClient"
import type {
  DatasetCard,
  DatasetRowsPage,
  JourneyModelCard,
  SimulateDatasetRequest,
  TrainModelRequest,
  UpdateVersionRequest,
} from "../types/aiModel"

const BASE = "/ai-models/journey-ranking"

/** The card of the version in service. Needs AI:READ. UNI-91 SPECS 1.30. */
export function getActiveCard(): Promise<JourneyModelCard> {
  return apiRequest<JourneyModelCard>(BASE)
}

/** Every trained version, newest first. Needs AI:READ. SPECS 1.41. */
export function listVersions(): Promise<JourneyModelCard[]> {
  return apiRequest<JourneyModelCard[]>(`${BASE}/versions`)
}

/** Puts a version in service; choosing an older one goes back to it. Needs AI:MANAGE. SPECS 1.41, Q47. */
export function activateVersion(versionId: string): Promise<JourneyModelCard> {
  return apiRequest<JourneyModelCard>(`${BASE}/versions/${encodeURIComponent(versionId)}/activate`, { method: "POST" })
}

/** Changes only the display name and the note of a version. Needs AI:MANAGE. SPECS 1.45. */
export function updateVersion(versionId: string, request: UpdateVersionRequest): Promise<JourneyModelCard> {
  return apiRequest<JourneyModelCard>(`${BASE}/versions/${encodeURIComponent(versionId)}`, { method: "PATCH", body: request })
}

/** Deletes a version that is not in service (the one in service is refused). Needs AI:MANAGE. SPECS 1.46. */
export function deleteVersion(versionId: string): Promise<void> {
  return apiRequest<void>(`${BASE}/versions/${encodeURIComponent(versionId)}`, { method: "DELETE" })
}

/** Trains the chosen algorithm on the chosen dataset into a new version. Needs AI:MANAGE. SPECS 1.40. */
export function trainModel(request: TrainModelRequest): Promise<JourneyModelCard> {
  return apiRequest<JourneyModelCard>(`${BASE}/train`, { method: "POST", body: request })
}

/** The datasets a model can be trained on. Needs AI:READ. SPECS 1.36. */
export function listDatasets(): Promise<DatasetCard[]> {
  return apiRequest<DatasetCard[]>(`${BASE}/datasets`)
}

/** One page of the rows of a dataset (page counts from 0), so every row can be read. Needs AI:READ. SPECS 1.37. */
export function getDatasetRows(datasetId: string, page: number, size: number): Promise<DatasetRowsPage> {
  return apiRequest<DatasetRowsPage>(`${BASE}/datasets/${encodeURIComponent(datasetId)}/rows?page=${page}&size=${size}`)
}

/** Deletes a dataset that is not the built-in one. Needs AI:MANAGE. SPECS 1.48. */
export function deleteDataset(datasetId: string): Promise<void> {
  return apiRequest<void>(`${BASE}/datasets/${encodeURIComponent(datasetId)}`, { method: "DELETE" })
}

/** A new simulated dataset from the real candidates. Needs AI:MANAGE. SPECS 1.38. */
export function simulateDataset(request: SimulateDatasetRequest): Promise<DatasetCard> {
  return apiRequest<DatasetCard>(`${BASE}/datasets/simulate`, { method: "POST", body: request })
}

/** A new dataset from a CSV file. Needs AI:MANAGE. SPECS 1.39, Q45. */
export function uploadDataset(name: string, file: File): Promise<DatasetCard> {
  const form = new FormData()
  form.append("file", file)
  form.append("name", name)
  return apiFormRequest<DatasetCard>(`${BASE}/datasets/upload`, form)
}
