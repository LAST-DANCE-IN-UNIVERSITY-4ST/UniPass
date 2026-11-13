"use client"

import type { ReactNode } from "react"
import {
  ArrowDownOutlined,
  CarOutlined,
  RollbackOutlined,
  SwapOutlined,
  TagsOutlined,
} from "@ant-design/icons"
import type { LedgerEntryDto } from "../../../types/wallet"

const TONE: Record<"in" | "out" | "hold" | "neutral", string> = {
  in: "bg-primary-soft text-primary",
  out: "bg-surface-muted text-text",
  hold: "bg-warning-soft text-text",
  neutral: "bg-surface-muted text-text-muted",
}

function pick(entry: LedgerEntryDto): { icon: ReactNode; tone: keyof typeof TONE } {
  if (entry.cardKind === "TRIP") return { icon: <CarOutlined />, tone: entry.summaryCode === "HOLD_OPEN" ? "hold" : "out" }
  switch (entry.entryType) {
    case "TOPUP":
      return { icon: <ArrowDownOutlined />, tone: "in" }
    case "TICKET_PURCHASE":
      return { icon: <TagsOutlined />, tone: "out" }
    case "REFUND":
    case "FARE_RELEASE":
      return { icon: <RollbackOutlined />, tone: "in" }
    case "FARE_HOLD":
      return { icon: <CarOutlined />, tone: "hold" }
    case "FARE_CHARGE":
    case "SUPPLEMENT_CHARGE":
      return { icon: <CarOutlined />, tone: "out" }
    default:
      return { icon: <SwapOutlined />, tone: "neutral" }
  }
}

/** A round icon for a statement line: its shape says the kind, its tone says money in, money out or money held (UNI-89 S2). */
export function LedgerEntryIcon({ entry, size = "md" }: { entry: LedgerEntryDto; size?: "md" | "lg" }) {
  const { icon, tone } = pick(entry)
  const box = size === "lg" ? "h-14 w-14 text-2xl" : "h-10 w-10 text-lg"
  return (
    <span className={`inline-flex shrink-0 items-center justify-center rounded-full ${box} ${TONE[tone]}`} aria-hidden>
      {icon}
    </span>
  )
}
