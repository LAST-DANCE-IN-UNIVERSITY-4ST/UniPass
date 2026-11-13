import { apiFormRequestWithProgress, apiRequest, type UploadProgress } from "../lib/api/apiClient"
import { compressImageForUpload } from "../lib/images/compressImage"
import type {
  ComparisonLineItem,
  ComparisonOrgItem,
  CreateSettlementRunRequest,
  SettlementApproval,
  SettlementComparison,
  SettlementLine,
  SettlementRunDetail,
  SettlementRunSummary,
  SettlementTaskItem,
  OperatorStatementSummary,
  StatementDetailResponse,
  StatementEvidence,
} from "../types/clearing"

export interface PageResponseDto<T> {
  page: number
  size: number
  totalElements: number
  totalPages: number
  items: T[]
}

/**
 * Service calls for Revenue Clearing APIs (docs/api/chia-duyet.md).
 */

export interface TransitRouteInfo {
  routeId: number
  routeCode: string
  routeName: string
  modeId?: number
  routeKind?: string
}

export async function getRoutes(): Promise<TransitRouteInfo[]> {
  try {
    const res = await apiRequest<TransitRouteInfo[] | { items?: TransitRouteInfo[] }>("/routes")
    if (Array.isArray(res)) return res
    if (res && Array.isArray(res.items)) return res.items
    return []
  } catch {
    return []
  }
}

export async function getSettlementTasks(): Promise<SettlementTaskItem[]> {
  try {
    const res = await apiRequest<SettlementTaskItem[] | { items?: SettlementTaskItem[] }>("/settlement-tasks")
    if (Array.isArray(res)) return res
    if (res && Array.isArray(res.items)) return res.items
    return []
  } catch {
    return []
  }
}

export async function getSettlementRuns(params?: {
  status?: string
  page?: number
  size?: number
}): Promise<SettlementRunSummary[]> {
  const searchParams = new URLSearchParams()
  if (params?.status) searchParams.set("status", params.status)
  if (params?.page !== undefined) searchParams.set("page", String(params.page))
  if (params?.size !== undefined) searchParams.set("size", String(params.size))
  const qs = searchParams.toString() ? `?${searchParams.toString()}` : ""

  try {
    const res = await apiRequest<PageResponseDto<SettlementRunSummary> | SettlementRunSummary[]>(
      `/settlement-runs${qs}`
    )
    const rawList = Array.isArray(res)
      ? res
      : res && Array.isArray((res as PageResponseDto<SettlementRunSummary>).items)
      ? (res as PageResponseDto<SettlementRunSummary>).items
      : []

    // While voiding is switched off the server says so on each run, and a VOID run is not listed (UNI-88 follow-up).
    // A server that does not send the flag keeps every run in the list.
    const visibleList = rawList.filter((r) => !(r.status === "VOID" && r.voidEnabled === false))

    // Enrich each run with statements count and latest timestamp
    const enriched = await Promise.all(
      visibleList.map(async (r) => {
        try {
          if (!r.settlementRunId || r.status === "DRAFT" || r.status === "CALCULATING") {
            return {
              ...r,
              updatedAt: r.updatedAt || r.calculatedAt || r.createdAt,
              totalStatementsCount: r.totalStatementsCount ?? 0,
              confirmedStatementsCount: r.confirmedStatementsCount ?? 0,
              disputedStatementsCount: r.disputedStatementsCount ?? 0,
            }
          }
          const statements = await getSettlementStatements(r.settlementRunId, r.runVersion)
          const confirmed = statements.filter(
            (s) =>
              s.status === "CONFIRMED" ||
              s.status === "AUTO_CONFIRMED" ||
              Boolean(s.confirmedAt && s.status !== "DISPUTED")
          ).length
          const disputed = statements.filter((s) => s.status === "DISPUTED").length
          const total = statements.length

          const stmtTimes = statements
            .map((s) => s.confirmedAt || s.updatedAt || s.createdAt)
            .filter(Boolean) as string[]
          const allTimes = [r.updatedAt, r.calculatedAt, r.createdAt, ...stmtTimes].filter(Boolean) as string[]
          const latestTime =
            allTimes.length > 0
              ? allTimes.sort((a, b) => new Date(b).getTime() - new Date(a).getTime())[0]
              : r.createdAt

          return {
            ...r,
            updatedAt: latestTime || r.calculatedAt || r.createdAt,
            totalStatementsCount: r.totalStatementsCount ?? total,
            confirmedStatementsCount: r.confirmedStatementsCount ?? confirmed,
            disputedStatementsCount: r.disputedStatementsCount ?? disputed,
          }
        } catch {
          return {
            ...r,
            updatedAt: r.updatedAt || r.calculatedAt || r.createdAt,
          }
        }
      })
    )

    return enriched
  } catch {
    return []
  }
}

