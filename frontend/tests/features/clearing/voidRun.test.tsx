import { beforeEach, describe, expect, it, vi } from "vitest"
import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import React from "react"
import { App } from "antd"
import { RunDetailView } from "../../../src/features/clearing/components/RunDetailView"
import { RunStatusTag } from "../../../src/features/clearing/components/RunStatusTag"
import { StatementDetailScreen } from "../../../src/features/statements/components/StatementDetailScreen"
import { StatementListScreen } from "../../../src/features/statements/components/StatementListScreen"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import type {
  OperatorStatementSummary,
  SettlementRunDetail,
  SettlementRunStatus,
  StatementDetailResponse,
} from "../../../src/types/clearing"

// UNI-88 TEST.md T23 to T30: the Void action, its popup, and the read-only look of a VOID run (SPECS B1, B3, Q5, Q9, Q11).
const api = vi.hoisted(() => ({
  voidSettlementRun: vi.fn(),
  prepareAndCalculateSettlementRun: vi.fn(),
  prepareAndRecalculateSettlementRun: vi.fn(),
  submitSettlementRun: vi.fn(),
  getOperatorStatement: vi.fn(),
  getSettlementRun: vi.fn(),
  getSettlementRuns: vi.fn(),
  getSettlementStatements: vi.fn(),
  getSettlementTasks: vi.fn(),
}))

vi.mock("../../../src/services/clearingService", () => api)
vi.mock("next/navigation", () => ({ useParams: () => ({ statementId: "st-1" }) }))
vi.mock("../../../src/components/layout/PageHero", async () => {
  const react = await import("react")
  return {
    PageHero: (props: { title?: React.ReactNode; badge?: React.ReactNode; actions?: React.ReactNode }) =>
      react.createElement("div", null, props.title, props.badge, props.actions),
  }
})
vi.mock("../../../src/features/clearing/components/tab/OverviewTab", () => ({ OverviewTab: () => null }))
vi.mock("../../../src/features/clearing/components/tab/StatementsTab", () => ({ StatementsTab: () => null }))
vi.mock("../../../src/features/clearing/components/tab/CalculationsTab", () => ({ CalculationsTab: () => null }))
vi.mock("../../../src/features/clearing/components/tab/DisputesTab", () => ({ DisputesTab: () => null }))
vi.mock("../../../src/features/clearing/components/tab/ApprovalsTab", () => ({ ApprovalsTab: () => null }))
vi.mock("../../../src/features/clearing/components/tab/VersionsTab", () => ({ VersionsTab: () => null }))
vi.mock("../../../src/features/clearing/components/RunKpiCards", () => ({ RunKpiCards: () => null }))
vi.mock("../../../src/features/clearing/components/RunProgressSteps", () => ({ RunProgressSteps: () => null }))
vi.mock("../../../src/features/clearing/components/PrintReportButton", () => ({ PrintReportButton: () => null }))
vi.mock("../../../src/features/clearing/components/VersionComparisonModal", () => ({ VersionComparisonModal: () => null }))
vi.mock("../../../src/features/clearing/components/SettlementTaskCardList", () => ({ SettlementTaskCardList: () => null }))
vi.mock("../../../src/features/statements/components/StatementCountdown", () => ({ StatementCountdown: () => null }))
vi.mock("../../../src/features/statements/components/StatementRouteBreakdownTable", () => ({ StatementRouteBreakdownTable: () => null }))
vi.mock("../../../src/features/statements/components/StatementEvidenceSection", () => ({ StatementEvidenceSection: () => null }))
vi.mock("../../../src/features/statements/components/ConfirmStatementModal", () => ({ ConfirmStatementModal: () => null }))
vi.mock("../../../src/features/statements/components/DisputeStatementModal", () => ({ DisputeStatementModal: () => null }))
vi.mock("../../../src/features/statements/components/StatementVersionComparison", () => ({ StatementVersionComparison: () => null }))
vi.mock("../../../src/features/statements/components/StatementFilterCard", () => ({ StatementFilterCard: () => null }))

function run(overrides: Partial<SettlementRunDetail>): SettlementRunDetail {
  return {
    settlementRunId: "run-01",
    runNo: "CLR-20261001-001",
    runType: "REGULAR",
    periodType: "MONTHLY",
    periodStart: "2026-10-01",
    periodEnd: "2026-10-31",
    runVersion: 1,
    status: "CALCULATED",
    statements: [],
    lines: [],
    ...overrides,
  }
}

function signInAs(roles: string[], permissions: string[]) {
  useAuthStore.setState({ user: { roles, permissions } as unknown as ReturnType<typeof useAuthStore.getState>["user"] })
}

function renderRun(runValue: SettlementRunDetail, onReload: () => void) {
  render(
    <I18nProvider>
      <App>
        <RunDetailView run={runValue} onReload={onReload} />
      </App>
    </I18nProvider>,
  )
}

async function openVoidPopup() {
  fireEvent.click(screen.getByText("Thao tác"))
  fireEvent.click(await screen.findByText("Hủy kỳ"))
  // One click opens exactly one popup (B3).
  expect(await screen.findAllByRole("dialog")).toHaveLength(1)
}

