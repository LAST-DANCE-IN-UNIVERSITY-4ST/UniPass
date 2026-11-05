"use client"

import { useEffect, useState } from "react"
import { Alert, Button, DatePicker, Empty, Skeleton, Tag } from "antd"
import type { Dayjs } from "dayjs"
import { FormPanel, FormPanelActions, FormPanelTitle } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import {
  calculateSettlementRun,
  createSettlementRun,
  listSettlementRuns,
  listSettlementTasks,
  recalculateSettlementRun,
} from "../../../services/settlementService"
import type { SettlementRunSummary, SettlementTask } from "../../../types/settlement"

const STATUS_COLOR: Record<string, string> = {
  DRAFT: "default",
  CALCULATED: "processing",
  PENDING_APPROVAL: "warning",
  LEVEL_1_APPROVED: "warning",
  APPROVED: "success",
  REJECTED: "error",
  PAYOUT_IN_PROGRESS: "processing",
  CLOSED: "success",
  VOID: "default",
}

const TASK_LABEL: Record<SettlementTask["taskType"], string> = {
  CONFIRM_STATEMENT: "Xác nhận sao kê",
  CALCULATE: "Cần tính kỳ",
  RECALCULATE: "Cần tính lại kỳ",
  SUBMIT: "Cần trình duyệt",
  APPROVE_RUN: "Cần phê duyệt",
}

/**
 * UI for an operator to open a settlement run and choose which step to run on it, reusing Kiên's existing
 * `SettlementRunController`/`SettlementTaskController` API as-is (UNI-75 Q5, Q6). There is no real cron here: every
 * action below runs immediately when clicked, not on a schedule — automatic scheduling stays "designed, not built".
 */
export function SettlementJobsPanel() {
  const { t } = useTranslation()
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [runs, setRuns] = useState<SettlementRunSummary[]>([])
  const [tasks, setTasks] = useState<SettlementTask[]>([])
  const [month, setMonth] = useState<Dayjs | null>(null)
  const [busyRunId, setBusyRunId] = useState<string | null>(null)
  const [refreshToken, setRefreshToken] = useState(0)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const [runPage, taskList] = await Promise.all([listSettlementRuns(0, 20), listSettlementTasks()])
        if (cancelled) return
        setRuns(runPage.items)
        setTasks(taskList)
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof ApiError && err.message ? err.message : t("settlement.loadError", { fallback: "Không tải được danh sách kỳ quyết toán" }))
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [refreshToken, t])

  const openRun = async () => {
    if (!month) return
    setError(null)
    try {
      await createSettlementRun(month.format("YYYY-MM"))
      setMonth(null)
      setRefreshToken((v) => v + 1)
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("settlement.openError", { fallback: "Mở kỳ quyết toán thất bại" }))
    }
  }

  const runAction = async (run: SettlementRunSummary, action: "calculate" | "recalculate") => {
    setBusyRunId(run.settlementRunId)
    setError(null)
    try {
      if (action === "calculate") await calculateSettlementRun(run.settlementRunId)
      else await recalculateSettlementRun(run.settlementRunId)
      setRefreshToken((v) => v + 1)
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("settlement.actionError", { fallback: "Thao tác thất bại" }))
    } finally {
      setBusyRunId(null)
    }
  }

  if (loading) {
    return (
      <div className="flex flex-col gap-4">
        <Skeleton active paragraph={{ rows: 3 }} />
        <Skeleton active paragraph={{ rows: 5 }} />
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      {error ? <Alert type="error" showIcon title={error} closable onClose={() => setError(null)} /> : null}

      <Alert
        type="info"
        showIcon
        title={t("settlement.notCronNote", {
          fallback: "Màn này chỉ cho chọn và chạy ngay một bước đã có sẵn của kỳ quyết toán — chưa có cơ chế tự động chạy theo lịch.",
        })}
      />

      <FormPanel>
        <FormPanelTitle>{t("settlement.pendingWork", { fallback: "Việc đang chờ bạn" })}</FormPanelTitle>
        <div className="p-4 sm:p-5">
          {tasks.length === 0 ? (
            <Empty description={t("settlement.noPendingWork", { fallback: "Không có việc nào đang chờ" })} />
          ) : (
            <ul className="m-0 flex list-none flex-col gap-2 p-0">
              {tasks.map((task, index) => (
                <li key={`${task.taskType}-${task.settlementRunId}-${index}`} className="flex items-center justify-between gap-3 text-sm">
                  <span style={{ color: "var(--color-text)" }}>
                    {TASK_LABEL[task.taskType]} — {task.runNo}
                  </span>
                  <Tag color={STATUS_COLOR[task.runStatus]}>{task.runStatus}</Tag>
                </li>
              ))}
            </ul>
          )}
        </div>
      </FormPanel>

      <FormPanel>
        <FormPanelTitle>{t("settlement.openNewRun", { fallback: "Mở kỳ quyết toán mới" })}</FormPanelTitle>
        <div className="p-4 sm:p-5">
          <div className="flex flex-wrap items-center gap-3">
            <DatePicker picker="month" value={month} onChange={setMonth} placeholder={t("settlement.pickMonth", { fallback: "Chọn tháng" })} />
            <Button type="primary" disabled={!month} onClick={() => void openRun()}>
              {t("settlement.openAction", { fallback: "Mở kỳ" })}
            </Button>
          </div>
        </div>
      </FormPanel>

      <FormPanel>
        <FormPanelTitle>{t("settlement.runList", { fallback: "Danh sách kỳ quyết toán" })}</FormPanelTitle>
        <div className="p-4 sm:p-5">
          {runs.length === 0 ? (
            <Empty description={t("settlement.noRuns", { fallback: "Chưa có kỳ quyết toán nào" })} />
          ) : (
            <ul className="m-0 flex list-none flex-col p-0">
              {runs.map((run, index) => (
                <li
                  key={run.settlementRunId}
                  className="flex flex-wrap items-center justify-between gap-3 py-3"
                  style={index === runs.length - 1 ? undefined : { borderBottom: "1px solid var(--color-border)" }}
                >
                  <div>
                    <div className="font-semibold" style={{ color: "var(--color-text)" }}>
                      {run.runNo}
                    </div>
                    <div className="text-xs" style={{ color: "var(--color-text-muted)" }}>
                      {run.periodStart} → {run.periodEnd}
                    </div>
                  </div>
                  <Tag color={STATUS_COLOR[run.status]}>{run.status}</Tag>
                  <div>
                    {run.status === "DRAFT" ? (
                      <Button size="small" loading={busyRunId === run.settlementRunId} onClick={() => void runAction(run, "calculate")}>
                        {t("settlement.calculateAction", { fallback: "Tính toán" })}
                      </Button>
                    ) : null}
                    {run.status === "CALCULATED" || run.status === "REJECTED" ? (
                      <Button size="small" loading={busyRunId === run.settlementRunId} onClick={() => void runAction(run, "recalculate")}>
                        {t("settlement.recalculateAction", { fallback: "Tính lại" })}
                      </Button>
                    ) : null}
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>
        <FormPanelActions>
          <Button onClick={() => setRefreshToken((v) => v + 1)}>{t("common.refresh", { fallback: "Tải lại" })}</Button>
        </FormPanelActions>
      </FormPanel>
    </div>
  )
}
