"use client"

import React from "react"
import Link from "next/link"
import { usePathname } from "next/navigation"
import { useAuthStore } from "../../stores/authStore"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { PASSENGER_NAV_ITEMS } from "./navConfig"

/**
 * Bottom navigation bar for Passenger mobile screens (< 768px) (unipass-responsive-ui, Q3).
 * Provides thumb-friendly one-handed touch targets (>= 48px) and safe-area inset protection.
 */
export function BottomNav() {
  const pathname = usePathname()
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)

  if (!user || user.userType !== "PASSENGER") return null

  return (
    <nav
      aria-label="Mobile bottom navigation"
      className="fixed bottom-0 inset-x-0 z-40 bg-surface border-t border-border pb-[max(0.5rem,env(safe-area-inset-bottom))] pt-1.5 px-1 md:hidden flex items-center justify-around shadow-popover"
    >
      {PASSENGER_NAV_ITEMS.map((item) => {
        const isActive = pathname === item.href || pathname.startsWith(item.href + "/")
        const label = t(item.labelKey, { fallback: item.fallbackLabel })
        const IconComponent = item.icon

        return (
          <Link
            key={item.key}
            href={item.href}
            aria-current={isActive ? "page" : undefined}
            className={`flex flex-col items-center justify-center flex-1 min-h-12 py-1 px-0.5 text-center transition-colors cursor-pointer touch-manipulation select-none ${isActive ? "text-primary font-semibold" : "text-text-muted hover:text-text"
              }`}
          >
            <span className="text-lg leading-none mb-1" aria-hidden>
              <IconComponent />
            </span>
            <span className="text-xs truncate max-w-[64px]">{label}</span>
          </Link>
        )
      })}
    </nav>
  )
}
