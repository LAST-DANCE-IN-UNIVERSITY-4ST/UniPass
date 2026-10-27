"use client"

import React from "react"
import Link from "next/link"
import { usePathname } from "next/navigation"
import { Tooltip } from "antd"
import { useAuthStore } from "../../stores/authStore"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { getNavItemsForUserType } from "./navConfig"

export interface SidebarNavigationProps {
  collapsed?: boolean
  onItemClick?: () => void
}

/**
 * Sidebar navigation displaying role-specific menu items for Staff and Passenger (UNI-44 SPECS §1.2).
 * Styled with government green theme tokens (unipass-design-system).
 */
export function SidebarNavigation({ collapsed = false, onItemClick }: SidebarNavigationProps) {
  const pathname = usePathname()
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)

  if (!user) return null

  const navItems = getNavItemsForUserType(user.userType)

  return (
    <nav aria-label="Sidebar navigation" className="flex flex-col gap-1.5 p-3 w-full">
      {navItems.map((item) => {
        const isActive = pathname === item.href || pathname.startsWith(item.href + "/")
        const label = t(item.labelKey, { fallback: item.fallbackLabel })
        const IconComponent = item.icon

        const content = (
          <Link
            key={item.key}
            href={item.href}
            onClick={onItemClick}
            aria-current={isActive ? "page" : undefined}
            className={`flex items-center gap-3 px-3.5 py-2.5 rounded-lg text-sm font-medium transition-colors cursor-pointer select-none ${isActive
              ? "bg-primary text-text-inverse shadow-sm"
              : "text-text-inverse/85 hover:text-text-inverse hover:bg-surface/10"
              } ${collapsed ? "justify-center px-2" : ""}`}
          >
            <span className="text-base flex-shrink-0" aria-hidden>
              <IconComponent />
            </span>
            {!collapsed && <span className="truncate">{label}</span>}
          </Link>
        )

        if (collapsed) {
          return (
            <Tooltip key={item.key} title={label} placement="right">
              {content}
            </Tooltip>
          )
        }

        return <React.Fragment key={item.key}>{content}</React.Fragment>
      })}
    </nav>
  )
}
