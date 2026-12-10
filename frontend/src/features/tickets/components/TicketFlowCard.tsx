"use client"

import type { ReactNode } from "react"
import { StepperNav } from "../../../components/layout/StepperNav"

export function TicketFlowCard({
  steps,
  current,
  hideStepper,
  children,
}: {
  steps: { label: string }[]
  current: number
  hideStepper?: boolean
  children: ReactNode
}) {
  return (
    <div className="flex flex-col rounded-2xl border border-border bg-surface shadow-card">
      {hideStepper ? null : (
        <div className="border-b border-border px-2 py-3 sm:px-7 sm:py-4">
          <StepperNav steps={steps} current={current} />
        </div>
      )}
      <div className="px-5 py-5 sm:px-7 sm:py-6">{children}</div>
    </div>
  )
}