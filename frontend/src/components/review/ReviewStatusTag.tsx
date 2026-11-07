"use client"

import { Tag } from "antd"

type ReviewStatusTagProps = {
  status: string | null | undefined
}

/** Bold colored status for PENDING / APPROVED / REJECTED (staff + passenger). */
export function ReviewStatusTag({ status }: ReviewStatusTagProps) {
  const value = (status ?? "").toUpperCase()
  const color =
    value === "PENDING" ? "processing" : value === "APPROVED" ? "success" : value === "REJECTED" ? "error" : "default"
  return (
    <Tag color={color} className="!m-0 font-semibold">
      {value || "—"}
    </Tag>
  )
}
