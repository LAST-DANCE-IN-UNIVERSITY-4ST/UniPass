/**
 * DTOs for Revenue Clearing (Module Chia & Duyệt).
 * Matches backend contracts in `docs/api/chia-duyet.md` and `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md`.
 */

export type SettlementRunStatus =
  | "DRAFT"
  | "CALCULATING"
  | "CALCULATED"
  | "PENDING_APPROVAL"
  | "LEVEL_1_APPROVED"
  | "APPROVED"
  | "REJECTED"
  | "VOID"

export type StatementStatus =
  | "DRAFT"
  | "CONFIRMED"
  | "AUTO_CONFIRMED"
  | "DISPUTED"
  | "SUPERSEDED"
  | "FINAL"
  | "PAYOUT_SCHEDULED"
  | "PAID"
  | "PARTIALLY_PAID"

export type PeriodType = "MONTHLY" | "DAILY"
export type RunType = "REGULAR" | "ADJUSTMENT"

export type TaskType =
  | "CONFIRM_STATEMENT"
  | "CALCULATE"
  | "RECALCULATE"
  | "SUBMIT"
  | "APPROVE_RUN"

export interface SettlementTaskItem {
  taskType: TaskType
  settlementRunId: string
  runNo: string
  /** First day of the settlement month, `YYYY-MM-DD` (SettlementTaskResponse.periodStart). */
  periodStart: string
  runVersion: number
  operatorStatementId?: number
  statementNo?: string
  organizationCode?: string
  confirmDeadlineAt?: string
  autoConfirmedStatementNos?: string[]
}

export interface SettlementRunSummary {
  settlementRunId: string
  runNo: string
  runType: RunType
  periodType: PeriodType
  periodStart: string
  periodEnd: string
  runVersion: number
  status: SettlementRunStatus
  // Whether voiding is switched on, sent on each run of a list; false hides the VOID runs (UNI-88 follow-up).
  voidEnabled?: boolean
  totalGrossRevenueVnd?: number
  totalSubsidyVnd?: number
  totalCashCollectedVnd?: number
  totalDeductionVnd?: number
  totalNetPayableVnd?: number
  confirmedStatementsCount?: number
  totalStatementsCount?: number
  disputedStatementsCount?: number
  hasSubsidy?: boolean
  calculatedBy?: string
  calculatedByName?: string
  calculatedAt?: string
  createdAt?: string
  updatedAt?: string
}

export interface StatementEvidence {
  evidenceId: number
  statementEvidenceId?: number
  fileName: string
  fileSizeBytes?: number
  sizeBytes?: number
  mimeType?: string
  contentType?: string
  uploadedAt: string
  uploadedBy?: string
  uploadedByName?: string
}

export interface StatementRouteItem {
  routeId: number
  routeCode?: string
  routeName?: string
  modeId?: number
  modeName?: string
  transportMode?: string
  boardingsCount: number
  totalDistanceM?: number
  totalDistanceKm: number
  amountVnd?: number
  grossAmountVnd?: number
}

// Boardings (a_i), distance (b_i) and money of one route of a statement, from the API (UNI-99-ui). routeId is null for lines with no route.
export interface StatementRouteTotal {
  routeId: number | null
  routeCode?: string
  routeName?: string
  boardingsCount: number
  totalDistanceM: number
  totalDistanceKm: number
  amountVnd: number
}

export interface StatementDetailResponse {
  statement: OperatorStatementSummary
  routeItems: StatementRouteItem[]
  routeTotals?: StatementRouteTotal[]
  evidenceFiles: StatementEvidence[]
  lines?: SettlementLine[]
  progress?: StatementProgress
}

// Current progress of the run a statement belongs to (UNI-78 Q8–Q10); the screen draws the steps from it.
export interface StatementProgress {
  runVersion: number
  runStatus: SettlementRunStatus
  createdAt?: string
  calculatedAt?: string
  hasSubsidy: boolean
  statements: Pick<OperatorStatementSummary, "organizationCode" | "organizationName" | "status" | "confirmedAt">[]
  approvals: Pick<SettlementApproval, "stepNo" | "decision" | "decidedAt">[]
}

