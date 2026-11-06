"use client"

import { type ComponentType, type ReactNode } from "react"
import { AppstoreOutlined } from "@ant-design/icons"
import { PageBreadcrumb } from "./PageBreadcrumb"

export interface PageHeroProps {
  title: string
  subtitle?: string
  icon?: ComponentType<{ className?: string }>
  /** Extra content on the right of the breadcrumb row, e.g. a balance pill or a status tag. */
  actions?: ReactNode
}

/**
 * Breadcrumb + a solid title band (letterhead style), the "Cổng dịch vụ công" layout direction the user picked
 * over a soft icon-badge card during UI review (UNI-72 Q9/Q10). Tokens only: no hex, no Tailwind default
 * palette classes — the band color is `--color-primary` from `tokens.css`, not a new color.
 */
export function PageHero({ title, subtitle, icon: IconComponent, actions }: PageHeroProps) {
  const DisplayIcon = IconComponent ?? AppstoreOutlined

  return (
    <div className="flex w-full flex-col gap-3">
      <PageBreadcrumb title={title} actions={actions} />

      <div
        className="flex items-center gap-3 rounded-lg border px-4 py-3.5 sm:px-5"
        style={{ backgroundColor: "var(--color-primary)", borderColor: "var(--color-primary-dark)" }}
      >
        <span
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full text-lg"
          style={{ backgroundColor: "var(--color-primary-dark)", color: "var(--color-text-inverse)" }}
        >
          <DisplayIcon aria-hidden />
        </span>
        <div className="min-w-0">
          <h1
            className="m-0 text-base font-bold uppercase tracking-wide sm:text-lg"
            style={{ color: "var(--color-text-inverse)" }}
          >
            {title}
          </h1>
          {subtitle ? (
            <p className="m-0 text-xs sm:text-sm" style={{ color: "var(--color-primary-soft)" }}>
              {subtitle}
            </p>
          ) : null}
        </div>
      </div>
    </div>
  )
}
