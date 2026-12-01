import type { ReactNode } from "react"

type StatTileProps = {
  label: string
  /** The big figure or a short tag. */
  value: ReactNode
  /** One short line under the figure. */
  note?: ReactNode
  /** Highlights the tile as the main one. */
  primary?: boolean
}

/** A KPI tile: a small label, one large figure, at most one short note. Used for the few numbers an administrator needs. */
export function StatTile({ label, value, note, primary = false }: StatTileProps) {
  return (
    <div className={`flex flex-col gap-1 rounded-2xl border p-4 shadow-card ${primary ? "border-primary bg-surface" : "border-border bg-surface"}`}>
      <span className="text-sm text-text-muted">{label}</span>
      <span className={`text-3xl font-bold leading-tight ${primary ? "text-primary" : "text-text"}`}>{value}</span>
      {note ? <span className="text-xs text-text-muted">{note}</span> : null}
    </div>
  )
}
