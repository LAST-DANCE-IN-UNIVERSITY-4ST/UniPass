"use client"

export function StatsPanel({ title, hint, children }: { title: string; hint?: string; children: React.ReactNode }) {
  return (
    <section className="rounded-lg border border-border bg-surface">
      <header className="px-4 py-3" style={{ borderBottom: "1px solid var(--color-border)" }}>
        <h3 className="m-0 text-sm font-bold text-text">{title}</h3>
        {hint ? <p className="m-0 mt-0.5 text-xs text-text-muted">{hint}</p> : null}
      </header>
      <div className="p-3 sm:p-4">{children}</div>
    </section>
  )
}