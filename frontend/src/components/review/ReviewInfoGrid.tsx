import type { ReactNode } from "react"

export type ReviewInfoItem = {
  label: string
  value: ReactNode
  /** Spans both columns, for long values such as an address. */
  wide?: boolean
}

/** Label and value pairs in two columns on a wide screen, one on a phone. Empty values are left out. Used by the review screens. */
export function ReviewInfoGrid({ items }: { items: ReviewInfoItem[] }) {
  const shown = items.filter((item) => item.value !== null && item.value !== undefined && item.value !== "")
  return (
    <dl className="m-0 grid grid-cols-1 gap-x-6 gap-y-3 sm:grid-cols-2">
      {shown.map((item) => (
        <div key={item.label} className={`min-w-0 ${item.wide ? "sm:col-span-2" : ""}`}>
          <dt className="text-xs font-medium uppercase tracking-wide text-text-muted">{item.label}</dt>
          <dd className="m-0 mt-0.5 break-words text-sm font-medium text-text">{item.value}</dd>
        </div>
      ))}
    </dl>
  )
}
