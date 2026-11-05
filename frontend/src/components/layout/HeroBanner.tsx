"use client"

import type { ComponentType, ReactNode } from "react"

export interface HeroBannerProps {
  title: string
  subtitle?: string
  icon?: ComponentType<{ className?: string }>
  /** Big value shown next to the icon, e.g. the wallet balance. */
  value?: ReactNode
  /** Small chip under the value, e.g. "Đã xác thực". */
  badge?: ReactNode
  /** Extra content on the right (buttons, links). */
  actions?: ReactNode
}

/**
 * Gradient hero card for the top of a screen (Ví điện tử, Mua vé), styled after the `assets/` reference images: a
 * deep-to-bright green gradient, a round icon badge, and a decorative wave pattern standing in for the detailed
 * landmark illustration in the mockups (no such artwork exists in the repo — UNI-75 Q11). Built from `--gradient-hero`
 * in `tokens.css`, no new hex.
 */
export function HeroBanner({ title, subtitle, icon: IconComponent, value, badge, actions }: HeroBannerProps) {
  return (
    <div
      className="relative flex flex-col gap-4 overflow-hidden rounded-2xl px-5 py-5 sm:flex-row sm:items-center sm:justify-between sm:px-7 sm:py-6"
      style={{ background: "var(--gradient-hero)" }}
    >
      <svg
        className="pointer-events-none absolute -right-6 -top-10 h-40 w-40 opacity-20 sm:h-56 sm:w-56"
        viewBox="0 0 200 200"
        fill="none"
        aria-hidden
      >
        <circle cx="100" cy="100" r="90" stroke="white" strokeWidth="10" />
        <circle cx="100" cy="100" r="60" stroke="white" strokeWidth="8" />
      </svg>
      <svg
        className="pointer-events-none absolute bottom-0 left-0 h-16 w-full opacity-25"
        viewBox="0 0 400 60"
        preserveAspectRatio="none"
        aria-hidden
      >
        <path d="M0 40 Q 50 10 100 40 T 200 40 T 300 40 T 400 40 V60 H0 Z" fill="white" />
      </svg>

      <div className="relative flex items-center gap-3">
        {IconComponent ? (
          <span
            className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-surface/18 text-xl text-text-inverse"
          >
            <IconComponent aria-hidden />
          </span>
        ) : null}
        <div className="min-w-0">
          <p className="m-0 text-xs font-medium uppercase tracking-wide text-surface/80 sm:text-sm">
            {title}
          </p>
          {value ? (
            <p className="m-0 text-2xl font-bold sm:text-3xl" style={{ color: "var(--color-text-inverse)" }}>
              {value}
            </p>
          ) : null}
          {subtitle ? (
            <p className="m-0 text-xs text-surface/85 sm:text-sm">
              {subtitle}
            </p>
          ) : null}
          {badge ? <div className="mt-1.5">{badge}</div> : null}
        </div>
      </div>
      {actions ? <div className="relative flex shrink-0 flex-wrap gap-2 sm:justify-end">{actions}</div> : null}
    </div>
  )
}