export interface BackendSettlementRunDetailResponse {
  run?: SettlementRunSummary
  statements?: OperatorStatementSummary[]
  lines?: SettlementLine[]
}

function normalizeSettlementRunDetail(res: unknown): SettlementRunDetail {
  if (!res || typeof res !== "object") return res as SettlementRunDetail
  const raw = res as Record<string, unknown>
  const data = (raw.data && typeof raw.data === "object" ? raw.data : null) as Record<string, unknown> | null
  const runHeader = (raw.run ?? (data?.run ? data.run : raw)) as SettlementRunSummary
  const rawStatements = (raw.statements ?? data?.statements ?? []) as (OperatorStatementSummary & {
    subsidyRevenueVnd?: number
  })[]
  const rawLines = (raw.lines ?? data?.lines ?? []) as SettlementLine[]

  const statements: OperatorStatementSummary[] = (rawStatements ?? []).map((s) => ({
    ...s,
    subsidyVnd: s.subsidyVnd ?? s.subsidyRevenueVnd ?? 0,
  }))
  const confirmedCount = statements.filter((s) => {
    const st = String(s.status || "").toUpperCase()
    return (
      st === "CONFIRMED" ||
      st === "AUTO_CONFIRMED" ||
      st === "FINAL" ||
      st === "PAYOUT_SCHEDULED" ||
      st === "PAID" ||
      st === "PARTIALLY_PAID" ||
      Boolean(s.confirmedAt && st !== "DISPUTED" && st !== "SUPERSEDED")
    )
  }).length
  const disputedCount = statements.filter((s) => s.status === "DISPUTED").length
  const totalCount = statements.length
  const sumGross = statements.reduce((acc: number, s) => acc + (s.grossRevenueVnd ?? 0), 0)
  const sumNet = statements.reduce(
    (acc: number, s) => acc + (s.netPayableVnd ?? s.grossRevenueVnd ?? 0),
    0
  )
  const sumSubsidy = statements.reduce((acc: number, s) => acc + (s.subsidyVnd ?? 0), 0)
  const sumDeduction = statements.reduce((acc: number, s) => acc + (s.deductionVnd ?? 0), 0)

  const totalGross =
    runHeader.totalGrossRevenueVnd && runHeader.totalGrossRevenueVnd > 0
      ? runHeader.totalGrossRevenueVnd
      : sumGross
  const totalNet =
    runHeader.totalNetPayableVnd && runHeader.totalNetPayableVnd > 0
      ? runHeader.totalNetPayableVnd
      : sumNet > 0
      ? sumNet
      : totalGross
  const totalSubsidy =
    runHeader.totalSubsidyVnd && runHeader.totalSubsidyVnd > 0
      ? runHeader.totalSubsidyVnd
      : sumSubsidy
  const totalDeduction =
    runHeader.totalDeductionVnd && runHeader.totalDeductionVnd > 0
      ? runHeader.totalDeductionVnd
      : sumDeduction

  return {
    ...runHeader,
    settlementRunId: String(runHeader.settlementRunId ?? raw.settlementRunId ?? ""),
    runNo: runHeader.runNo ?? (raw.runNo as string) ?? "",
    periodStart: runHeader.periodStart ?? (raw.periodStart as string) ?? "",
    periodEnd: runHeader.periodEnd ?? (raw.periodEnd as string) ?? "",
    runVersion: Number(runHeader.runVersion ?? raw.runVersion ?? 1),
    status: runHeader.status ?? (raw.status as SettlementRunSummary["status"]) ?? "DRAFT",
    totalGrossRevenueVnd: totalGross,
    totalNetPayableVnd: totalNet,
    totalSubsidyVnd: totalSubsidy,
    totalDeductionVnd: totalDeduction,
    confirmedStatementsCount: runHeader.confirmedStatementsCount ?? confirmedCount,
    totalStatementsCount: runHeader.totalStatementsCount ?? totalCount,
    disputedStatementsCount: runHeader.disputedStatementsCount ?? disputedCount,
    statements,
    lines: rawLines,
    voidable: Boolean(raw.voidable ?? data?.voidable),
  }
}

