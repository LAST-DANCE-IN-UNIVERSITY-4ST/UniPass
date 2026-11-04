"use client"

import type { ReactNode } from "react"

/**
 * "Cổng dịch vụ công" form panel: a bordered box with a title strip, label-left/value-right rows divided by a
 * line, and an action strip — the layout direction picked over a floating shadow card during UI review
 * (UNI-72 Q9/Q10). Shared by every screen that shows a form or a read-only record, instead of each feature
 * folder redrawing its own card.
 */
export function FormPanel({ children }: { children: ReactNode }) {
  return (
    <div
      className="flex flex-col rounded-lg border"
      style={{ borderColor: "var(--color-border)", backgroundColor: "var(--color-surface)" }}
    >
      {children}
    </div>
  )
}

export function FormPanelTitle({ children }: { children: ReactNode }) {
  return (
    <div className="px-4 py-3.5 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)" }}>
      <h2 className="m-0 text-base font-bold sm:text-lg" style={{ color: "var(--color-text)" }}>
        {children}
      </h2>
    </div>
  )
}

export function FormPanelRow({ label, children, last }: { label: string; children: ReactNode; last?: boolean }) {
  return (
    <div
      className="flex items-center justify-between gap-3 px-4 py-3 sm:px-5"
      style={last ? undefined : { borderBottom: "1px solid var(--color-border)" }}
    >
      <span className="text-sm" style={{ color: "var(--color-text-muted)" }}>
        {label}
      </span>
      <span className="text-right text-sm sm:text-base" style={{ color: "var(--color-text)" }}>
        {children}
      </span>
    </div>
  )
}

export function FormPanelActions({ children }: { children: ReactNode }) {
  return (
    <div className="flex gap-3 px-4 py-3.5 sm:px-5" style={{ borderTop: "1px solid var(--color-border)" }}>
      {children}
    </div>
  )
}