export interface OperatorStatementSummary {
  operatorStatementId: string | number
  statementNo: string
  settlementRunId?: string
  organizationId: number
  organizationCode: string
  organizationName: string
  runVersion: number
  status: StatementStatus
  grossRevenueVnd: number
  subsidyRevenueVnd?: number
  subsidyVnd?: number
  cashCollectedVnd?: number
  deductionVnd?: number
  netPayableVnd?: number
  // Revenue by ticket kind, integers in VND, from the API (UNI-99-ui). Free = free-card subsidy + Ring 1 subsidy; total = the five columns added up.
  singleRideRevenueVnd?: number
  dayPassRevenueVnd?: number
  weekPassRevenueVnd?: number
  monthPassRevenueVnd?: number
  freeRevenueVnd?: number
  totalRevenueVnd?: number
  confirmDeadlineAt?: string
  autoConfirmed?: boolean
  confirmComment?: string
  confirmedBy?: string
  confirmedByName?: string
  confirmedAt?: string
  createdAt?: string
  updatedAt?: string
  evidenceFiles?: StatementEvidence[]
  routeItems?: StatementRouteItem[]
}

export interface SettlementLine {
  settlementLineId: number
  settlementRunId: string
  operatorStatementId?: string
  organizationId: number
  organizationCode?: string
  organizationName?: string
  routeId?: number
  routeCode?: string
  routeName?: string
  revenueClass: string
  fundingSource: string
  direction?: string
  amountVnd: number
  sourcePassAllocationId?: string
  sourceRideBusinessDate?: string
  ticketNo?: string
  ticketCode?: string
  ticketName?: string
  // Catalog code of the ticket product behind a pass line: MULTI_DAY, MULTI_WEEK or MULTI_MONTH (UNI-99-ui §1J)
  ticketProductCode?: string
  passengerName?: string
  // Single-ride lines only (UNI-84): up to three rider names and how many riders the line has in all, a guest counting as one.
  passengerNames?: string[]
  passengerCount?: number
  aiBoardings?: number
  totalDistanceM?: number
  biDistanceKm?: number
  unitPriceModeText?: string
}

export interface SettlementApproval {
  settlementApprovalId: number
  settlementRunId: string
  stepNo: number
  approvalLevel: string
  // The role the policy required: tells which authority of step 2 (regulator or finance) made this decision.
  requiredRoleCode?: string
  runVersion: number
  decision: "APPROVED" | "REJECTED"
  decidedBy: string
  decidedByName?: string
  organizationCode?: string
  decidedAt: string
  comment?: string
  evidenceFiles?: StatementEvidence[]
}

export interface ComparisonOrgItem {
  organizationCode?: string
  organizationName: string
  fromTotalVnd: number
  toTotalVnd: number
  deltaVnd: number
}

export interface ComparisonLineItem {
  organizationCode?: string
  routeId?: number
  routeCode?: string
  routeName?: string
  revenueClass: string
  fromAmountVnd: number
  toAmountVnd: number
  deltaVnd: number
}

export interface SettlementComparison {
  settlementRunId: string
  fromVersion: number
  toVersion: number
  organizations: ComparisonOrgItem[]
  lines: ComparisonLineItem[]
}

export interface SettlementRunDetail extends SettlementRunSummary {
  // True when the server says the caller may void this run now (switch on, permission held, run not VOID). UNI-88 Q9.
  voidable?: boolean
  inputDataHash?: string
  calculatedBy?: string
  calculatedByName?: string
  calculatedAt?: string
  notes?: string
  createdAt?: string
  statements?: OperatorStatementSummary[]
  lines?: SettlementLine[]
  approvals?: SettlementApproval[]
}

export interface CreateSettlementRunRequest {
  periodMonth: string
  runType?: RunType
}