export async function getSettlementRun(id: string): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>(`/settlement-runs/${id}`)
  return normalizeSettlementRunDetail(res)
}

export async function createSettlementRun(request: CreateSettlementRunRequest): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>("/settlement-runs", {
    method: "POST",
    body: request,
  })
  return normalizeSettlementRunDetail(res)
}

export async function runSettlementAllocationJob(id: string): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>(`/settlement-runs/${id}/allocation-jobs`, {
    method: "POST",
  })
  return normalizeSettlementRunDetail(res)
}

export async function calculateSettlementRun(id: string): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>(`/settlement-runs/${id}/calculations`, {
    method: "POST",
  })
  return normalizeSettlementRunDetail(res)
}

export async function recalculateSettlementRun(id: string): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>(`/settlement-runs/${id}/recalculations`, {
    method: "POST",
  })
  return normalizeSettlementRunDetail(res)
}

/** Runs the DTi allocation job, then calculates the DRAFT run. */
export async function prepareAndCalculateSettlementRun(id: string): Promise<SettlementRunDetail> {
  await runSettlementAllocationJob(id)
  return calculateSettlementRun(id)
}

/** Runs the DTi allocation job, then recalculates the run into a new version. */
export async function prepareAndRecalculateSettlementRun(id: string): Promise<SettlementRunDetail> {
  await runSettlementAllocationJob(id)
  return recalculateSettlementRun(id)
}

export async function submitSettlementRun(id: string): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>(`/settlement-runs/${id}/submit`, {
    method: "POST",
  })
  return normalizeSettlementRunDetail(res)
}

/** Voids the run from any status; the server answers 403/404/422 when it cannot (UNI-88 B1, B2). */
export async function voidSettlementRun(id: string): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>(`/settlement-runs/${id}/void`, {
    method: "POST",
  })
  return normalizeSettlementRunDetail(res)
}

export async function getSettlementApprovals(id: string): Promise<SettlementApproval[]> {
  try {
    const res = await apiRequest<SettlementApproval[] | { items?: SettlementApproval[] }>(
      `/settlement-runs/${id}/approvals`
    )
    if (Array.isArray(res)) return res
    if (res && Array.isArray(res.items)) return res.items
    return []
  } catch {
    return []
  }
}

export async function getSettlementStatements(id: string, version?: number): Promise<OperatorStatementSummary[]> {
  const query = version !== undefined ? `?version=${version}` : ""
  try {
    const res = await apiRequest<OperatorStatementSummary[] | { items?: OperatorStatementSummary[] }>(
      `/settlement-runs/${id}/statements${query}`
    )
    if (Array.isArray(res)) return res
    if (res && Array.isArray(res.items)) return res.items
    return []
  } catch {
    return []
  }
}

export async function getSettlementComparisons(
  id: string,
  fromVersion?: number,
  toVersion?: number
): Promise<SettlementComparison> {
  const searchParams = new URLSearchParams()
  if (fromVersion !== undefined) searchParams.set("fromVersion", String(fromVersion))
  if (toVersion !== undefined) searchParams.set("toVersion", String(toVersion))
  const qs = searchParams.toString() ? `?${searchParams.toString()}` : ""
  const raw = await apiRequest<
    Omit<SettlementComparison, "organizations" | "lines"> & {
      organizations?: (ComparisonOrgItem & { lines?: ComparisonLineItem[] })[]
      lines?: ComparisonLineItem[]
    }
  >(`/settlement-runs/${id}/comparisons${qs}`)
  return normalizeSettlementComparison(raw)
}

// The API nests the lines under each organization; the screens read one flat list and an organization name (UNI-78 Q14).
function normalizeSettlementComparison(
  raw: Omit<SettlementComparison, "organizations" | "lines"> & {
    organizations?: (ComparisonOrgItem & { lines?: ComparisonLineItem[] })[]
    lines?: ComparisonLineItem[]
  }
): SettlementComparison {
  const organizations = (raw.organizations ?? []).map((org) => ({
    organizationCode: org.organizationCode,
    organizationName: org.organizationName || org.organizationCode || "",
    fromTotalVnd: org.fromTotalVnd,
    toTotalVnd: org.toTotalVnd,
    deltaVnd: org.deltaVnd,
  }))
  const lines =
    raw.lines ??
    (raw.organizations ?? []).flatMap((org) =>
      (org.lines ?? []).map((line) => ({ ...line, organizationCode: org.organizationCode }))
    )
  return { settlementRunId: raw.settlementRunId, fromVersion: raw.fromVersion, toVersion: raw.toVersion, organizations, lines }
}

