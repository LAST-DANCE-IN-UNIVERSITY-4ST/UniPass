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

  return (
    <header
      className="sticky top-0 z-30 w-full h-16 sm:h-18 relative overflow-hidden border-b border-surface/10 px-3 sm:px-6 flex items-center justify-between text-text-inverse"
      style={{ background: "var(--gradient-hero)" }}
    >
      {/* Decorative wave, the same pattern as HeroBanner — ties the header into the rest of the "assets" look (UNI-75). */}
      <svg className="pointer-events-none absolute inset-x-0 bottom-0 h-3 w-full opacity-20" viewBox="0 0 400 12" preserveAspectRatio="none" aria-hidden>
        <path d="M0 8 Q 50 2 100 8 T 200 8 T 300 8 T 400 8 V12 H0 Z" fill="white" />
      </svg>
      <div className="flex items-center gap-3 sm:gap-4">
        {/* Mobile menu button */}
        <Button
          shape="circle"
          type="text"
          onClick={onOpenDrawer}
          aria-label={t("layout.openMenu", { fallback: "Mở danh mục điều hướng" })}
          className="lg:hidden !bg-surface/15 hover:!bg-surface/25 !text-text-inverse flex items-center justify-center w-9 h-9 sm:w-10 sm:h-10 border-0 cursor-pointer"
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

        {/* Logo and Brand */}
        <Link href={homeHref} className="flex items-center gap-2.5 sm:gap-3 text-text-inverse">
          <div className="w-8 h-8 sm:w-9 sm:h-9 relative flex-shrink-0">
            <Image
              src="/images/fmc-logo.svg"
              alt="FMC Logo"
              width={36}
              height={36}
              className="w-full h-full object-contain"
              priority
            />
          </div>
          <div className="flex flex-col">
            <span className="font-bold text-base sm:text-lg leading-tight tracking-wide">
              {t("layout.brandTitle", { fallback: "UniPass" })}
            </span>
            <span className="text-[10px] sm:text-xs text-text-inverse/70 hidden sm:inline leading-tight">
              {t("layout.brandSubtitle", { fallback: "Hệ thống Vé điện tử Liên thông Hà Nội" })}
            </span>
          </div>
        </Link>
      </div>

      <div className="flex items-center gap-2 sm:gap-3">
        {/* Language Switcher pill */}
        <LanguageSwitcher variant="header" />

        {/* Notifications button */}
        <Tooltip title={t("layout.notifications", { fallback: "Thông báo" })}>
          <Button
            shape="circle"
            type="text"
            className="!bg-surface/15 hover:!bg-surface/25 !text-text-inverse flex items-center justify-center w-9 h-9 sm:w-10 sm:h-10 border-0 cursor-pointer"
            icon={<BellOutlined className="!text-text-inverse text-base" aria-hidden />}
            aria-label={t("layout.notifications", { fallback: "Thông báo" })}
          />
        </Tooltip>

        {/* User Account pill */}
        {user && (
          <Dropdown menu={{ items: menuItems }} placement="bottomRight" trigger={["click"]}>
            <Button
              shape="round"
              type="text"
              aria-label={t("layout.userMenu", { fallback: "Tài khoản" })}
              className="!bg-surface/15 hover:!bg-surface/25 !text-text-inverse flex items-center gap-2 h-9 sm:h-10 pl-1.5 pr-3 sm:pr-3.5 border-0 cursor-pointer"
            >
              <Avatar
                size={28}
                icon={<UserOutlined />}
                className="!bg-surface/25 !text-text-inverse flex items-center justify-center flex-shrink-0"
              />
              <span className="text-xs sm:text-sm font-semibold text-text-inverse truncate max-w-[130px] sm:max-w-[200px]">
                {displayName}
              </span>
              <DownOutlined className="text-[10px] sm:text-xs !text-text-inverse/80 ml-0.5" aria-hidden />
            </Button>
          </Dropdown>
        )}
      </div>
    </header>
  )
}
