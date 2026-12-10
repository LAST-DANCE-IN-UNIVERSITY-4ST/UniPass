"use client"

import { useCallback, useEffect, useState, type ReactNode } from "react"
import Link from "next/link"
import { useParams, useRouter } from "next/navigation"
import { ArrowLeftOutlined, CheckCircleFilled, CloseCircleFilled, ClockCircleFilled, ExperimentOutlined } from "@ant-design/icons"
import { Alert, App, Button, Popconfirm, Space, Spin, Table, Tabs, Tag, Typography } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getGuardGates, getGuardModel, promoteGuardModel, retrainGuardModel, rollbackGuardModel } from "../../../services/aiGuardService"
import { useAuthStore } from "../../../stores/authStore"
import type { AiGuardModel, GuardGateCheck } from "../../../types/aiGuard"
import { FEATURE_LABELS } from "../../fraud/lib/fraudView"
import { TrainProgressCard } from "./TrainProgressCard"
import { useGuardTraining } from "./useGuardTraining"
import { algorithmName, APPROVER_NAME, parseMetricsCard, percent, stageLabel, TRAINER_NAME, trainTypeLabel } from "./guardView"

const RULE_NAMES: Record<string, string> = { speedRule: "Luật tốc độ", shortGapRule: "Luật khoảng cách giữa hai lượt quẹt" }
const HYPER_NAMES: Record<string, string> = {
  nEstimators: "Số cây",
  maxSamples: "Số mẫu mỗi cây",
  classWeight: "Trọng số lớp",
  minSamplesLeaf: "Số mẫu tối thiểu ở lá",
}
const SECTION = "rounded-xl border border-border bg-surface p-4 shadow-sm"
const HEADING = "mb-3 text-sm font-semibold text-text"

function formatTime(value: string | null | undefined): string {
  return value ? new Date(value).toLocaleString("vi-VN") : "—"
}

function Tile({ label, children, wide = false }: { label: string; children: ReactNode; wide?: boolean }) {
  return (
    <div className={`rounded-xl border border-border bg-surface p-3 shadow-xs ${wide ? "sm:col-span-2" : ""}`}>
      <div className="text-xs text-text-muted">{label}</div>
      <div className="mt-0.5 break-words text-sm font-semibold text-text">{children}</div>
    </div>
  )
}

/**
 * The page of one model version, in the way of a model registry version page (SageMaker Model Registry, MLflow, Vertex AI Model Registry):
 * overview, performance, data and features, promotion gates, history, with the few actions that apply to its stage.
 * UNI-97 SPECS Q9, Q13, Q39; docs/specs/tuan-anh/uni-97-huong-dan-tong-hop.md §6.
 */
