"use client"

import React from "react"
import Link from "next/link"
import { Avatar, Button, Card, Descriptions, Space, Tag } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import {
  CheckCircleFilled,
  IdcardOutlined,
  KeyOutlined,
  LockOutlined,
  MailOutlined,
  PhoneOutlined,
  SafetyCertificateOutlined,
  UserOutlined,
} from "@ant-design/icons"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { PassengerVerifyWizard } from "../../../features/profile/components/PassengerVerifyWizard"
import { permissionLabel, roleLabel } from "../../../features/profile/lib/accessLabel"

export default function ProfilePage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)

  if (!user) return null

  const isStaff = user.userType === "STAFF"
  const displayName = user.fullName || user.email

  return (
    <div className="space-y-6 w-full">
      <PageHero
        icon={UserOutlined}
        title={t("nav.profile", { fallback: "Hồ sơ cá nhân" })}
        subtitle={displayName}
      />

      <Card className="rounded-lg border-border bg-surface w-full">
        <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
          <div className="flex items-center gap-4 sm:gap-6">
            <Avatar
              size={{ xs: 64, sm: 80, md: 88 }}
              icon={<UserOutlined />}
              className="!bg-primary/10 !text-primary border-2 border-primary/20 flex-shrink-0 flex items-center justify-center text-3xl font-bold"
            >
              {displayName.charAt(0).toUpperCase()}
            </Avatar>
            <div className="space-y-1.5">
              <div className="flex flex-wrap items-center gap-2">
                <p className="text-xl sm:text-2xl font-bold text-text m-0">{displayName}</p>
                <Tag color={isStaff ? "blue" : "cyan"} className="font-medium uppercase text-xs">
                  {isStaff
                    ? t("layout.userTypeStaff", { fallback: "Nhân viên vận hành" })
                    : t("layout.userTypePassenger", { fallback: "Hành khách" })}
                </Tag>
                <Tag icon={<CheckCircleFilled />} color="green" className="font-medium text-xs">
                  {t("profile.activeStatus", { fallback: "Tài khoản hoạt động" })}
                </Tag>
              </div>
              <p className="text-sm text-text-muted m-0 flex items-center gap-1.5">
                <MailOutlined className="text-xs" />
                <span>{user.email}</span>
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 w-full sm:w-auto">
            <Link href="/change-password" className="w-full sm:w-auto">
              <Button type="primary" icon={<KeyOutlined />} className="w-full sm:w-auto font-medium">
                {t("auth.changePassword.title", { fallback: "Đổi mật khẩu" })}
              </Button>
            </Link>
          </div>
        </div>
      </Card>

      <Card
        title={
          <Space size={8}>
            <IdcardOutlined className="text-primary text-base" />
            <span className="font-semibold text-text">
              {t("profile.accountInfo", { fallback: "Thông tin tài khoản định danh" })}
            </span>
          </Space>
        }
        className="rounded-lg border-border bg-surface w-full"
      >
        <Descriptions
          column={1}
          bordered
          size="middle"
          className="rounded-xl overflow-hidden"
          styles={{ label: { width: "240px", minWidth: "160px", fontWeight: 500 } }}
        >
          <Descriptions.Item label={t("profile.fullName", { fallback: "Họ và tên" })}>
            <span className="font-semibold text-text">{user.fullName || "—"}</span>
          </Descriptions.Item>
          <Descriptions.Item label={t("profile.email", { fallback: "Email đăng ký" })}>
            <span className="text-text">{user.email}</span>
          </Descriptions.Item>
          <Descriptions.Item label={t("profile.accountId", { fallback: "Mã định danh tài khoản" })}>
            <code className="text-xs font-mono bg-surface-muted px-2 py-0.5 rounded border border-border">
              {user.userAccountId}
            </code>
          </Descriptions.Item>
          <Descriptions.Item label={t("profile.accountType", { fallback: "Loại tài khoản" })}>
            <span className="text-text font-medium">
              {isStaff
                ? t("layout.userTypeStaff", { fallback: "Nhân viên" })
                : t("layout.userTypePassenger", { fallback: "Hành khách" })}
            </span>
          </Descriptions.Item>
          <Descriptions.Item label={t("profile.organization", { fallback: "Đơn vị / Tổ chức" })}>
            <span className="text-text">
              {user.organizationId
                ? `Đơn vị vận hành #${user.organizationId}`
                : isStaff
                  ? "Trung tâm Quản lý & Điều hành Giao thông TP Hà Nội (HPTC)"
                  : "Cá nhân (Hành khách công cộng)"}
            </span>
          </Descriptions.Item>
          <Descriptions.Item label={t("profile.roles", { fallback: "Nhóm vai trò" })}>
            <div className="flex flex-wrap gap-1.5">
              {user.roles && user.roles.length > 0 ? (
                user.roles.map((role) => (
                  <Tag key={role} color="geekblue" className="text-xs font-medium">
                    {roleLabel(t, role)}
                  </Tag>
                ))
              ) : (
                <Tag color="default">—</Tag>
              )}
            </div>
          </Descriptions.Item>
          {user.permissions && user.permissions.length > 0 ? (
            <Descriptions.Item label={t("profile.permissions", { fallback: "Quyền hạn hệ thống" })}>
              <div className="flex flex-wrap gap-1.5 max-h-36 overflow-y-auto">
                {user.permissions.map((perm) => (
                  <Tag key={perm} className="text-xs font-medium !bg-surface-muted border-border">
                    {permissionLabel(t, perm)}
                  </Tag>
                ))}
              </div>
            </Descriptions.Item>
          ) : null}
        </Descriptions>
      </Card>

      {!isStaff ? <PassengerVerifyWizard /> : null}

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <Card
          title={
            <Space size={8}>
              <SafetyCertificateOutlined className="text-primary text-base" />
              <span className="font-semibold text-text">
                {t("profile.securitySettings", { fallback: "An toàn & Bảo mật" })}
              </span>
            </Space>
          }
          className="rounded-lg border-border bg-surface h-full"
        >
          <div className="space-y-3 text-xs sm:text-sm">
            <div className="p-3 rounded-xl bg-surface-muted border border-border flex items-start gap-3">
              <LockOutlined className="text-primary text-lg mt-0.5 shrink-0" />
              <div>
                <div className="font-semibold text-text">Mật khẩu tài khoản</div>
                <div className="text-xs text-text-muted mt-0.5">
                  Bảo vệ bằng chuẩn mã hóa một chiều an toàn (bcrypt). Khuyến nghị đổi định kỳ.
                </div>
              </div>
            </div>
            <div className="p-3 rounded-xl bg-surface-muted border border-border flex items-start gap-3">
              <CheckCircleFilled className="text-primary text-lg mt-0.5 shrink-0" />
              <div>
                <div className="font-semibold text-text">Xác thực 2 lớp (OTP)</div>
                <div className="text-xs text-text-muted mt-0.5">
                  Mã xác thực 6 chữ số gửi qua hộp thư điện tử nhằm ngăn ngừa truy cập trái phép.
                </div>
              </div>
            </div>
          </div>
        </Card>

        <Card
          title={
            <Space size={8}>
              <PhoneOutlined className="text-primary text-base" />
              <span className="font-semibold text-text">
                {t("profile.supportTitle", { fallback: "Hỗ trợ kỹ thuật" })}
              </span>
            </Space>
          }
          className="rounded-lg border-border bg-surface h-full"
        >
          <div className="p-3 rounded-xl bg-surface-muted border border-border space-y-2 text-xs sm:text-sm">
            <div className="flex items-center justify-between gap-2">
              <span className="text-text-muted">Tổng đài:</span>
              <span className="font-semibold text-primary font-mono">1900 6886</span>
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-text-muted">Email hỗ trợ:</span>
              <span className="font-medium text-text">hotro@unipass.hanoi.gov.vn</span>
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="text-text-muted">Cơ quan:</span>
              <span className="font-medium text-text text-right truncate max-w-[200px]">
                Trung tâm QL&ĐH Giao thông TP Hà Nội
              </span>
            </div>
          </div>
        </Card>
      </div>
    </div>
  )
}
