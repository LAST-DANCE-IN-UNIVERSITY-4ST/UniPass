"use client"

import { type ComponentType, type ReactNode } from "react"
import { AppstoreOutlined } from "@ant-design/icons"
import { PageBreadcrumb } from "./PageBreadcrumb"
import { ScenicHero } from "./ScenicHero"

export interface PageHeroProps {
  title: string
  subtitle?: string
  icon?: ComponentType<{ className?: string }>
  chips?: readonly string[]
  /** Extra content on the right of the breadcrumb row, e.g. a balance pill or a status tag. */
  actions?: ReactNode
  /** Label of the last breadcrumb crumb when it should differ from the banner title. */
  breadcrumbTitle?: string
  value?: ReactNode
  badge?: ReactNode
  heroActions?: ReactNode
  /** Plain title row instead of the scenic banner: used by the passenger pages (UNI-80 Q4). */
  compact?: boolean
  /** Leaves out the "Trang chủ > ..." row, for the home page itself. */
  hideBreadcrumb?: boolean
}

/** Breadcrumb plus the shared green title bar. */
export function PageHero({
  title,
  subtitle,
  icon,
  chips,
  actions,
  breadcrumbTitle,
  value,
  badge,
  heroActions,
  compact = false,
  hideBreadcrumb = false,
}: PageHeroProps) {
  if (compact) {
    const Icon = icon
    return (
      <div className="flex w-full flex-col gap-2">
        {hideBreadcrumb ? null : <PageBreadcrumb title={breadcrumbTitle ?? title} actions={actions} />}
        <div className="flex flex-wrap items-start justify-between gap-2 sm:gap-3">
          <div className="min-w-0">
            <h1 className="m-0 flex items-center gap-2 text-lg font-bold text-text sm:text-2xl">
              {Icon ? (
                <span aria-hidden className="inline-flex text-primary">
                  <Icon />
                </span>
              ) : null}
              <span className="min-w-0">{title}</span>
            </h1>
            {subtitle ? (
              <p className="m-0 mt-1 text-xs leading-snug text-text-muted sm:text-sm">{subtitle}</p>
            ) : null}
          </div>
          {heroActions}
        </div>
      </div>
    )
  }
  return (
    <div className="flex w-full flex-col gap-3">
      <PageBreadcrumb title={breadcrumbTitle ?? title} actions={actions} />
      <ScenicHero
        title={title}
        subtitle={subtitle}
        icon={icon ?? AppstoreOutlined}
        chips={chips}
        value={value}
        badge={badge}
        actions={heroActions}
      />
    </div>
  )
}