export function GuardVersionScreen() {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const router = useRouter()
  const params = useParams()
  const modelId = Number(Array.isArray(params?.modelId) ? params.modelId[0] : params?.modelId)
  const user = useAuthStore((s) => s.user)
  const permissions = user?.permissions ?? []
  const canTrain = permissions.includes("AI:MODEL_TRAIN")
  const canPromote = permissions.includes("AI:MODEL_PROMOTE")
  const [model, setModel] = useState<AiGuardModel | null>(null)
  const [gates, setGates] = useState<GuardGateCheck[]>([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const training = useGuardTraining()

  const load = useCallback(async () => {
    try {
      const data = await getGuardModel(modelId)
      setModel(data)
      setGates(data.status === "SHADOW" ? await getGuardGates(modelId).catch(() => []) : [])
      setError(null)
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("guard.loadError", { fallback: "Không tải được dữ liệu AI Guard." }))
    } finally {
      setLoading(false)
    }
  }, [modelId, t])

  useEffect(() => {
    void load()
  }, [load])

  const act = async (work: () => Promise<unknown>, done: string) => {
    setBusy(true)
    try {
      await work()
      message.success(done)
      await load()
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("guard.actionFailed", { fallback: "Thao tác không thành công." }))
    } finally {
      setBusy(false)
    }
  }

  // Retrain from this version, following the real progress of the AI service; then opens the new version.
  const retrain = async () => {
    setBusy(true)
    try {
      const created = await training.run(() => retrainGuardModel(modelId))
      message.success(t("guard.retrained", { fallback: "Đã huấn luyện lại." }))
      router.push(`/ai-models/guard/${created.modelId}`)
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : t("guard.actionFailed", { fallback: "Thao tác không thành công." }))
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <div className="flex min-h-[50vh] items-center justify-center"><Spin size="large" /></div>
  if (!model) return <Alert type="error" showIcon title={error ?? t("guard.loadError", { fallback: "Không tải được dữ liệu AI Guard." })} />

  const card = parseMetricsCard(model)
  const m = card.metrics ?? {}
  const counts = card.counts
  const importance = Object.entries(card.importance ?? {}).sort((a, b) => b[1] - a[1])
  const maxImportance = importance.length > 0 ? Math.max(...importance.map(([, v]) => v), 0.0001) : 1
  const rules = Object.entries(card.baselines ?? {})
  const folds = card.crossValidationAveragePrecision ?? []
  const who = (id: string | null, role: string) => (id === null ? "—" : id === user?.userAccountId ? `${role} (${t("guard.you", { fallback: "bạn" })})` : role)
  const tone = model.status === "ACTIVE" ? "from-primary-soft to-info-soft border-primary-border" : model.status === "SHADOW" ? "from-warning-soft to-info-soft border-warning-soft" : "from-surface-muted to-surface border-border"
  const kpis = [
    { label: "Recall", value: percent(m.recall), box: "bg-primary-soft text-primary-dark", border: "border-primary-border" },
    { label: `Precision@${m.k ?? "k"}`, value: percent(m.precisionAtK), box: "bg-info-soft text-info", border: "border-info-soft" },
    { label: "F2", value: percent(m.f2), box: "bg-warning-soft text-warning", border: "border-warning-soft" },
    { label: "PR-AUC", value: percent(m.prAuc), box: "bg-success-soft text-success", border: "border-success-soft" },
  ]
  const cell = (label: string, value: number | undefined, color: string) => (
    <div className={`rounded-lg p-3 text-center ${color}`}>
      <div className="text-xs">{label}</div>
      <div className="text-2xl font-bold">{value ?? "—"}</div>
    </div>
  )
  const events = [
    { at: model.createdAt, title: `${trainTypeLabel(model.trainType)} → ${stageLabel("SHADOW")}`, by: who(model.trainedBy, TRAINER_NAME) },
    ...(model.approvedAt ? [{ at: model.approvedAt, title: t("guard.event.approved", { fallback: "Được duyệt và thăng cấp" }), by: who(model.approvedBy, APPROVER_NAME) }] : []),
    ...(model.activatedAt ? [{ at: model.activatedAt, title: `→ ${stageLabel("ACTIVE")}`, by: "" }] : []),
    ...(model.retiredAt ? [{ at: model.retiredAt, title: `→ ${stageLabel("RETIRED")}`, by: "" }] : []),
  ].sort((a, b) => new Date(a.at).getTime() - new Date(b.at).getTime())

  const overview = (
    <div className="space-y-4">
      <div>
        <div className="mb-2 text-xs text-text-muted">{t("guard.testMetrics", { fallback: "Kết quả trên tập test (chưa dùng để chọn ngưỡng)" })}</div>
        <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
          {kpis.map((k) => (
            <div key={k.label} className={`flex items-center gap-3 rounded-xl border bg-surface p-3.5 shadow-sm ${k.border}`}>
              <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-lg text-[11px] font-bold ${k.box}`}>{k.label.slice(0, 2)}</div>
              <div className="min-w-0">
                <div className="text-lg font-bold leading-tight text-text">{k.value}</div>
                <div className="truncate text-xs text-text-muted">{k.label}</div>
              </div>
            </div>
          ))}
        </div>
      </div>
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Tile label={t("guard.version", { fallback: "Phiên bản" })}>{model.modelVersion}</Tile>
        <Tile label={t("guard.stage", { fallback: "Giai đoạn" })}>{stageLabel(model.status)}</Tile>
        <Tile label={t("guard.algorithm", { fallback: "Thuật toán" })}>{algorithmName(model.algorithm)}</Tile>
        <Tile label={t("guard.scoreType", { fallback: "Loại điểm" })}>
          {model.scoreType === "PERCENTILE" ? t("guard.percentile", { fallback: "Thứ hạng so với thẻ tham chiếu" }) : t("guard.probability", { fallback: "Điểm model, chưa hiệu chuẩn" })}
        </Tile>
        <Tile label={t("guard.trainType", { fallback: "Loại" })}>
          {trainTypeLabel(model.trainType)}
          {model.parentModelId ? <> {t("guard.from", { fallback: "từ" })} <Link href={`/ai-models/guard/${model.parentModelId}`} className="text-primary">#{model.parentModelId}</Link></> : null}
        </Tile>
        <Tile label={t("guard.createdAt", { fallback: "Thời điểm tạo" })}>{formatTime(model.createdAt)}</Tile>
        <Tile label={t("guard.trainedBy", { fallback: "Người huấn luyện" })}>{who(model.trainedBy, TRAINER_NAME)}</Tile>
        <Tile label={t("guard.approvedBy", { fallback: "Người duyệt" })}>{who(model.approvedBy, APPROVER_NAME)}</Tile>
        <Tile label={t("guard.fileHash", { fallback: "Mã kiểm tra tệp (SHA-256)" })} wide>
          <Typography.Text code copyable={{ text: model.artifactSha256 ?? "" }} className="break-all">{model.artifactSha256 ?? "—"}</Typography.Text>
        </Tile>
      </div>
    </div>
  )

  const performance = (
    <div className="space-y-4">
      <div className={SECTION}>
        <div className={HEADING}>{t("guard.confusionTitle", { fallback: "Kết quả trên từng thẻ của tập test" })}</div>
        <div className="grid grid-cols-2 gap-3">
          {cell(t("guard.confusion.tp", { fallback: "Phát hiện đúng" }), m.tp, "bg-primary-soft text-primary-dark")}
          {cell(t("guard.confusion.fn", { fallback: "Bỏ sót" }), m.fn, "bg-danger-soft text-danger")}
          {cell(t("guard.confusion.fp", { fallback: "Báo nhầm" }), m.fp, "bg-warning-soft text-warning")}
          {cell(t("guard.confusion.tn", { fallback: "Bình thường, không báo" }), m.tn, "bg-surface-muted text-text-muted")}
        </div>
        <div className="mt-2 text-xs text-text-muted">{t("guard.confusion.note", { fallback: "Gian lận mà báo là phát hiện đúng (TP); bình thường mà báo là báo nhầm (FP); gian lận mà không báo là bỏ sót (FN)." })}</div>
      </div>
      <div className={SECTION}>
        <div className={HEADING}>{t("guard.metricsTitle", { fallback: "Chỉ số trên tập test" })}</div>
        <Table
          size="small"
          pagination={false}
          rowKey="name"
          dataSource={[
            { name: "Precision", value: percent(m.precision) },
            { name: "Recall", value: percent(m.recall) },
            { name: "F1", value: percent(m.f1) },
            { name: "F2", value: percent(m.f2) },
            { name: "PR-AUC", value: percent(m.prAuc) },
            { name: `Precision@${m.k ?? "k"}`, value: percent(m.precisionAtK) },
            { name: t("guard.threshold", { fallback: "Ngưỡng đánh giá" }), value: m.tauStar !== undefined ? `${m.tauStar.toFixed(4)}${m.thresholdSource === "VALIDATION" ? ` (${t("guard.thresholdFromValidation", { fallback: "chọn trên tập validation" })})` : ""}` : "—" },
          ]}
          columns={[
            { title: t("guard.metric", { fallback: "Chỉ số" }), dataIndex: "name" },
            { title: t("guard.value", { fallback: "Giá trị" }), dataIndex: "value", align: "right" },
          ]}
        />
      </div>
      {rules.length > 0 ? (
        <div className={SECTION}>
          <div className={HEADING}>{t("guard.vsRules", { fallback: "So với luật đơn giản (cùng tập test)" })}</div>
          <Table
            size="small"
            pagination={false}
            rowKey="name"
            dataSource={[
              { name: "Model", precision: m.precision, recall: m.recall, f2: m.f2 },
              ...rules.map(([key, value]) => ({ name: RULE_NAMES[key] ?? key, precision: value.precision, recall: value.recall, f2: value.f2 })),
            ]}
            columns={[
              { title: "", dataIndex: "name" },
              { title: "Precision", dataIndex: "precision", align: "right", render: (v: number | undefined) => percent(v) },
              { title: "Recall", dataIndex: "recall", align: "right", render: (v: number | undefined) => percent(v) },
              { title: "F2", dataIndex: "f2", align: "right", render: (v: number | undefined) => percent(v) },
            ]}
          />
          {card.metricsVsParent ? (
            <div className="mt-3 rounded-lg bg-info-soft p-3 text-sm text-text">
              {t("guard.vsParent", { fallback: "So với phiên bản cha trên cùng tập test" })}: Recall {percent(card.metricsVsParent.recall)} → {percent(m.recall)} · F2 {percent(card.metricsVsParent.f2)} → {percent(m.f2)}
            </div>
          ) : null}
        </div>
      ) : null}
      {folds.length > 0 ? (
        <div className={SECTION}>
          <div className={HEADING}>{t("guard.cvTitle", { fallback: "Kiểm chéo 5 phần trên tập train (độ ổn định)" })}</div>
          <div className="grid grid-cols-5 gap-2 text-center">
            {folds.map((v, i) => (
              <div key={i} className="rounded-lg bg-surface-muted p-2">
                <div className="text-xs text-text-muted">{t("guard.fold", { fallback: "Phần" })} {i + 1}</div>
                <div className="text-sm font-bold text-text">{percent(v)}</div>
              </div>
            ))}
          </div>
          <div className="mt-2 text-xs text-text-muted">{t("guard.cvNote", { fallback: "Chỉ số là Average Precision của từng phần; chỉ để xem độ ổn định, không dùng để chọn ngưỡng." })}</div>
        </div>
      ) : null}
    </div>
  )

  const data = (
    <div className="space-y-4">
      {counts ? (
        <div className={SECTION}>
          <div className={HEADING}>{t("guard.split", { fallback: "Chia dữ liệu (theo thẻ)" })}</div>
          <div className="grid grid-cols-3 gap-3 text-center">
            {[["Train", counts.nTrain, counts.nFraudTrain], ["Validation", counts.nValidation, counts.nFraudValidation], ["Test", counts.nTest, counts.nFraudTest]].map(([name, n, f]) => (
              <div key={String(name)} className="rounded-lg bg-surface-muted p-3">
                <div className="text-xs text-text-muted">{name}</div>
                <div className="text-xl font-bold text-text">{n ?? "—"}</div>
                <div className="text-xs text-text-muted">{f ?? 0} gian lận</div>
              </div>
            ))}
          </div>
        </div>
      ) : null}
      <div className={SECTION}>
        <div className={HEADING}>{t("guard.training", { fallback: "Cấu hình huấn luyện" })}</div>
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <Tile label="Seed">{card.seed ?? "—"}</Tile>
          <Tile label={t("guard.trainedAt", { fallback: "Thời điểm huấn luyện" })}>{formatTime(card.trainedAt)}</Tile>
          {counts?.nReference !== undefined ? <Tile label={t("guard.reference", { fallback: "Số thẻ tham chiếu" })}>{counts.nReference}</Tile> : null}
          {Object.entries(card.hyperparameters ?? {}).map(([key, value]) => <Tile key={key} label={HYPER_NAMES[key] ?? key}>{String(value)}</Tile>)}
        </div>
      </div>
      {card.featureOrder && card.featureOrder.length > 0 ? (
        <div className={SECTION}>
          <div className={HEADING}>{t("guard.features", { fallback: "Các đặc trưng đầu vào" })} ({card.featureOrder.length})</div>
          <ol className="m-0 space-y-1 pl-5 text-sm text-text">
            {card.featureOrder.map((name) => <li key={name}>{FEATURE_LABELS[name] ?? name}</li>)}
          </ol>
        </div>
      ) : null}
      {importance.length > 0 ? (
        <div className={SECTION}>
          <div className={HEADING}>{t("guard.importance", { fallback: "Đặc trưng nào ảnh hưởng nhiều nhất" })}</div>
          <div className="space-y-2">
            {importance.map(([name, value]) => (
              <div key={name}>
                <div className="flex justify-between text-xs text-text"><span>{FEATURE_LABELS[name] ?? name}</span><span className="text-text-muted">{value.toFixed(3)}</span></div>
                <div className="mt-1 h-2 overflow-hidden rounded-full bg-surface-muted"><div className="h-full rounded-full bg-primary" style={{ width: `${Math.round((value / maxImportance) * 100)}%` }} /></div>
              </div>
            ))}
          </div>
          <div className="mt-2 text-xs text-text-muted">{t("guard.importanceNote", { fallback: "Đo trên dữ liệu mô phỏng." })}</div>
        </div>
      ) : null}
    </div>
  )

  const gateTab = model.status === "SHADOW" ? (
    <ul className="m-0 list-none space-y-2 p-0">
      {gates.map((g) => (
        <li key={g.code} className={`flex items-start gap-3 rounded-lg border p-3 ${g.passed ? "border-primary-border bg-primary-soft" : "border-danger-soft bg-danger-soft"}`}>
          {g.passed ? <CheckCircleFilled className="mt-0.5 text-primary" /> : <CloseCircleFilled className="mt-0.5 text-danger" />}
          <div className="min-w-0 flex-1">
            <div className="text-sm font-semibold text-text">{g.title}</div>
            <div className="text-xs text-text-muted">{t("guard.found", { fallback: "Hiện có" })}: {g.actual} · {t("guard.required", { fallback: "Yêu cầu" })}: {g.required}</div>
          </div>
          <span className={`text-xs font-semibold ${g.passed ? "text-primary-dark" : "text-danger"}`}>{g.passed ? t("guard.pass", { fallback: "Đạt" }) : t("guard.notYet", { fallback: "Chưa đạt" })}</span>
        </li>
      ))}
    </ul>
  ) : (
    <Alert type="info" showIcon title={t("guard.gatesOnlyShadow", { fallback: "Điều kiện thăng cấp chỉ áp dụng cho phiên bản đang chạy song song." })} />
  )

  const history = (
    <ol className="m-0 list-none space-y-3 p-0">
      {events.map((e, i) => (
        <li key={i} className="flex items-start gap-3">
          <ClockCircleFilled className="mt-1 text-primary" />
          <div>
            <div className="text-sm font-semibold text-text">{e.title}</div>
            <div className="text-xs text-text-muted">{formatTime(e.at)}{e.by ? ` · ${e.by}` : ""}</div>
          </div>
        </li>
      ))}
    </ol>
  )

  return (
    <div className="space-y-4">
      <PageHero
        icon={ExperimentOutlined}
        breadcrumbTitle={model.modelVersion}
        title={`${t("guard.versionDetail", { fallback: "Chi tiết phiên bản" })} ${model.modelVersion}`}
        subtitle={`${algorithmName(model.algorithm)} · ${trainTypeLabel(model.trainType)}`}
        actions={<Link href="/ai-models"><Button size="small" icon={<ArrowLeftOutlined />}>{t("guard.backToList", { fallback: "Danh sách phiên bản" })}</Button></Link>}
      />
      {error ? <Alert type="error" showIcon title={error} /> : null}

      <div className={`rounded-xl border-2 bg-gradient-to-r p-4 ${tone}`}>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <Tag color={model.status === "ACTIVE" ? "green" : model.status === "SHADOW" ? "gold" : "default"} className="m-0 px-3 py-1 text-sm">{stageLabel(model.status)}</Tag>
            <span className="text-sm text-text-muted">{t("guard.limit", { fallback: "Số liệu đo trên dữ liệu mô phỏng, chưa phản ánh hiệu quả thực tế." })}</span>
          </div>
          <Space wrap>
            {canPromote && model.status === "SHADOW" ? (
              <Popconfirm title={t("guard.promoteConfirm", { fallback: "Thăng cấp phiên bản này?" })} onConfirm={() => void act(() => promoteGuardModel(model.modelId), t("guard.promoted", { fallback: "Đã thăng cấp." }))}>
                <Button type="primary" loading={busy}>{t("guard.promote", { fallback: "Thăng cấp" })}</Button>
              </Popconfirm>
            ) : null}
            {canPromote && model.status === "RETIRED" ? (
              <Popconfirm title={t("guard.rollbackConfirm", { fallback: "Quay về phiên bản này?" })} onConfirm={() => void act(() => rollbackGuardModel(model.modelId), t("guard.rolledBack", { fallback: "Đã quay lại." }))}>
                <Button loading={busy}>{t("guard.rollback", { fallback: "Quay lại phiên bản này" })}</Button>
              </Popconfirm>
            ) : null}
            {canTrain ? <Button loading={busy} onClick={() => void retrain()}>{t("guard.retrain", { fallback: "Huấn luyện lại từ phiên bản này" })}</Button> : null}
          </Space>
        </div>
        {training.progress ? <div className="mt-3"><TrainProgressCard progress={training.progress} /></div> : null}
      </div>

      <div className="rounded-xl border border-border bg-surface p-4 shadow-sm">
        <Tabs
          items={[
            { key: "overview", label: t("guard.tab.overview", { fallback: "Tổng quan" }), children: overview },
            { key: "performance", label: t("guard.tab.performance", { fallback: "Hiệu năng" }), children: performance },
            { key: "data", label: t("guard.tab.data", { fallback: "Dữ liệu và đặc trưng" }), children: data },
            { key: "gates", label: t("guard.tab.gates", { fallback: "Điều kiện thăng cấp" }), children: gateTab },
            { key: "history", label: t("guard.tab.history", { fallback: "Lịch sử" }), children: history },
          ]}
        />
      </div>
    </div>
  )
}
