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
}: PageHeroProps) {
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