export function normalizeStatementEvidence(raw: Record<string, unknown> | null | undefined): StatementEvidence {
  if (!raw) return raw as unknown as StatementEvidence
  const id = Number(raw.statementEvidenceId ?? raw.evidenceId ?? 0)
  const size = Number(raw.sizeBytes ?? raw.fileSizeBytes ?? 0)
  return {
    ...(raw as unknown as StatementEvidence),
    evidenceId: id,
    statementEvidenceId: id,
    fileSizeBytes: size,
    sizeBytes: size,
    fileName: String(raw.fileName ?? ""),
    mimeType: String(raw.contentType ?? raw.mimeType ?? "application/octet-stream"),
    contentType: String(raw.contentType ?? raw.mimeType ?? "application/octet-stream"),
  }
}

export async function getOperatorStatement(id: string): Promise<StatementDetailResponse> {
  const res = await apiRequest<StatementDetailResponse>(`/operator-statements/${id}`)
  const rawStatement = res.statement as OperatorStatementSummary & { subsidyRevenueVnd?: number }
  return {
    ...res,
    statement: {
      ...res.statement,
      subsidyVnd: res.statement.subsidyVnd ?? rawStatement.subsidyRevenueVnd ?? 0,
    },
    routeItems: res.routeItems ?? [],
    evidenceFiles: (res.evidenceFiles ?? []).map((f) =>
      normalizeStatementEvidence(f as unknown as Record<string, unknown>)
    ),
  }
}

export async function confirmOperatorStatement(
  id: string,
  comment?: string
): Promise<StatementDetailResponse> {
  return apiRequest<StatementDetailResponse>(`/operator-statements/${id}/confirm`, {
    method: "POST",
    body: comment ? { comment } : {},
  })
}

export async function disputeOperatorStatement(
  id: string,
  comment: string
): Promise<StatementDetailResponse> {
  return apiRequest<StatementDetailResponse>(`/operator-statements/${id}/dispute`, {
    method: "POST",
    body: { comment },
  })
}

export async function uploadStatementEvidence(
  id: string,
  file: File,
  onProgress?: (progress: UploadProgress) => void
): Promise<StatementEvidence> {
  const formData = new FormData()
  formData.append("file", await compressImageForUpload(file))
  const res = await apiFormRequestWithProgress<Record<string, unknown>>(
    `/operator-statements/${id}/evidence`,
    formData,
    onProgress
  )
  return normalizeStatementEvidence(res)
}

export async function deleteStatementEvidence(
  id: string,
  evidenceId: number
): Promise<void> {
  return apiRequest<void>(`/operator-statements/${id}/evidence/${evidenceId}`, {
    method: "DELETE",
  })
}

export async function approveSettlementRun(
  id: string,
  comment?: string
): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>(`/settlement-runs/${id}/approve`, {
    method: "POST",
    body: comment ? { comment } : {},
  })
  return normalizeSettlementRunDetail(res)
}

export async function rejectSettlementRun(
  id: string,
  comment: string
): Promise<SettlementRunDetail> {
  const res = await apiRequest<unknown>(`/settlement-runs/${id}/reject`, {
    method: "POST",
    body: { comment },
  })
  return normalizeSettlementRunDetail(res)
}

export async function uploadDecisionEvidence(
  id: string,
  file: File,
  onProgress?: (progress: UploadProgress) => void
): Promise<StatementEvidence> {
  const formData = new FormData()
  formData.append("file", await compressImageForUpload(file))
  const res = await apiFormRequestWithProgress<Record<string, unknown>>(
    `/settlement-runs/${id}/decision-evidence`,
    formData,
    onProgress
  )
  return normalizeStatementEvidence(res)
}

export async function deleteDecisionEvidence(
  id: string,
  evidenceId: number
): Promise<void> {
  return apiRequest<void>(`/settlement-runs/${id}/decision-evidence/${evidenceId}`, {
    method: "DELETE",
  })
}
