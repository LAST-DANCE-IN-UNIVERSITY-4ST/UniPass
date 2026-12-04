"use client"

import Link from "next/link"
import { Alert, Button, Card, Space, Typography } from "antd"
import { CheckCircleOutlined, SafetyCertificateOutlined, ShoppingCartOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"

type Props = {
  /** Opens manual concession form (other groups still need evidence). */
  onRequestOtherBenefit?: () => void
}

/**
 * Shown instead of entitlement evidence upload when FREE_ELDERLY was granted from verified CCCD DOB (AUTO_DOB).
 */
export function AutoElderlyConcessionPanel({ onRequestOtherBenefit }: Props) {
  const { t } = useTranslation()

  return (
    <Card
      title={
        <Space size={8}>
          <SafetyCertificateOutlined className="text-primary text-base" />
          <span className="font-semibold text-text">
            {t("profile.autoElderly.title", { fallback: "Đối tượng miễn phí — người cao tuổi" })}
          </span>
        </Space>
      }
      className="rounded-lg border-border bg-surface w-full"
    >
      <div className="space-y-4">
        <Alert
          type="success"
          showIcon
          icon={<CheckCircleOutlined />}
          message={t("profile.autoElderly.alertTitle", {
            fallback: "Bạn được miễn 100% giá vé (người cao tuổi)",
          })}
          description={t("profile.autoElderly.alertBody", {
            fallback:
              "Hệ thống đã xác thực danh tính từ CCCD và ghi nhận bạn từ đủ 60 tuổi. Không cần nộp hay chờ duyệt minh chứng miễn giảm cho nhóm này.",
          })}
        />
        <Typography.Paragraph className="!mb-0 text-sm text-text">
          {t("profile.autoElderly.paymentHint", {
            fallback:
              "Khi mua vé tháng đa phương thức, bước thanh toán hiển thị 0 đồng nếu bạn chọn gói áp dụng cho đối tượng miễn phí.",
          })}
        </Typography.Paragraph>
        <div className="flex flex-wrap gap-3">
          <Link href="/">
            <Button type="primary" icon={<ShoppingCartOutlined />}>
              {t("profile.autoElderly.buyTicket", { fallback: "Đến Trang chủ để mua vé" })}
            </Button>
          </Link>
          {onRequestOtherBenefit ? (
            <Button onClick={onRequestOtherBenefit}>
              {t("profile.autoElderly.otherBenefit", {
                fallback: "Nộp hồ sơ đối tượng khác (học sinh, hộ nghèo, …)",
              })}
            </Button>
          ) : null}
        </div>
      </div>
    </Card>
  )
}