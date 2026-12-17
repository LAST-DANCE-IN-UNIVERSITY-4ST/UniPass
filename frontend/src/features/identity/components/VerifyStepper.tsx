"use client"

import type { ReactNode } from "react"
import { CheckOutlined, LoadingOutlined } from "@ant-design/icons"

export type VerifyStepItem = {
  key: string
  title: string
  hint: string
  icon: ReactNode
}

type Props = {
  items: readonly VerifyStepItem[]
  /** Index of the step in progress; a value equal to `items.length` means every step is done. */
  current: number
  /** True while the step in progress is working (reading the card, sending), so its circle spins. */
  busy?: boolean
}

/**
 * The process bar of the citizen ID check: numbered circles joined by a line that fills as the rider goes on. A done step shows a
 * tick, the step in progress a ring with a soft halo, the next ones stay quiet. The titles say what happens, the hints say how.
 */
export function VerifyStepper({ items, current, busy = false }: Props) {
  return (
    <ol className="m-0 grid list-none p-0" style={{ gridTemplateColumns: `repeat(${items.length}, minmax(0, 1fr))` }}>
      {items.map((item, index) => {
        const done = index < current
        const active = index === current
        const last = index === items.length - 1
        return (
          <li key={item.key} aria-current={active ? "step" : undefined} className="relative flex flex-col items-center px-1 text-center">
            {last ? null : (
              <span aria-hidden className="absolute left-1/2 top-5 h-1 w-full -translate-y-1/2 overflow-hidden rounded-full bg-border">
                <span
                  className="block h-full rounded-full bg-primary transition-all duration-700 ease-out"
                  style={{ width: done ? "100%" : active ? "50%" : "0%" }}
                />
              </span>
            )}
            <span
              className={`relative z-10 flex h-10 w-10 items-center justify-center rounded-full text-base font-bold transition-all duration-300 ${
                done
                  ? "bg-primary text-text-inverse shadow-card"
                  : active
                    ? "border-2 border-primary bg-surface text-primary ring-4 ring-primary-soft"
                    : "border border-border bg-surface-muted text-text-muted"
              }`}
            >
              {done ? <CheckOutlined aria-hidden /> : active && busy ? <LoadingOutlined spin aria-hidden /> : item.icon}
            </span>
            <span className={`mt-2 text-xs font-bold leading-tight sm:text-sm ${done || active ? "text-text" : "text-text-muted"}`}>
              {item.title}
            </span>
            <span className="mt-0.5 hidden text-xs leading-snug text-text-muted sm:block">{item.hint}</span>
          </li>
        )
      })}
    </ol>
  )
}
