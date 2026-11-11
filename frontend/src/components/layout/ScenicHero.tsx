"use client"

import type { ComponentType, ReactNode } from "react"
import { ScenicArt } from "./ScenicArt"

export interface ScenicHeroProps {
  title: string
  subtitle?: string
  icon?: ComponentType<{ className?: string }>
  chips?: readonly string[]
  value?: ReactNode
  badge?: ReactNode
  actions?: ReactNode
}

/** Feature title on the green bar, with the line pattern on the right. No photograph. */
export function ScenicHero({
  title,
  subtitle,
  icon: IconComponent,
  chips,
  value,
  badge,
  actions,
}: ScenicHeroProps) {
  return (
    <section
      className="relative flex min-h-24 w-full items-center overflow-hidden rounded-xl shadow-card sm:min-h-36 sm:rounded-2xl"
      style={{ background: "var(--gradient-hero)" }}
    >
      <ScenicArt variant="hero" />

      <div className="relative z-10 flex w-full items-center gap-3 px-4 py-3 sm:gap-4 sm:px-7 sm:py-4">
        {IconComponent ? (
          <span className="hidden h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-surface/15 text-xl text-text-inverse sm:flex">
            <IconComponent aria-hidden />
          </span>
        ) : null}
        <div className="min-w-0 max-w-xl flex-1">
          <h1 className="m-0 text-lg font-bold tracking-tight text-text-inverse sm:text-2xl">{title}</h1>
          {value ? <p className="m-0 mt-0.5 text-xl font-bold text-text-inverse sm:text-2xl">{value}</p> : null}
          {subtitle ? (
            <p className="m-0 mt-1 line-clamp-2 text-xs leading-snug text-text-inverse/90 sm:line-clamp-none sm:text-sm">
              {subtitle}
            </p>
          ) : null}
          {badge ? <div className="mt-2">{badge}</div> : null}
          {chips && chips.length > 0 ? (
            <ul className="m-0 mt-2 flex list-none flex-wrap gap-2 p-0">
              {chips.map((chip) => (
                <li
                  key={chip}
                  className="rounded-full bg-surface/15 px-3 py-0.5 text-xs font-semibold text-text-inverse"
                >
                  {chip}
                </li>
              ))}
            </ul>
          ) : null}
        </div>
        {actions ? <div className="hidden shrink-0 sm:block">{actions}</div> : null}
      </div>
    </section>
  )
}
