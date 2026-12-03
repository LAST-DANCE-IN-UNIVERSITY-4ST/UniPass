"use client"

import { useTranslation } from "../../lib/i18n/i18nContext"

export interface StepperStep {
  label: string
}

export interface StepperNavProps {
  steps: StepperStep[]
  /** 0-based index of the current step. */
  current: number
}

/**
 * Numbered purchase wizard steps. On narrow viewports each step is a column (label wraps); from `sm` up the bar is roomier.
 */
export function StepperNav({ steps, current }: StepperNavProps) {
  const { t } = useTranslation()
  const cols = steps.length
  return (
    <ol
      className="m-0 grid w-full list-none gap-0 p-0"
      style={{ gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))` }}
      aria-label={t("common.progressSteps", { fallback: "Tiến trình các bước" })}
    >
      {steps.map((step, index) => {
        const done = index < current
        const active = index === current
        const filled = done || active
        const last = index === steps.length - 1
        const textColor = active ? "var(--color-text)" : "var(--color-text-muted)"
        return (
          <li
            key={`${step.label}-${index}`}
            aria-current={active ? "step" : undefined}
            className="relative flex min-w-0 flex-col items-center px-0.5 text-center sm:px-1"
          >
            {last ? null : (
              <span
                aria-hidden
                className="absolute left-[calc(50%+0.875rem)] top-4 z-0 h-0.5 w-[calc(100%-1.75rem)] rounded-full bg-border sm:top-[1.125rem]"
              >
                <span
                  className="block h-full rounded-full bg-primary transition-all duration-300"
                  style={{ width: done ? "100%" : active ? "50%" : "0%" }}
                />
              </span>
            )}
            <span
              className="relative z-10 flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-bold sm:h-9 sm:w-9 sm:text-sm"
              style={{
                backgroundColor: filled ? "var(--color-primary)" : "var(--color-surface-muted)",
                border: filled ? "2px solid var(--color-primary)" : "2px solid var(--color-border)",
                color: filled ? "var(--color-text-inverse)" : "var(--color-text-muted)",
              }}
            >
              {done ? "✓" : index + 1}
            </span>
            <span
              className="mt-1.5 min-w-0 text-[11px] font-medium leading-snug sm:mt-2 sm:text-sm"
              style={{ color: textColor, fontWeight: active ? 700 : 500 }}
            >
              {step.label}
            </span>
          </li>
        )
      })}
    </ol>
  )
}