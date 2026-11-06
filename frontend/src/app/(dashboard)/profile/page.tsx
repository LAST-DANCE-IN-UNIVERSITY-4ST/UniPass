"use client"

import React from "react"
import Link from "next/link"
import {
  Avatar,
  Breadcrumb,
  Button,
  Card,
  Col,
  Descriptions,
  Row,
  Space,
  Tag,
} from "antd"
import {
  ApartmentOutlined,
  CheckCircleFilled,
  HistoryOutlined,
  HomeOutlined,
  IdcardOutlined,
  KeyOutlined,
  LockOutlined,
  MailOutlined,
  PhoneOutlined,
  QrcodeOutlined,
  SafetyCertificateOutlined,
  UserOutlined,
  WalletOutlined,
} from "@ant-design/icons"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { destinationFor } from "../../../features/auth/lib/destination"
import { EntitlementApplyForm } from "../../../features/entitlement/components/EntitlementApplyForm"
import { IdentityVerifySection } from "../../../features/identity/components/IdentityVerifySection"
import { permissionLabel, roleLabel } from "../../../features/profile/lib/accessLabel"
import type { PassengerIdentityStatusDto } from "../../../types/identity"

export default function ProfilePage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const [identityStatus, setIdentityStatus] = React.useState<PassengerIdentityStatusDto | null>(null)

  if (!user) return null

  const isStaff = user.userType === "STAFF"
  const entitlementUnlocked = Boolean(identityStatus?.verifiedEnoughForEntitlement)
  const homeHref = destinationFor(user)
  const displayName = user.fullName || user.email

  return (
    <div className="space-y-6 w-full">
      {/* 1. Breadcrumb navigation */}
      <Breadcrumb
        items={[
          {
            title: (
              <Link href={homeHref} className="flex items-center gap-1.5 text-text-muted hover:text-primary">
                <HomeOutlined />
                <span>{t("nav.dashboard", { fallback: "Tổng quan" })}</span>
              </Link>
            ),
          },
          {
            title: (
              <span className="flex items-center gap-1 text-text font-medium">
                <UserOutlined />
                <span>{t("nav.profile", { fallback: "Hồ sơ cá nhân" })}</span>
              </span>
            ),
          },
        ]}
      />

      {/* 2. Profile Summary Banner Card */}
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
                <h1 className="text-xl sm:text-2xl font-bold text-text m-0">
                  {displayName}
                </h1>
                <Tag
                  color={isStaff ? "blue" : "cyan"}
                  className="font-medium uppercase text-xs"
                >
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
              <Button
                type="primary"
                icon={<KeyOutlined />}
                className="w-full sm:w-auto font-medium"
              >
                {t("auth.changePassword.title", { fallback: "Đổi mật khẩu" })}
              </Button>
            </Link>
          </div>
        </div>
      </Card>

      {/* 3. Account Information Card - Full width, 1 field per row */}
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
          {user.permissions && user.permissions.length > 0 && (
            <Descriptions.Item label={t("profile.permissions", { fallback: "Quyền hạn hệ thống" })}>
              <div className="flex flex-wrap gap-1.5 max-h-36 overflow-y-auto">
                {user.permissions.map((perm) => (
                  <Tag key={perm} className="text-xs font-medium !bg-surface-muted border-border">
                    {permissionLabel(t, perm)}
                  </Tag>
                ))}
              </div>
            </Descriptions.Item>
          )}
        </Descriptions>
      </Card>

      {!isStaff ? (
        <>
          <Card
            title={
              <Space size={8}>
                <IdcardOutlined className="text-primary text-base" />
                <span className="font-semibold text-text">
                  {t("identity.applyTitle", { fallback: "Xác thực danh tính" })}
                </span>
              </Space>
            }
            className="rounded-lg border-border bg-surface w-full"
          >
            <IdentityVerifySection onStatusChange={setIdentityStatus} />
          </Card>
          <Card
            title={
              <Space size={8}>
                <SafetyCertificateOutlined className="text-primary text-base" />
                <span className="font-semibold text-text">
                  {t("entitlement.applyTitle", { fallback: "Cập nhật miễn giảm" })}
                </span>
              </Space>
            }
            className="rounded-lg border-border bg-surface w-full"
          >
            <EntitlementApplyForm verificationUnlocked={entitlementUnlocked} />
          </Card>
        </>
      ) : null}

      {/* 4. Bottom Grid: Shortcuts & Security / Support */}
      <Row gutter={[24, 24]}>
        {/* Left Column: Quick Feature Shortcuts */}
        <Col xs={24} md={12}>
          <Card
            title={
              <Space size={8}>
                <ApartmentOutlined className="text-primary text-base" />
                <span className="font-semibold text-text">
                  {t("profile.shortcuts", { fallback: "Tính năng liên quan" })}
                </span>
              </Space>
            }
            className="rounded-lg border-border bg-surface h-full"
          >
            {!isStaff ? (
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <Link href="/card" className="block">
                  <Card
                    hoverable
                    size="small"
                    className="rounded-xl border-border bg-surface-muted text-center h-full"
                  >
                    <QrcodeOutlined className="text-2xl text-primary mb-2" />
                    <div className="font-semibold text-sm text-text">
                      {t("nav.myCard", { fallback: "Thẻ của tôi & QR" })}
                    </div>
                    <div className="text-xs text-text-muted mt-1">Quản lý thẻ NFC và QR động</div>
                  </Card>
                </Link>
                <Link href="/wallet" className="block">
                  <Card
                    hoverable
                    size="small"
                    className="rounded-xl border-border bg-surface-muted text-center h-full"
                  >
                    <WalletOutlined className="text-2xl text-primary mb-2" />
                    <div className="font-semibold text-sm text-text">
                      {t("nav.wallet", { fallback: "Ví điện tử" })}
                    </div>
                    <div className="text-xs text-text-muted mt-1">Nạp tiền & số dư ví liên thông</div>
                  </Card>
                </Link>
                <Link href="/history" className="block">
                  <Card
                    hoverable
                    size="small"
                    className="rounded-xl border-border bg-surface-muted text-center h-full"
                  >
                    <HistoryOutlined className="text-2xl text-primary mb-2" />
                    <div className="font-semibold text-sm text-text">
                      {t("nav.history", { fallback: "Lịch sử chuyến đi" })}
                    </div>
                    <div className="text-xs text-text-muted mt-1">Lịch sử quẹt thẻ & đối soát</div>
                  </Card>
                </Link>
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <Link href="/settlement" className="block">
                  <Card
                    hoverable
                    size="small"
                    className="rounded-xl border-border bg-surface-muted h-full"
                  >
                    <div className="font-semibold text-sm text-text">
                      {t("nav.settlement", { fallback: "Chốt kỳ bù trừ" })}
                    </div>
                    <div className="text-xs text-text-muted mt-1">Tính toán bù trừ doanh thu vé liên thông</div>
                  </Card>
                </Link>
                <Link href="/approvals" className="block">
                  <Card
                    hoverable
                    size="small"
                    className="rounded-xl border-border bg-surface-muted h-full"
                  >
                    <div className="font-semibold text-sm text-text">
                      {t("nav.approvals", { fallback: "Duyệt bù trừ" })}
                    </div>
                    <div className="text-xs text-text-muted mt-1">Quy trình duyệt 2 cấp Sở Giao thông Vận tải & HPTC</div>
                  </Card>
                </Link>
              </div>
            )}
          </Card>
        </Col>

        {/* Right Column: Security & Support */}
        <Col xs={24} md={12}>
          <div className="space-y-6 h-full flex flex-col justify-between">
            {/* Security Policy Summary */}
            <Card
              title={
                <Space size={8}>
                  <SafetyCertificateOutlined className="text-primary text-base" />
                  <span className="font-semibold text-text">
                    {t("profile.securitySettings", { fallback: "An toàn & Bảo mật" })}
                  </span>
                </Space>
              }
              className="rounded-lg border-border bg-surface flex-1"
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

            {/* Technical Support Information Card */}
            <Card
              title={
                <Space size={8}>
                  <PhoneOutlined className="text-primary text-base" />
                  <span className="font-semibold text-text">
                    {t("profile.supportTitle", { fallback: "Hỗ trợ kỹ thuật" })}
                  </span>
                </Space>
              }
              className="rounded-lg border-border bg-surface"
            >
              <div className="space-y-2 text-xs sm:text-sm text-text-muted">
                <div className="p-3 rounded-xl bg-surface-muted border border-border space-y-2 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="text-text-muted">Tổng đài:</span>
                    <span className="font-semibold text-primary font-mono">1900 6886</span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-text-muted">Email hỗ trợ:</span>
                    <span className="font-medium text-text">hotro@unipass.hanoi.gov.vn</span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-text-muted">Cơ quan:</span>
                    <span className="font-medium text-text text-right truncate max-w-[200px]">
                      Trung tâm QL&ĐH Giao thông TP Hà Nội
                    </span>
                  </div>
                </div>
              </div>
            </Card>
          </div>
        </Col>
      </Row>
    </div>
  )
}
