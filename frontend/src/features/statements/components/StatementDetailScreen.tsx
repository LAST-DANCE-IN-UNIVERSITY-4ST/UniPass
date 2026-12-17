"use client"

import React, { useEffect, useState, useCallback } from "react"
import Link from "next/link"
import { useParams } from "next/navigation"
import { PageHero } from "../../../components/layout/PageHero"
import { Button, Spin, Alert } from "antd"
import {
  ArrowLeftOutlined,
  ReloadOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  FileTextOutlined,
  DollarCircleOutlined,
  CompassOutlined,
  UsergroupAddOutlined,
  SafetyCertificateOutlined,
  SwapOutlined,
  TagsOutlined,
} from "@ant-design/icons"
import { getOperatorStatement, getSettlementRun } from "../../../services/clearingService"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import { formatMoneyVnd, formatDistanceKm, formatDateTime } from "../../clearing/lib/clearingFormat"
import type { StatementDetailResponse, SettlementLine } from "../../../types/clearing"
import { RunProgressSteps } from "../../clearing/components/RunProgressSteps"
import { progressToRun } from "../lib/statementProgress"
import { StatementStatusTag } from "./StatementStatusTag"
import { StatementCountdown } from "./StatementCountdown"
import { StatementRouteBreakdownTable } from "./StatementRouteBreakdownTable"
import { OrgRevenueTable } from "../../clearing/components/OrgRevenueTable"
import { RouteRevenueChart } from "../../clearing/components/RouteRevenueChart"
import { RevenueByKindChart } from "../../clearing/components/RevenueByKindChart"
import { countRootTickets } from "../../clearing/components/SettlementBreakdownTreeTable"
import { StatementEvidenceSection } from "./StatementEvidenceSection"
import { PrintReportButton } from "../../clearing/components/PrintReportButton"
import { buildStatementReportDoc } from "../../clearing/lib/reportDocs"
import { StatementVersionComparison } from "./StatementVersionComparison"
import { ConfirmStatementModal } from "./ConfirmStatementModal"
import { DisputeStatementModal } from "./DisputeStatementModal"
import { VersionComparisonModal } from "../../clearing/components/VersionComparisonModal"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export function StatementDetailScreen() {
  const { t } = useTranslation()
  const params = useParams()
  const statementId = Array.isArray(params?.statementId)
    ? params.statementId[0]
    : (params?.statementId as string)

  const [data, setData] = useState<StatementDetailResponse | null>(null)
  const [statementLines, setStatementLines] = useState<SettlementLine[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [confirmModalVisible, setConfirmModalVisible] = useState(false)
  const [disputeModalVisible, setDisputeModalVisible] = useState(false)
  const [comparisonModalVisible, setComparisonModalVisible] = useState(false)

  const user = useAuthStore((s) => s.user)
  const canConfirm = Boolean(
    user?.permissions?.includes("STATEMENT:CONFIRM") || user?.roles?.includes("OPERATOR_ACCOUNTANT")
  )

  const loadData = useCallback(
    // refreshLines = false after a change of evidence files: only the statement is read again, not every line of the run (UNI-86).
    (showSpinner = true, refreshLines = true) => {
      if (!statementId) return
      if (showSpinner) setLoading(true)
      setError(null)
      getOperatorStatement(statementId)
        .then((res) => {
          setData(res)
          if (refreshLines && res?.statement?.settlementRunId) {
            getSettlementRun(res.statement.settlementRunId)
              .then((run) => {
                if (run?.lines && run.lines.length > 0) {
                  setStatementLines(run.lines)
                }
              })
              .catch(() => {
                // Silently fallback if run fetch fails
              })
          }
        })
        .catch((err) => {
          setError(extractErrorMessage(err, "Không thể tải chi tiết bảng kê sao kê"))
        })
        .finally(() => {
          if (showSpinner) setLoading(false)
        })
    },
    [statementId]
  )

  useEffect(() => {
    if (!statementId) return
    let cancelled = false

    getOperatorStatement(statementId)
      .then((res) => {
        if (!cancelled) {
          setData(res)
          if (res?.statement?.settlementRunId) {
            getSettlementRun(res.statement.settlementRunId)
              .then((run) => {
                if (cancelled) return
                if (run?.lines && run.lines.length > 0) {
                  setStatementLines(run.lines)
                }
              })
              .catch(() => {})
          }
        }
      })
      .catch((err) => {
        if (!cancelled) setError(extractErrorMessage(err, "Không thể tải chi tiết bảng kê sao kê"))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [statementId])

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh]">
        <Spin size="large" />
        <span className="text-xs text-text-muted mt-3">Đang tải bảng kê sao kê...</span>
      </div>
    )
  }

  if (error || !data) {
    return (
      <div className="w-full max-w-4xl mx-auto py-8 space-y-4">
        <Alert
          title="Không thể hiển thị bảng kê sao kê"
          description={error || "Bảng kê không tồn tại hoặc bạn không có quyền xem bảng kê này."}
          type="error"
          showIcon
          action={
            <Button size="small" icon={<ReloadOutlined />} onClick={() => loadData(true)}>
              Thử lại
            </Button>
          }
        />
        <div>
          <Link href="/statements">
            <Button icon={<ArrowLeftOutlined />}>Quay lại danh sách sao kê</Button>
          </Link>
        </div>
      </div>
    )
  }

  const { statement, routeItems = [], evidenceFiles = [] } = data
  const isDraft = statement.status === "DRAFT"
  // The run of this statement was voided: the statement is read-only (UNI-88 Q11).
  const runVoided = data.progress?.runStatus === "VOID"
  const versionRun = progressToRun(statement, data.progress)

  // Lượt và cự ly cộng trên mọi dòng doanh thu của đơn vị (vé lượt, vé thời gian, miễn phí), từ số API trả theo tuyến (UNI-99-ui)
  const routeTotals = data.routeTotals ?? []
  const totalBoardings = routeTotals.reduce((acc, r) => acc + r.boardingsCount, 0)
  const totalDistance = routeTotals.reduce((acc, r) => acc + r.totalDistanceM, 0) / 1000
  const totalNet = statement.netPayableVnd ?? statement.grossRevenueVnd
  // The lines the breakdown table draws, and the ticket count of the card is the number of its root rows (UNI-99-ui, "Tổng số vé")
  const breakdownLines = data.lines && data.lines.length > 0 ? data.lines : statementLines
  const totalTickets = countRootTickets(breakdownLines, statement.organizationCode)

  return (
    <div className="w-full min-w-0 space-y-4">
      <PageHero
        icon={FileTextOutlined}
        breadcrumbTitle={t("clearing.statementDetailCrumb", { fallback: "Chi tiết sao kê" })}
        title={statement.statementNo}
        subtitle={t("clearing.statementDetailMeta", {
          org: statement.organizationName || statement.organizationCode,
          version: statement.runVersion,
          fallback: "Đơn vị {{org}} · Phiên bản V{{version}}",
        })}
        badge={
          <StatementStatusTag status={statement.status} autoConfirmed={statement.autoConfirmed} />
        }
        actions={
        <div className="flex items-center gap-2.5">
          {statement.runVersion >= 2 && statement.settlementRunId && (
            <Button
              icon={<SwapOutlined />}
              onClick={() => setComparisonModalVisible(true)}
              className="!border-border hover:!border-primary !font-semibold text-xs"
            >
              {t("clearing.compareVersions", { fallback: "So sánh phiên bản trước" })}
            </Button>
          )}

          <PrintReportButton
            fileName={`Bao_cao_${statement.statementNo}`}
            buildDefinition={(meta, tr) =>
              buildStatementReportDoc(
                {
                  statement,
                  evidenceFiles,
                  routeTotals,
                  totalTickets,
                  lines: breakdownLines,
                  progress: data.progress,
                  meta,
                },
                tr
              )
            }
          />

          {isDraft && canConfirm && !runVoided && (
            <>
              <Button
                danger
                icon={<CloseCircleOutlined />}
                onClick={() => setDisputeModalVisible(true)}
                className="!font-semibold text-xs"
              >
                {t("clearing.dispute", { fallback: "Khiếu nại / Từ chối" })}
              </Button>
              <Button
                type="primary"
                icon={<CheckCircleOutlined />}
                onClick={() => setConfirmModalVisible(true)}
                className="!bg-primary hover:!bg-primary-dark !font-semibold text-xs"
              >
                {t("clearing.confirm", { fallback: "Xác nhận sao kê" })}
              </Button>
            </>
          )}
        </div>
        }
      />

      {runVoided && (
        <Alert
          type="warning"
          showIcon
          title={t("clearing.voidedRunBanner", { fallback: "Kỳ đã hủy" })}
          description={t("clearing.voidedRunBannerDesc", {
            fallback: "Kỳ bù trừ chứa sao kê này đã bị hủy. Chỉ xem được, không xác nhận hay khiếu nại được nữa.",
          })}
        />
      )}

      {/* Countdown / Deadline Banner */}
      <StatementCountdown
        deadline={statement.confirmDeadlineAt}
        status={statement.status}
        autoConfirmed={statement.autoConfirmed}
        confirmedAt={statement.confirmedAt}
      />

      {/* Dispute Reason Banner if DISPUTED */}
      {statement.status === "DISPUTED" && (
        <div className="bg-amber-50 border border-amber-300 rounded-xl p-4">
          <div className="text-xs font-bold text-amber-900 mb-1">
            Lý do khiếu nại của đơn vị:
          </div>
          <div className="text-xs text-amber-800 leading-relaxed font-medium">
            {statement.confirmComment || "Không có nội dung chi tiết."}
          </div>
          <div className="text-[11px] text-amber-700 mt-2">
            Thời điểm gửi khiếu nại: {formatDateTime(statement.confirmedAt)}
          </div>
        </div>
      )}

      {/* Current progress of the run, the same for every version of the statement (UNI-78 Q10) */}
      {versionRun && <RunProgressSteps run={versionRun} approvals={versionRun.approvals} />}

      {/* 4 KPI Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3.5">
        <div className="bg-surface rounded-xl border border-emerald-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center flex-shrink-0">
            <DollarCircleOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted truncate">Doanh thu thực nhận</div>
            <div className="text-lg font-black text-primary leading-tight mt-0.5 truncate">
              {formatMoneyVnd(totalNet)}
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">
              Gốc: {formatMoneyVnd(statement.grossRevenueVnd)}
            </div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-sky-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-sky-50 text-sky-600 flex items-center justify-center flex-shrink-0">
            <TagsOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted truncate">
              {t("clearing.statementTotalTickets", { fallback: "Tổng số vé" })}
            </div>
            <div className="text-lg font-black text-text leading-tight mt-0.5 truncate">
              {totalTickets.toLocaleString("vi-VN")}
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">
              {t("clearing.statementTotalTicketsNote", { fallback: "Số vé gốc được thanh quyết toán" })}
            </div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-blue-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-blue-50 text-blue-600 flex items-center justify-center flex-shrink-0">
            <UsergroupAddOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted truncate">Tổng lượt khách lên</div>
            <div className="text-lg font-black text-text leading-tight mt-0.5 truncate">
              {totalBoardings.toLocaleString("vi-VN")} lượt
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">Số lượt ghi nhận tại cửa AFC</div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-purple-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-purple-50 text-purple-600 flex items-center justify-center flex-shrink-0">
            <CompassOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted truncate">Tổng cự ly vận hành</div>
            <div className="text-lg font-black text-text leading-tight mt-0.5 truncate">
              {formatDistanceKm(Math.round(totalDistance * 10) / 10)}
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">Dựa trên chặng thẻ &amp; tuyến</div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-amber-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-amber-50 text-amber-600 flex items-center justify-center flex-shrink-0">
            <SafetyCertificateOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted truncate">Trợ giá &amp; Điều chỉnh</div>
            <div className="text-lg font-black text-text leading-tight mt-0.5 truncate">
              {formatMoneyVnd(statement.subsidyVnd ?? 0)}
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">
              Khấu trừ: {formatMoneyVnd(statement.deductionVnd ?? 0)}
            </div>
          </div>
        </div>
      </div>

      {/* Doanh thu theo loại vé của đơn vị (UNI-99-ui Q10) */}
      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
        <h3 className="text-sm font-bold text-text mb-3">
          {t("clearing.statementRevenueByTicketTitle", { fallback: "Doanh thu theo loại vé" })}
        </h3>
        <OrgRevenueTable statements={[statement]} showTotalRow={false} />
        <div className="mt-4 border-t border-border pt-4">
          <RevenueByKindChart statement={statement} />
        </div>
      </div>

      {/* Doanh thu theo từng tuyến: vành tròn, tuyến nhỏ gộp thành "Tuyến khác" khi hơn 5 tuyến (UNI-99-ui SPECS §1G.5) */}
      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
        <h3 className="text-sm font-bold text-text mb-3">
          {t("clearing.statementRouteTotalsTitle", { fallback: "Doanh thu theo tuyến" })}
        </h3>
        <RouteRevenueChart routeTotals={data.routeTotals ?? []} />
      </div>

      {/* Route Breakdown Table */}
      <StatementRouteBreakdownTable
        routeItems={routeItems}
        orgCode={statement.organizationCode}
        orgName={statement.organizationName}
        lines={breakdownLines}
        runId={statement.settlementRunId}
      />

      {/* Comparison with the previous version of this statement (UNI-78 Q13) */}
      {statement.settlementRunId && statement.runVersion >= 2 && (
        <StatementVersionComparison
          runId={statement.settlementRunId}
          version={statement.runVersion}
          orgCode={statement.organizationCode}
        />
      )}

      {/* Evidence Files Section */}
      <StatementEvidenceSection
        statementId={statementId}
        evidenceFiles={evidenceFiles}
        isDraft={isDraft && !runVoided}
      />

      {/* Confirmation Modal */}
      <ConfirmStatementModal
        visible={confirmModalVisible}
        statementId={statementId}
        statementNo={statement.statementNo}
        amountVnd={totalNet}
        evidenceFiles={evidenceFiles}
        onFilesChanged={() => loadData(false, false)}
        onClose={() => setConfirmModalVisible(false)}
        onSuccess={() => {
          setConfirmModalVisible(false)
          loadData(true)
        }}
      />

      {/* Dispute Modal */}
      <DisputeStatementModal
        visible={disputeModalVisible}
        statementId={statementId}
        statementNo={statement.statementNo}
        evidenceFiles={evidenceFiles}
        onClose={() => setDisputeModalVisible(false)}
        onSuccess={() => {
          setDisputeModalVisible(false)
          loadData(true)
        }}
        onFilesChanged={() => loadData(false, false)}
      />

      {/* Version Comparison Modal (M6) */}
      {statement.settlementRunId && (
        <VersionComparisonModal
          open={comparisonModalVisible}
          onClose={() => setComparisonModalVisible(false)}
          runId={statement.settlementRunId}
          currentVersion={statement.runVersion}
          orgCodeFilter={statement.organizationCode}
          runNo={statement.statementNo}
        />
      )}
    </div>
  )
}

