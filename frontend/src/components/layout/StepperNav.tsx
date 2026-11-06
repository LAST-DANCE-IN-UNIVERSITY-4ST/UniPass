"use client"

export interface StepperStep {
  label: string
}

export interface StepperNavProps {
  steps: StepperStep[]
  /** 0-based index of the current step. */
  current: number
}

/**
 * Horizontal numbered-step bar (dot + label + connecting line), styled after the 4-step wizard in `assets/`. The
 * ticket-purchase flow here uses 2 steps, not 4: a time pass (day/week/month) needs no "trip info" step, only a
 * product and a confirmation (UNI-75 Q11, Q12).
 */
export function StepperNav({ steps, current }: StepperNavProps) {
  return (
    <ol className="m-0 flex list-none items-center gap-0 p-0">
      {steps.map((step, index) => {
        const done = index < current
        const active = index === current
        const dotColor = done || active ? "var(--color-primary)" : "var(--color-border)"
        const textColor = active ? "var(--color-text)" : "var(--color-text-muted)"
        return (
          <li key={step.label} className="flex flex-1 items-center last:flex-none">
            <div className="flex items-center gap-2">
              <span
                className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-bold"
                style={{
                  backgroundColor: done ? "var(--color-primary)" : "var(--color-surface)",
                  border: `2px solid ${dotColor}`,
                  color: done ? "var(--color-text-inverse)" : textColor,
                }}
              >
                {done ? "✓" : index + 1}
              </span>
              <span className="whitespace-nowrap text-sm font-medium" style={{ color: textColor }}>
                {step.label}
              </span>
            </div>
            {index < steps.length - 1 ? (
              <span className="mx-3 h-px flex-1" style={{ backgroundColor: done ? "var(--color-primary)" : "var(--color-border)" }} />
            ) : null}
          </li>
        )
      })}
    </ol>
  )
}
