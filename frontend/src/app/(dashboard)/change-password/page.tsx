"use client"

import React from "react"
import Link from "next/link"
import { Button, Card, Col, Row, Space } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import {
  ArrowLeftOutlined,
  CheckCircleFilled,
  KeyOutlined,
  SafetyCertificateOutlined,
} from "@ant-design/icons"
import { ChangePasswordForm } from "../../../features/auth/components/ChangePasswordForm"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function ChangePasswordPage() {
  const { t } = useTranslation()

  const tips = [
    t("profile.securityTip1", { fallback: "Độ dài từ 8 đến 64 ký tự" }),
    t("profile.securityTip2", { fallback: "Bắt buộc có đủ chữ hoa, chữ thường, chữ số và ký tự đặc biệt" }),
    t("profile.securityTip3", { fallback: "Mật khẩu mới phải khác mật khẩu hiện tại" }),
    t("profile.securityTip4", { fallback: "Khuyến nghị cập nhật mật khẩu định kỳ để bảo vệ tài khoản quản trị" }),
    t("profile.securityTip5", { fallback: "Mật khẩu được lưu trữ dưới dạng mã hóa một chiều an toàn (bcrypt)" }),
  ]

  return (
    <div className="space-y-6 w-full">
      <PageHero
        icon={KeyOutlined}
        title={t("auth.changePassword.title", { fallback: "Đổi mật khẩu" })}
        subtitle={t("profile.changePasswordDesc", {
          fallback: "Cập nhật mật khẩu định kỳ để tăng cường an toàn thông tin tài khoản",
        })}
        actions={
          <Link href="/profile">
            <Button icon={<ArrowLeftOutlined />}>
              {t("profile.backToProfile", { fallback: "Quay lại hồ sơ" })}
            </Button>
          </Link>
        }
      />

      <Card className="rounded-2xl shadow-card border-border w-full bg-surface">
        <Row gutter={[40, 24]}>
          {/* Left Column: Change Password Form */}
          <Col xs={24} lg={13} xl={12}>
            <div className="space-y-4">
              <ChangePasswordForm inAppShell />
            </div>
          </Col>

          {/* Right Column: Security Policy & Guidelines Panel */}
          <Col xs={24} lg={11} xl={12}>
            <Card
              type="inner"
              title={
                <Space>
                  <SafetyCertificateOutlined className="text-primary" />
                  <span className="text-sm font-semibold text-text">
                    {t("profile.securityTitle", { fallback: "Chính sách mật khẩu an toàn" })}
                  </span>
                </Space>
              }
              className="rounded-xl border-border bg-surface-muted h-full"
            >
              <div className="space-y-4 text-xs sm:text-sm">
                <div className="flex items-start gap-2.5 p-3 rounded-lg bg-surface border border-border">
                  <div className="space-y-1">
                    <div className="font-semibold text-text text-xs uppercase tracking-wide">
                      Tiêu chuẩn an toàn thông tin
                    </div>
                    <div className="text-text-muted text-xs leading-relaxed">
                      Áp dụng cho toàn bộ cán bộ vận hành, nhân viên quản trị hệ thống vé liên thông TP Hà Nội.
                    </div>
                  </div>
                </div>

                <div className="space-y-3 pt-1">
                  <div className="text-xs font-semibold text-text uppercase tracking-wide">
                    Yêu cầu thiết lập mật khẩu:
                  </div>
                  <ul className="space-y-2.5 m-0 p-0 list-none">
                    {tips.map((tip, idx) => (
                      <li key={idx} className="flex items-start gap-2.5 text-xs text-text-muted leading-relaxed">
                        <CheckCircleFilled className="text-primary text-xs shrink-0 mt-0.5" />
                        <span>{tip}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              </div>
            </Card>
          </Col>
        </Row>
      </Card>
    </div>
  )
}
