"use client"

import { useCallback, useEffect, useState } from "react"
import { useRouter } from "next/navigation"
import { Alert, App, Button, Card, Select, Space, Spin, Statistic, Table, Tag, Typography } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import {
  getGuardDataSummary,
  getRetrainSuggestion,
  listGuardModels,
  runGuardScoring,
  runGuardSimulation,
  trainGuardModel,
} from "../../../services/aiGuardService"
import { useAuthStore } from "../../../stores/authStore"
import type { AiGuardModel, GuardDataSummary, GuardMode, GuardRetrainSuggestion } from "../../../types/aiGuard"
import { GuardFlow } from "./GuardFlow"
import { useGuardTraining } from "./useGuardTraining"
import { algorithmName, APPROVER_NAME, parseMetricsCard, percent, stageLabel } from "./guardView"

const STAGE_COLOR: Record<AiGuardModel["status"], string> = { ACTIVE: "green", SHADOW: "blue", RETIRED: "default" }

/**
 * AI Guard as a model registry (the way MLflow and SageMaker list versions): the pipeline in four steps with only the action that is next,
 * the version in service, and every version with its stage. A click on a version opens its own page with the gates and the stage actions.
 * The person who trains is not the person who promotes (UNI-97 SPECS Q13, Q39; QG6). One panel per transport mode: BUS and METRO have their
 * own versions, data, labels and k (UNI-97 SPECS Q57, Q70).
 */
