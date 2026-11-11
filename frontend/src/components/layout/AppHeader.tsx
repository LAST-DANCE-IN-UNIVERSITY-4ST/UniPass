"use client"

import React, { useState } from "react"
import Image from "next/image"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { Avatar, Button, Dropdown, Tooltip, message } from "antd"
import type { MenuProps } from "antd"
import {
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  MenuOutlined,
  KeyOutlined,
  LogoutOutlined,
  UserOutlined,
  DownOutlined,
  BellOutlined,
} from "@ant-design/icons"
import { useAuthStore } from "../../stores/authStore"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { logout } from "../../services/authService"
import { LanguageSwitcher } from "../LanguageSwitcher"
import { destinationFor } from "../../features/auth/lib/destination"
import { ScenicArt } from "./ScenicArt"

export interface AppHeaderProps {
  collapsed?: boolean
  onToggleCollapse?: () => void
  onOpenDrawer?: () => void
}

/**
 * Top application header following the green government theme (unipass-design-system §4).
 * Uses Ant Design components (Button, Avatar, Dropdown, Tooltip) for header items with pill-shaped controls.
 */
export function AppHeader({ collapsed = false, onToggleCollapse, onOpenDrawer }: AppHeaderProps) {
  const router = useRouter()
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const anonymous = useAuthStore((s) => s.anonymous)
  const [loggingOut, setLoggingOut] = useState(false)

  const homeHref = user ? destinationFor(user) : "/"

  const handleLogout = async () => {
    try {
      setLoggingOut(true)
      await logout()
      anonymous()
      router.replace("/login")
    } catch {
      message.error(t("layout.logoutError", { fallback: "Đăng xuất thất bại. Vui lòng thử lại." }))
    } finally {
      setLoggingOut(false)
    }
  }

  const menuItems: MenuProps["items"] = [
    {
      key: "user-info",
      disabled: true,
      label: (
        <div className="py-1 px-1">
          <p className="text-xs text-text-muted m-0">{user?.email}</p>
          <p className="text-sm font-semibold text-text m-0 truncate">
            {user?.fullName || user?.email}
          </p>
        </div>
      ),
    },
    { type: "divider" },
    {
      key: "profile",
      icon: <UserOutlined aria-hidden />,
      label: t("nav.profile", { fallback: "Hồ sơ cá nhân" }),
      onClick: () => router.push("/profile"),
    },
    {
      key: "change-password",
      icon: <KeyOutlined aria-hidden />,
      label: t("layout.changePassword", { fallback: "Đổi mật khẩu" }),
      onClick: () => router.push("/change-password"),
    },
    { type: "divider" },
    {
      key: "logout",
      danger: true,
      disabled: loggingOut,
      icon: <LogoutOutlined aria-hidden />,
      label: loggingOut
        ? t("layout.loggingOut", { fallback: "Đang đăng xuất..." })
        : t("layout.logout", { fallback: "Đăng xuất" }),
      onClick: handleLogout,
    },
  ]

  const displayName = user?.fullName || user?.email || ""

  const isPassenger = user?.userType === "PASSENGER"

  return (
    <header
      className="sticky top-0 z-30 flex h-14 w-full items-center justify-between overflow-hidden border-b border-surface/10 px-2.5 text-text-inverse sm:h-[4.5rem] sm:px-6"
      style={{ background: "var(--gradient-hero)" }}
    >
      <ScenicArt variant="header" />
      <div className="relative z-10 flex min-w-0 items-center gap-1.5 sm:gap-4">
        {/* Mobile menu button — passengers use bottom tabs; keep drawer for the rest of the menu. */}
        <Button
          shape="circle"
          type="text"
          onClick={onOpenDrawer}
          aria-label={t("layout.openMenu", { fallback: "Mở danh mục điều hướng" })}
          className="lg:hidden !bg-surface/15 hover:!bg-surface/25 !text-text-inverse flex items-center justify-center h-9 w-9 shrink-0 border-0 cursor-pointer sm:h-10 sm:w-10"
          icon={<MenuOutlined className="text-base" aria-hidden />}
        />

        {/* Desktop collapse button */}
        <Button
          shape="circle"
          type="text"
          onClick={onToggleCollapse}
          aria-label={
            collapsed
              ? t("layout.expand", { fallback: "Mở rộng menu" })
              : t("layout.collapse", { fallback: "Thu gọn menu" })
          }
          className="hidden lg:flex !bg-surface/15 hover:!bg-surface/25 !text-text-inverse items-center justify-center w-9 h-9 sm:w-10 sm:h-10 border-0 cursor-pointer"
          icon={
            collapsed ? (
              <MenuUnfoldOutlined className="text-base" aria-hidden />
            ) : (
              <MenuFoldOutlined className="text-base" aria-hidden />
            )
          }
        />

        <Link href={homeHref} className="flex min-w-0 items-center gap-2 text-text-inverse sm:gap-3">
          <div className="relative h-7 w-7 shrink-0 sm:h-9 sm:w-9">
            <Image
              src="/images/fmc-logo.svg"
              alt="FMC Logo"
              width={36}
              height={36}
              className="h-full w-full object-contain"
              priority
            />
          </div>
          <div className="flex min-w-0 flex-col">
            <span className="truncate text-sm font-bold leading-tight tracking-wide sm:text-lg">
              {t("layout.brandTitle", { fallback: "UniPass" })}
            </span>
            <span className="hidden text-[10px] leading-tight text-text-inverse/70 sm:inline sm:text-xs">
              {t("layout.brandSubtitle", { fallback: "Hệ thống vé liên thông xe buýt – metro Hà Nội" })}
            </span>
          </div>
        </Link>
      </div>

      <div className="relative z-10 flex shrink-0 items-center gap-1 sm:gap-3">
        <LanguageSwitcher variant="header" />

        <Tooltip title={t("layout.notifications", { fallback: "Thông báo" })}>
          <Button
            shape="circle"
            type="text"
            className="!bg-surface/15 hover:!bg-surface/25 !text-text-inverse flex h-9 w-9 items-center justify-center border-0 cursor-pointer sm:h-10 sm:w-10"
            icon={<BellOutlined className="!text-text-inverse text-base" aria-hidden />}
            aria-label={t("layout.notifications", { fallback: "Thông báo" })}
          />
        </Tooltip>

        {user && (
          <Dropdown menu={{ items: menuItems }} placement="bottomRight" trigger={["click"]}>
            <Button
              shape={isPassenger ? "circle" : "round"}
              type="text"
              aria-label={t("layout.userMenu", { fallback: "Tài khoản" })}
              className={`!bg-surface/15 hover:!bg-surface/25 !text-text-inverse flex items-center border-0 cursor-pointer ${
                isPassenger
                  ? "h-9 w-9 justify-center p-0 sm:h-10 sm:w-auto sm:gap-2 sm:rounded-full sm:pl-1.5 sm:pr-3.5"
                  : "h-9 gap-2 pl-1.5 pr-2 sm:h-10 sm:pr-3.5"
              }`}
            >
              <Avatar
                size={28}
                icon={<UserOutlined />}
                className="!bg-surface/25 !text-text-inverse flex flex-shrink-0 items-center justify-center"
              />
              <span
                className={`truncate text-xs font-semibold text-text-inverse sm:text-sm ${
                  isPassenger ? "hidden max-w-[160px] sm:inline" : "max-w-[88px] sm:max-w-[200px]"
                }`}
              >
                {displayName}
              </span>
              <DownOutlined
                className={`text-[10px] !text-text-inverse/80 sm:text-xs ${isPassenger ? "hidden sm:inline" : ""}`}
                aria-hidden
              />
            </Button>
          </Dropdown>
        )}
      </div>
    </header>
  )
}
