"use client"

import type { ReactNode } from "react"

export function StatsPanel({
  title,
  hint,
  actions,
  children,
}: {
  title: string
  hint?: string
  actions?: ReactNode
  children: ReactNode
}) {
  return (
    <section className="rounded-lg border border-border bg-surface">
      <header className="flex flex-wrap items-start justify-between gap-2 px-4 py-3" style={{ borderBottom: "1px solid var(--color-border)" }}>
        <div className="min-w-0 flex-1">
          <h3 className="m-0 text-sm font-bold text-text">{title}</h3>
          {hint ? <p className="m-0 mt-0.5 text-xs text-text-muted">{hint}</p> : null}
        </div>
        {actions ? <div className="flex shrink-0 flex-wrap items-center gap-2">{actions}</div> : null}
      </header>
      <div className="p-3 sm:p-4">{children}</div>
    </section>
  )
}