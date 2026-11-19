"use client"

import { useState } from "react"
import { CheckCircleOutlined, DeleteOutlined, EditOutlined, EyeOutlined } from "@ant-design/icons"
import { App, Button, Card, Popconfirm, Progress, Table, Tag, Tooltip } from "antd"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { activateVersion, deleteVersion } from "../../../services/aiModelService"
import type { JourneyModelCard } from "../../../types/aiModel"
import { algorithmName, formatDateTime } from "../lib/labels"
import { outOf100 } from "../lib/modelView"
import { EditVersionModal } from "./EditVersionModal"
import { VersionDetailModal } from "./VersionDetailModal"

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
  const [viewing, setViewing] = useState<JourneyModelCard | null>(null)
  const [editing, setEditing] = useState<JourneyModelCard | null>(null)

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
      <Table<JourneyModelCard>
        size="middle"
        rowKey="versionId"
        pagination={false}
        scroll={{ x: true }}
        dataSource={versions}
        locale={{ emptyText: t("aiModels.versionsEmpty", { fallback: "Chưa có phiên bản nào." }) }}
        columns={[
          {
            title: t("aiModels.version", { fallback: "Phiên bản" }),
            render: (_: unknown, card) => (
              <span className="flex flex-col">
                <span className="font-semibold">{card.label || card.modelVersion}</span>
                <span className="text-xs text-text-muted">{card.label ? `${card.modelVersion} · ` : ""}{algorithmName(card.algorithm, t)}</span>
              </span>
            ),
          },
          {
            title: t("aiModels.datasetCol", { fallback: "Dữ liệu" }),
            render: (_: unknown, card) => (
              <span className="flex flex-col">
                <span>{card.datasetName}</span>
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
                <span className="tabular-nums">{t("aiModels.outOf", { fallback: "{{n}}/100", n: outOf100(card.metrics.learnedModel.top1) })}</span>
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
                  <Button type="text" shape="circle" aria-label={view} icon={<EyeOutlined />} onClick={() => setViewing(card)} />
                </Tooltip>
                {canManage ? (
                  <>
                    <Tooltip title={edit}>
                      <Button type="text" shape="circle" aria-label={edit} icon={<EditOutlined />} onClick={() => setEditing(card)} />
                    </Tooltip>
                    {card.active ? (
                      <Tooltip title={t("aiModels.action.deleteBlocked", { fallback: "Không xóa được phiên bản đang phục vụ" })}>
                        <span>
                          <Button type="text" shape="circle" danger disabled aria-label={remove} icon={<DeleteOutlined />} />
                        </span>
                      </Tooltip>
                    ) : (
                      <>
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
      <VersionDetailModal card={viewing} onClose={() => setViewing(null)} />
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