describe("UNI-88 the Void action on a run", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    signInAs(["CLEARING_OPERATOR"], ["SETTLEMENT:RUN", "SETTLEMENT:VOID"])
  })

  it("T23 a voidable run has the Hủy kỳ item in the Thao tác menu", async () => {
    renderRun(run({ voidable: true }), vi.fn())

    fireEvent.click(screen.getByText("Thao tác"))

    expect(await screen.findByText("Hủy kỳ")).toBeDefined()
  })

  it("T24 a run that is not voidable has no Hủy kỳ item", async () => {
    renderRun(run({ voidable: false }), vi.fn())

    fireEvent.click(screen.getByText("Thao tác"))
    await screen.findByText("Tính lại kỳ", { exact: false })

    expect(screen.queryByText("Hủy kỳ")).toBeNull()
  })

  it("T25 Hủy kỳ asks first; Giữ lại closes the popup without calling the API", async () => {
    renderRun(run({ voidable: true }), vi.fn())

    await openVoidPopup()
    fireEvent.click(screen.getByRole("button", { name: "Giữ lại" }))

    expect(api.voidSettlementRun).not.toHaveBeenCalled()
  })

  it("T26 confirming calls the API once with the run id, shows the success message and reloads", async () => {
    api.voidSettlementRun.mockResolvedValue(run({ status: "VOID" }))
    const onReload = vi.fn()
    renderRun(run({ voidable: true }), onReload)

    await openVoidPopup()
    fireEvent.click(screen.getByRole("button", { name: "Hủy kỳ" }))

    await waitFor(() => expect(api.voidSettlementRun).toHaveBeenCalledTimes(1))
    expect(api.voidSettlementRun).toHaveBeenCalledWith("run-01")
    expect(await screen.findByText("Đã hủy kỳ bù trừ")).toBeDefined()
    expect(onReload).toHaveBeenCalledTimes(1)
  })

  it("T27 when the API refuses, its message is shown and the page is not reloaded", async () => {
    api.voidSettlementRun.mockRejectedValue(new Error("Kỳ quyết toán đã bị hủy, không thao tác được"))
    const onReload = vi.fn()
    renderRun(run({ voidable: true }), onReload)

    await openVoidPopup()
    fireEvent.click(screen.getByRole("button", { name: "Hủy kỳ" }))

    expect(await screen.findByText("Kỳ quyết toán đã bị hủy, không thao tác được")).toBeDefined()
    expect(onReload).not.toHaveBeenCalled()
  })
})

describe("UNI-88 a VOID run looks read-only", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    signInAs(["OPERATOR_ACCOUNTANT"], ["STATEMENT:CONFIRM"])
  })

  it("T28 the status tag of a VOID run says Đã hủy", () => {
    render(
      <I18nProvider>
        <RunStatusTag status="VOID" />
      </I18nProvider>,
    )

    expect(screen.getByText("Đã hủy")).toBeDefined()
  })

  it("T29 the statement of a VOID run has no confirm or dispute button and shows the Kỳ đã hủy banner", async () => {
    api.getOperatorStatement.mockResolvedValue(statementDetail("VOID"))
    api.getSettlementRun.mockResolvedValue(run({}))

    renderStatementDetail()

    expect(await screen.findByText("Kỳ đã hủy")).toBeDefined()
    expect(screen.queryByText("Khiếu nại / Từ chối")).toBeNull()
  })

  it("T29 control: the same statement of a CALCULATED run keeps the dispute button and has no banner", async () => {
    api.getOperatorStatement.mockResolvedValue(statementDetail("CALCULATED"))
    api.getSettlementRun.mockResolvedValue(run({}))

    renderStatementDetail()

    expect(await screen.findByText("Khiếu nại / Từ chối")).toBeDefined()
    expect(screen.queryByText("Kỳ đã hủy")).toBeNull()
  })

  it("T30 the statement list marks a statement of a VOID run with Đã hủy", async () => {
    api.getSettlementRuns.mockResolvedValue([run({ status: "VOID" })])
    api.getSettlementStatements.mockResolvedValue([statementSummary()])
    api.getSettlementTasks.mockResolvedValue([])

    render(
      <I18nProvider>
        <StatementListScreen />
      </I18nProvider>,
    )

    expect(await screen.findByText("Đã hủy")).toBeDefined()
  })
})

function statementSummary(): OperatorStatementSummary {
  return {
    operatorStatementId: "st-1",
    statementNo: "CLR-20261001-001-TRANSERCO-V1",
    settlementRunId: "run-01",
    organizationId: 4,
    organizationCode: "TRANSERCO",
    organizationName: "Transerco",
    runVersion: 1,
    status: "DRAFT",
    grossRevenueVnd: 300000,
  } as OperatorStatementSummary
}

function statementDetail(runStatus: SettlementRunStatus): StatementDetailResponse {
  return {
    statement: statementSummary(),
    routeItems: [],
    evidenceFiles: [],
    lines: [],
    progress: { runVersion: 1, runStatus, hasSubsidy: false, statements: [], approvals: [] },
  } as unknown as StatementDetailResponse
}

function renderStatementDetail() {
  render(
    <I18nProvider>
      <App>
        <StatementDetailScreen />
      </App>
    </I18nProvider>,
  )
}