export function GuardPanel({ mode }: { mode: GuardMode }) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const router = useRouter()
  const user = useAuthStore((s) => s.user)
  const permissions = user?.permissions ?? []
  const canTrain = permissions.includes("AI:MODEL_TRAIN")
  const canPromote = permissions.includes("AI:MODEL_PROMOTE")
  const [models, setModels] = useState<AiGuardModel[]>([])
  const [summary, setSummary] = useState<GuardDataSummary | null>(null)
  const [suggestion, setSuggestion] = useState<GuardRetrainSuggestion | null>(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [algorithm, setAlgorithm] = useState<AiGuardModel["algorithm"]>("ISOLATION_FOREST")
  const training = useGuardTraining()

  const reload = useCallback(async () => {
    try {
      const [list, data, hint] = await Promise.all([listGuardModels(mode), getGuardDataSummary(mode), getRetrainSuggestion(mode).catch(() => null)])
      setModels(list)
      setSummary(data)
      setSuggestion(hint)
      setError(null)
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("guard.loadError", { fallback: "Không tải được dữ liệu AI Guard." }))
    } finally {
      setLoading(false)
    }
  }, [t, mode])

  useEffect(() => {
    void reload()
  }, [reload])

  const act = async (work: () => Promise<unknown>, done: string) => {
    setBusy(true)
    try {
      await work()
      message.success(done)
      await reload()
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("guard.actionFailed", { fallback: "Thao tác không thành công." }))
    } finally {
      setBusy(false)
    }
  }

  // While Train runs, follows the real progress of the AI service stage by stage (see useGuardTraining).
  const withProgress = (work: () => Promise<unknown>, done: string) => act(() => training.run(work), done)

  const active = models.find((m) => m.status === "ACTIVE") ?? null
  const shadow = models.find((m) => m.status === "SHADOW") ?? null
  const hasData = summary !== null && summary.simulatedNormal + summary.simulatedFraud > 0
  const hasModel = models.length > 0
  const current = !hasData ? 0 : !hasModel ? 1 : !active ? 2 : 3
  const activeMetrics = active ? parseMetricsCard(active).metrics : undefined
  const openVersion = (modelId: number) => router.push(`/ai-models/guard/${modelId}`)

  const noPermission = <Typography.Text type="secondary">{t("guard.noPermission", { fallback: "Cần vai trò phù hợp." })}</Typography.Text>

  const steps = [
    {
      title: t("guard.step.data", { fallback: "1. Dữ liệu" }),
      content: hasData && summary ? (
        <Typography.Text>{`${summary.simulatedNormal} thẻ bình thường, ${summary.simulatedFraud} thẻ gian lận (mô phỏng)`}</Typography.Text>
      ) : canTrain ? (
        <Button loading={busy} onClick={() => void act(async () => { await runGuardSimulation() }, t("guard.simulationDone", { fallback: "Đã tạo dữ liệu mô phỏng." }))}>
          {t("guard.simulate", { fallback: "Tạo dữ liệu mô phỏng" })}
        </Button>
      ) : noPermission,
    },
    {
      title: t("guard.step.train", { fallback: "2. Huấn luyện" }),
      content: !hasData ? null : canTrain ? (
        <Space wrap>
          <Select<AiGuardModel["algorithm"]>
            value={algorithm}
            onChange={setAlgorithm}
            className="min-w-64"
            options={[
              { value: "ISOLATION_FOREST", label: algorithmName("ISOLATION_FOREST") },
              { value: "RANDOM_FOREST", label: algorithmName("RANDOM_FOREST") },
            ]}
          />
          <Typography.Text type="secondary">
            {algorithm === "ISOLATION_FOREST" ? t("guard.noLabel", { fallback: "không cần nhãn" }) : t("guard.needLabel", { fallback: "học từ nhãn" })}
          </Typography.Text>
          <Button type={hasModel ? "default" : "primary"} loading={busy} onClick={() => void withProgress(() => trainGuardModel(mode, algorithm), t("guard.trained", { fallback: "Đã huấn luyện. Phiên bản mới đang chạy song song." }))}>
            {t("guard.train", { fallback: "Huấn luyện" })}
          </Button>
        </Space>
      ) : noPermission,
    },
    {
      title: t("guard.step.approve", { fallback: "3. Duyệt và thăng cấp" }),
      content: !hasModel ? null : active ? (
        <Typography.Text>{`${active.modelVersion} ${t("guard.running", { fallback: "đang chạy" })}`}</Typography.Text>
      ) : shadow && canPromote ? (
        <Button type="primary" onClick={() => openVersion(shadow.modelId)}>
          {t("guard.reviewShadow", { fallback: "Xem điều kiện và thăng cấp" })} {shadow.modelVersion}
        </Button>
      ) : (
        <Typography.Text type="secondary">{t("guard.waitApprover", { fallback: `Chờ ${APPROVER_NAME}.` })}</Typography.Text>
      ),
    },
    {
      title: t("guard.step.score", { fallback: "4. Chấm điểm" }),
      content: !active ? null : canTrain ? (
        <Button type="primary" loading={busy} onClick={() => void act(async () => { const parts = await runGuardScoring(); message.info(parts.map((r) => `${r.part}: ${r.scoredCards} thẻ, ${r.alertsRaised} cảnh báo`).join(" · ")) }, t("guard.scoringDone", { fallback: "Đã chấm điểm." }))}>
          {t("guard.scoreNow", { fallback: "Chấm điểm ngay" })}
        </Button>
      ) : noPermission,
    },
  ]

  return (
    <Spin spinning={loading}>
      <Space orientation="vertical" size="middle" className="w-full">
        {error ? <Alert type="error" showIcon title={error} /> : null}

        <GuardFlow
          current={!hasData ? 0 : !hasModel ? 2 : !active ? 5 : 6}
          counts={models.length > 0 ? parseMetricsCard(models[0]).counts : undefined}
          progress={training.progress}
        />

        <Card className="border-border shadow-card" title={t("guard.next", { fallback: "Việc tiếp theo" })}>
          <Space orientation="vertical" size="small">
            <Typography.Text strong>{steps[current].title}</Typography.Text>
            {steps[current].content}
            {suggestion?.suggested && canTrain ? (
              <Alert type="info" showIcon title={t("guard.retrainSuggested", { fallback: "Đủ nhãn mới, nên huấn luyện lại." })} description={`${suggestion.newLabels} / ${suggestion.minNewLabels}`} />
            ) : null}
          </Space>
        </Card>

        {active ? (
          <Card className="border-border shadow-card" title={`${t("guard.inService", { fallback: "Đang chạy" })}: ${active.modelVersion}`}>
            <Space size="large" wrap>
              <Statistic title="Recall" value={percent(activeMetrics?.recall)} />
              <Statistic title={`Precision@${activeMetrics?.k ?? "k"}`} value={percent(activeMetrics?.precisionAtK)} />
              <Statistic title="F2" value={percent(activeMetrics?.f2)} />
              <Statistic title={t("guard.algorithm", { fallback: "Thuật toán" })} value={algorithmName(active.algorithm)} styles={{ content: { fontSize: 16 } }} />
            </Space>
          </Card>
        ) : null}

        {hasModel ? (
          <Card className="border-border shadow-card" title={t("guard.versions", { fallback: "Các phiên bản" })}>
            <Table<AiGuardModel>
              rowKey="modelId"
              dataSource={models}
              pagination={false}
              size="middle"
              onRow={(row) => ({ onClick: () => openVersion(row.modelId), style: { cursor: "pointer" } })}
              columns={[
                { title: t("guard.version", { fallback: "Phiên bản" }), dataIndex: "modelVersion" },
                { title: t("guard.stage", { fallback: "Giai đoạn" }), dataIndex: "status", render: (v: AiGuardModel["status"]) => <Tag color={STAGE_COLOR[v]}>{stageLabel(v)}</Tag> },
                { title: t("guard.algorithm", { fallback: "Thuật toán" }), dataIndex: "algorithm", render: (v: AiGuardModel["algorithm"]) => algorithmName(v) },
                { title: "Recall", render: (_: unknown, row: AiGuardModel) => percent(parseMetricsCard(row).metrics?.recall), align: "right" },
                { title: "Precision@k", render: (_: unknown, row: AiGuardModel) => percent(parseMetricsCard(row).metrics?.precisionAtK), align: "right" },
                { title: t("fraud.createdAt", { fallback: "Thời điểm" }), dataIndex: "createdAt", render: (v: string) => new Date(v).toLocaleString("vi-VN") },
              ]}
            />
            <Typography.Paragraph type="secondary" className="mt-3 mb-0">
              {t("guard.limit", { fallback: "Số liệu đo trên dữ liệu mô phỏng, chưa phản ánh hiệu quả thực tế." })}
            </Typography.Paragraph>
          </Card>
        ) : null}
      </Space>

    </Spin>
  )
}
