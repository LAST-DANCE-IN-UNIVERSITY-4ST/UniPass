"use client"

import { Button, Descriptions, Tag } from "antd"
import type { StaffException, StaffExceptionKind } from "../../../types/dashboard"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatWhen } from "../lib/dashboardFormat"
import { DashboardModal } from "../lib/dashboardOverlayModal"

const KIND_COLOR: Record<StaffExceptionKind, string> = {
  TAP_DENIED: "error",
  RIDE_OVERDUE: "warning",
  RIDE_EXIT_INFERRED: "orange",
  FRAUD_ALERT: "volcano",
}

const KIND_FALLBACK: Record<StaffExceptionKind, string> = {
  TAP_DENIED: "Quẹt bị từ chối",
  RIDE_OVERDUE: "Quá hạn chưa quẹt xuống",
  RIDE_EXIT_INFERRED: "Hệ thống tự đóng chuyến",
  FRAUD_ALERT: "Cảnh báo gian lận",
}

type Props = {
  item: StaffException | null
  onClose: () => void
  onOpenRide?: (rideId: number) => void
}

export function ExceptionDetailModal({ item, onClose, onOpenRide }: Props) {
  const { t } = useTranslation()
  const open = item != null

  const kindLabel =
    item != null ? t(`dashboard.stats.kind.${item.kind}`, { fallback: KIND_FALLBACK[item.kind] }) : ""

  return (
    <DashboardModal
      open={open}
      title={t("dashboard.stats.exceptionDetailTitle", { fallback: "Chi tiết ngoại lệ" })}
      width={560}
      footer={
        item?.rideId != null && onOpenRide != null
          ? [
              <Button key="close" onClick={onClose}>
                {t("common.close", { fallback: "Đóng" })}
              </Button>,
              <Button key="ride" type="primary" onClick={() => onOpenRide(item.rideId as number)}>
                {t("dashboard.stats.viewJourney", { fallback: "Xem chuyến đi" })}
              </Button>,
            ]
          : [
              <Button key="close" onClick={onClose}>
                {t("common.close", { fallback: "Đóng" })}
              </Button>,
            ]
      }
      onCancel={onClose}
    >
      {item != null ? (
        <Descriptions bordered size="small" column={1}>
          <Descriptions.Item label={t("dashboard.stats.col.exceptionKind", { fallback: "Loại ngoại lệ" })}>
            <Tag color={KIND_COLOR[item.kind]} className="m-0">
              {kindLabel}
            </Tag>
          </Descriptions.Item>
          <Descriptions.Item label={t("dashboard.stats.col.time", { fallback: "Thời gian" })}>
            {formatWhen(item.occurredAt)}
          </Descriptions.Item>
          <Descriptions.Item label={t("dashboard.stats.col.route", { fallback: "Tuyến" })}>
            {item.routeCode ?? "—"}
          </Descriptions.Item>
          <Descriptions.Item label={t("dashboard.stats.col.stop", { fallback: "Ga / điểm dừng" })}>
            {item.stopName ?? "—"}
          </Descriptions.Item>
          <Descriptions.Item label={t("dashboard.stats.col.device", { fallback: "Thiết bị" })}>
            {item.deviceSerial ?? "—"}
          </Descriptions.Item>
          <Descriptions.Item label={t("dashboard.stats.col.detail", { fallback: "Chi tiết" })}>
            <span className="whitespace-pre-wrap break-words">{item.detail ?? "—"}</span>
          </Descriptions.Item>
          {item.rideId != null ? (
            <Descriptions.Item label={t("dashboard.stats.col.rideId", { fallback: "Mã chuyến" })}>
              {item.rideId.toLocaleString("vi-VN")}
            </Descriptions.Item>
          ) : null}
        </Descriptions>
      ) : null}
    </DashboardModal>
  )
}