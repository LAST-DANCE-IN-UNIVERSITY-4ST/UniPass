"use client"

import { useMemo, useState } from "react"
import Link from "next/link"
import { CheckCircleOutlined, DeleteOutlined, EditOutlined, EyeOutlined } from "@ant-design/icons"
import { App, Button, Card, Popconfirm, Progress, Select, Table, Tag, Tooltip } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { activateVersion, deleteVersion } from "../../../services/aiModelService"
import type { JourneyModelCard } from "../../../types/aiModel"
import { EMPTY_VERSION_FILTER, filterVersions, type VersionFilter } from "../lib/filters"
import { algorithmName, formatDateTime } from "../lib/labels"
import { outOf100 } from "../lib/modelView"
import { EditVersionModal } from "./EditVersionModal"
import { ListFilterBar } from "./ListFilterBar"

type VersionsTabProps = {
  versions: JourneyModelCard[]
  canManage: boolean
  onChanged: () => void
}

/**
 * "Phiên bản": every trained version in one table. Each row has icon actions with a tooltip: view the detail, edit the name and
 * note, delete, and put in service (a version in service cannot be deleted). UNI-91 SPECS 1.41, 1.44 to 1.46, Q47.
 */
export function VersionsTab({ versions, canManage, onChanged }: VersionsTabProps) {
  const { t } = useTranslation()
  const { message } = App.useApp()
  const [busyId, setBusyId] = useState<string | null>(null)
  const [editing, setEditing] = useState<JourneyModelCard | null>(null)
  const [filter, setFilter] = useState<VersionFilter>(EMPTY_VERSION_FILTER)
  const shown = useMemo(() => filterVersions(versions, filter), [versions, filter])
  const datasetOptions = useMemo(() => {
    const seen = new Map<string, string>()
    versions.forEach((v) => {
      if (v.datasetId && v.datasetName) seen.set(v.datasetId, v.datasetName)
    })
    return Array.from(seen, ([value, label]) => ({ value, label }))
  }, [versions])
  const filtered = filter.text !== "" || filter.status !== "" || filter.datasetId !== "" || filter.from !== "" || filter.to !== ""

  const run = async (card: JourneyModelCard, action: () => Promise<unknown>, done: string, failed: string) => {
    setBusyId(card.versionId)
    try {
      await action()
      message.success(done)
      onChanged()
    } catch (err) {
      message.error(err instanceof ApiError && err.message ? err.message : failed)
    } finally {
      setBusyId(null)
    }
  }

  const view = t("aiModels.action.view", { fallback: "Xem chi tiết" })
  const edit = t("aiModels.action.edit", { fallback: "Sửa" })
  const remove = t("aiModels.action.delete", { fallback: "Xóa" })
  const activate = t("aiModels.action.activate", { fallback: "Đưa vào phục vụ" })

  return (
    <Card className="border-border shadow-card" title={t("aiModels.versionsTitle", { fallback: "Các phiên bản" })}>
      <ListFilterBar
        text={filter.text}
        onText={(text) => setFilter({ ...filter, text })}
        searchPlaceholder={t("aiModels.filterVersionSearch", { fallback: "Tìm theo tên, mã hoặc tập dữ liệu" })}
        from={filter.from}
        to={filter.to}
        onRange={(from, to) => setFilter({ ...filter, from, to })}
        rangeLabel={t("aiModels.trainedAtCol", { fallback: "Ngày huấn luyện" })}
        shown={shown.length}
        total={versions.length}
        filtered={filtered}
        onClear={() => setFilter(EMPTY_VERSION_FILTER)}
      >
        <Select
          value={filter.status}
          onChange={(status) => setFilter({ ...filter, status })}
          aria-label={t("aiModels.statusCol", { fallback: "Trạng thái" })}
          className="w-40"
          options={[
            { value: "", label: t("aiModels.filterAllStatus", { fallback: "Mọi trạng thái" }) },
            { value: "ACTIVE", label: t("aiModels.active", { fallback: "Đang phục vụ" }) },
            { value: "INACTIVE", label: t("aiModels.notActive", { fallback: "Chưa phục vụ" }) },
          ]}
        />
        <Select
          value={filter.datasetId}
          onChange={(datasetId) => setFilter({ ...filter, datasetId })}
          aria-label={t("aiModels.datasetCol", { fallback: "Dữ liệu" })}
          className="w-48"
          options={[{ value: "", label: t("aiModels.filterAllDatasets", { fallback: "Mọi tập dữ liệu" }) }, ...datasetOptions]}
        />
      </ListFilterBar>
      <Table<JourneyModelCard>
        size="middle"
        rowKey="versionId"
        pagination={false}
        scroll={{ x: true }}
        dataSource={shown}
        locale={{ emptyText: filtered ? t("aiModels.filterNoMatch", { fallback: "Không có mục nào khớp bộ lọc." }) : t("aiModels.versionsEmpty", { fallback: "Chưa có phiên bản nào." }) }}
        columns={[
          {
            title: t("aiModels.version", { fallback: "Phiên bản" }),
            render: (_: unknown, card) => (
              <span className="flex flex-col">
                <span className="flex items-center gap-2 font-semibold">
                  {card.label || card.modelVersion}
                  {card.builtIn ? <Tag className="m-0">{t("aiModels.builtIn", { fallback: "Gốc" })}</Tag> : null}
                </span>
                <span className="text-xs text-text-muted">{card.modelVersion} · {algorithmName(t)}</span>
              </span>
            ),
          },
          {
            title: t("aiModels.datasetCol", { fallback: "Dữ liệu" }),
            render: (_: unknown, card) => (
              <span className="flex flex-col">
                <span>{card.datasetName ?? t("aiModels.datasetDeletedLabel", { fallback: "(tập đã xóa)" })}</span>
                <span className="text-xs text-text-muted">{formatDateTime(card.trainedAt)}</span>
              </span>
            ),
          },
          {
            title: t("aiModels.accuracyCol", { fallback: "AI chọn đúng" }),
            width: 180,
            render: (_: unknown, card) => (
              <span className="flex items-center gap-2">
                <Progress percent={outOf100(card.metrics.learnedModel.top1)} showInfo={false} size="small" className="m-0 w-24" />
                <span className="tabular-nums">{t("aiModels.outOf", { fallback: "{{n}}%", n: outOf100(card.metrics.learnedModel.top1) })}</span>
              </span>
            ),
          },
          {
            title: t("aiModels.statusCol", { fallback: "Trạng thái" }),
            render: (_: unknown, card) =>
              card.active ? <Tag color="success">{t("aiModels.active", { fallback: "Đang phục vụ" })}</Tag> : <Tag>{t("aiModels.notActive", { fallback: "Chưa phục vụ" })}</Tag>,
          },
          {
            title: "",
            width: 170,
            render: (_: unknown, card) => (
              <span className="flex items-center gap-1">
                <Tooltip title={view}>
                  <Link href={`/ai-models/versions/${encodeURIComponent(card.versionId)}`} aria-label={view}>
                    <Button type="text" shape="circle" tabIndex={-1} icon={<EyeOutlined />} />
                  </Link>
                </Tooltip>
                {canManage ? (
                  <>
                    {card.builtIn ? null : (
                      <Tooltip title={edit}>
                        <Button type="text" shape="circle" aria-label={edit} icon={<EditOutlined />} onClick={() => setEditing(card)} />
                      </Tooltip>
                    )}
                    {card.active ? (
                      <Tooltip title={t("aiModels.action.deleteBlocked", { fallback: "Không xóa được phiên bản đang phục vụ" })}>
                        <span>
                          <Button type="text" shape="circle" danger disabled aria-label={remove} icon={<DeleteOutlined />} />
                        </span>
                      </Tooltip>
                    ) : (
                      <>
                        {card.builtIn ? null : (
                        <Popconfirm
                          title={t("aiModels.deleteConfirmTitle", { fallback: "Xóa {{v}}?", v: card.modelVersion })}
                          description={t("aiModels.deleteConfirmBody", { fallback: "Không thể hoàn tác." })}
                          okText={remove}
                          okButtonProps={{ danger: true }}
                          cancelText={t("common.cancel", { fallback: "Hủy" })}
                          onConfirm={() =>
                            run(card, () => deleteVersion(card.versionId), t("aiModels.deleted", { fallback: "Đã xóa {{v}}.", v: card.modelVersion }), t("aiModels.deleteError", { fallback: "Không xóa được." }))
                          }
                        >
                          <Tooltip title={remove}>
                            <Button type="text" shape="circle" danger aria-label={remove} icon={<DeleteOutlined />} loading={busyId === card.versionId} />
                          </Tooltip>
                        </Popconfirm>
                        )}
                        <Popconfirm
                          title={t("aiModels.activateConfirmTitle", { fallback: "Đưa {{v}} vào phục vụ?", v: card.modelVersion })}
                          okText={activate}
                          cancelText={t("common.cancel", { fallback: "Hủy" })}
                          onConfirm={() =>
                            run(card, () => activateVersion(card.versionId), t("aiModels.activated", { fallback: "Phiên bản {{v}} đang phục vụ.", v: card.modelVersion }), t("aiModels.activateError", { fallback: "Không đưa vào phục vụ được." }))
                          }
                        >
                          <Tooltip title={activate}>
                            <Button type="text" shape="circle" aria-label={activate} icon={<CheckCircleOutlined />} className="text-primary" />
                          </Tooltip>
                        </Popconfirm>
                      </>
                    )}
                  </>
                ) : null}
              </span>
            ),
          },
        ]}
      />
      <EditVersionModal
        card={editing}
        otherLabels={versions.filter((v) => v.versionId !== editing?.versionId).map((v) => v.label)}
        onClose={() => setEditing(null)}
        onSaved={() => {
          setEditing(null)
          onChanged()
        }}
      />
    </Card>
  )
}
