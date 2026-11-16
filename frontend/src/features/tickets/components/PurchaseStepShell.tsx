import type { ComponentType, ReactNode } from "react"

type Props = {
  icon: ComponentType<{ className?: string }>
  title: string
  subtitle?: string
  children: ReactNode
  /** Buttons, shown centered under the content. */
  footer?: ReactNode
}

/**
 * The one frame of every step of buying a ticket (pick, citizen ID, fare concession, face photos, confirm): a round icon, the title,
 * one line of help, the content in the middle of the card, the actions centered. Keeps the five steps looking alike (UNI-90).
 */
export function PurchaseStepShell({ icon: Icon, title, subtitle, children, footer }: Props) {
  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-5">
      <div className="flex flex-col items-center gap-2 text-center">
        <span className="flex h-14 w-14 items-center justify-center rounded-full bg-primary-soft text-2xl text-primary">
          <Icon aria-hidden />
        </span>
        <h2 className="m-0 text-lg font-bold text-text sm:text-xl">{title}</h2>
        {subtitle ? <p className="m-0 max-w-xl text-sm leading-relaxed text-text-muted">{subtitle}</p> : null}
      </div>
      {children}
      {footer ? <div className="flex flex-wrap justify-center gap-3">{footer}</div> : null}
    </div>
  )
}
