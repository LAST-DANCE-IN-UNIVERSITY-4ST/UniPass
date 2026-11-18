"use client"

import { RightOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { ChainItem } from "../lib/journeyView"
import { BusIcon, MetroIcon, WalkIcon } from "./TransitIcons"

type RouteChainProps = {
  items: readonly ChainItem[]
}

/** The legs of a journey as a row of soft chips: walk › route › walk. Bus is amber and metro is green, as everywhere in the app. */
export function RouteChain({ items }: RouteChainProps) {
  const { t } = useTranslation()
  return (
    <ol className="m-0 flex list-none flex-wrap items-center gap-1.5 p-0">
      {items.map((item, index) => (
        <li key={index} className="flex items-center gap-1.5">
          {index > 0 ? <RightOutlined aria-hidden className="text-[0.65rem] text-text-muted" /> : null}
          {item.kind === "walk" ? (
            <span aria-hidden className="flex h-8 w-8 items-center justify-center rounded-full bg-surface-muted text-lg text-text-muted">
              <WalkIcon />
            </span>
          ) : (
            <span
              className={`flex h-8 items-center gap-1.5 rounded-full border px-3 text-sm font-semibold text-text ${
                item.kind === "metro" ? "border-primary-border bg-success-soft" : "border-bus bg-warning-soft"
              }`}
            >
              {item.kind === "metro" ? <MetroIcon className="text-base text-metro" /> : <BusIcon className="text-base text-warning" />}
              <span>{item.kind === "bus" ? t("journey.busChip", { fallback: "Bus {{code}}", code: item.code }) : item.code}</span>
            </span>
          )}
        </li>
      ))}
    </ol>
  )
}
