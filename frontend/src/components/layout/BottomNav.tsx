"use client"

import React from "react"
import Link from "next/link"
import { usePathname } from "next/navigation"
import { useAuthStore } from "../../stores/authStore"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { PASSENGER_NAV_ITEMS } from "./navConfig"

/**
 * Bottom navigation for passenger phones (< md): icon-only tabs to avoid label crowding
 * on 360–440px viewports (unipass-responsive-ui). Labels stay on aria-label for a11y.
 */
export function BottomNav() {
  const pathname = usePathname()
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)

  if (!user || user.userType !== "PASSENGER") return null

  return (
    <nav
      aria-label={t("layout.bottomNav", { fallback: "Điều hướng dưới" })}
      className="fixed bottom-0 inset-x-0 z-40 flex items-stretch justify-around border-t border-border bg-surface/95 px-1 pt-1 shadow-popover backdrop-blur-sm pb-[max(0.35rem,env(safe-area-inset-bottom))] md:hidden"
    >
      {PASSENGER_NAV_ITEMS.map((item) => {
        const isActive = pathname === item.href || pathname.startsWith(`${item.href}/`)
        const label = t(item.labelKey, { fallback: item.fallbackLabel })
        const IconComponent = item.icon

        return (
          <Link
            key={item.key}
            href={item.href}
            aria-label={label}
            title={label}
            aria-current={isActive ? "page" : undefined}
            className={`relative flex min-h-12 min-w-12 flex-1 flex-col items-center justify-center touch-manipulation select-none transition-colors ${
              isActive ? "text-primary" : "text-text-muted active:text-text"
            }`}
          >
            {isActive ? (
              <span
                aria-hidden
                className="absolute top-0 h-0.5 w-6 rounded-full bg-primary"
              />
            ) : null}
            <span
              aria-hidden
              className={`flex h-10 w-10 items-center justify-center rounded-full text-xl leading-none ${
                isActive ? "bg-primary-soft" : ""
              }`}
            >
              <IconComponent />
            </span>
          </Link>
        )
      })}
    </nav>
  )
}
