"use client"

import { Button, Drawer } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { SystemLogRow } from "../../../types/systemLog"
import { parseLogMessage, type LogBlock } from "../logMessage"

export interface LogDetailDrawerProps {
  row: SystemLogRow | null
  timeLabel: string
  onClose: () => void
}

/** Full field tables for one log row. The list itself stays a one-line summary. */
export function LogDetailDrawer({ row, timeLabel, onClose }: LogDetailDrawerProps) {
  const { t } = useTranslation()
  const parsed = row ? parseLogMessage(row.message) : null

  return (
    <Drawer
      title={t("logs.detailTitle", { fallback: "Chi tiết nhật ký" })}
      open={row != null}
      onClose={onClose}
      destroyOnHidden
      size="min(1080px, 100vw)"
      footer={
        <div className="flex justify-end pb-[max(0px,env(safe-area-inset-bottom))]">
          <Button type="primary" onClick={onClose}>
            {t("logs.detailClose", { fallback: "Đóng" })}
          </Button>
        </div>
      }
    >
      {row && parsed ? (
        <div className="flex flex-col gap-5">
          <p className="text-sm text-text-muted">
            {timeLabel} · {row.logLevel} · {row.serviceName}.{row.methodName}
          </p>
          {parsed.headline ? <p className="text-base font-semibold text-text">{parsed.headline}</p> : null}
          {parsed.actor.length > 0 ? (
            <FieldTable
              title={t("logs.actor", { fallback: "Người thực hiện" })}
              rows={parsed.actor.map((field) => [field.name, field.value])}
              fieldLabel={t("logs.field", { fallback: "Trường" })}
              valueLabel={t("logs.value", { fallback: "Giá trị" })}
              hiddenLabel={t("logs.hidden", { fallback: "Đã ẩn" })}
              beforeLabel={t("logs.before", { fallback: "trước đó" })}
            />
          ) : null}
          {parsed.blocks.map((block, index) => (
            <LogBlockTable
              key={`${block.title}-${index}`}
              block={block}
              fieldLabel={t("logs.field", { fallback: "Trường" })}
              valueLabel={t("logs.value", { fallback: "Giá trị" })}
              hiddenLabel={t("logs.hidden", { fallback: "Đã ẩn" })}
              beforeLabel={t("logs.before", { fallback: "trước đó" })}
              countLabel={t("logs.rowCount", { count: block.rows.length, fallback: "{{count}} dòng" })}
            />
          ))}
        </div>
      ) : null}
    </Drawer>
  )
}

function LogBlockTable({
  block,
  fieldLabel,
  valueLabel,
  hiddenLabel,
  beforeLabel,
  countLabel,
}: {
  block: LogBlock
  fieldLabel: string
  valueLabel: string
  hiddenLabel: string
  beforeLabel: string
  countLabel: string
}) {
  if (block.kind === "fields") {
    return (
      <FieldTable
        title={block.title}
        rows={block.rows}
        fieldLabel={fieldLabel}
        valueLabel={valueLabel}
        hiddenLabel={hiddenLabel}
        beforeLabel={beforeLabel}
      />
    )
  }
  return (
    <section className="flex flex-col gap-2">
      <h3 className="text-sm font-semibold text-text">
        {block.title}
        <span className="ml-2 font-normal text-text-muted">{countLabel}</span>
      </h3>
      <div className="max-h-[70vh] overflow-auto rounded-xl border border-border">
        <table className="w-full min-w-max border-collapse text-left text-sm">
          <thead>
            <tr>
              {block.columns.map((column) => (
                <th
                  key={column}
                  className="sticky top-0 z-10 border-b border-border bg-surface-muted px-3 py-2 font-mono text-xs font-semibold text-text-muted"
                >
                  {column}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {block.rows.map((cells, rowIndex) => (
              <tr key={rowIndex} className="odd:bg-surface even:bg-surface-muted">
                {cells.map((cell, cellIndex) => (
                  <td key={`${block.columns[cellIndex]}-${rowIndex}`} className="max-w-64 border-b border-border px-3 py-2 align-top">
                    <CellValue value={cell} hiddenLabel={hiddenLabel} beforeLabel={beforeLabel} />
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  )
}

function FieldTable({
  title,
  rows,
  fieldLabel,
  valueLabel,
  hiddenLabel,
  beforeLabel,
}: {
  title: string
  rows: string[][]
  fieldLabel: string
  valueLabel: string
  hiddenLabel: string
  beforeLabel: string
}) {
  return (
    <section className="flex flex-col gap-2">
      <h3 className="text-sm font-semibold text-text">{title}</h3>
      <div className="overflow-hidden rounded-xl border border-border">
        <table className="w-full border-collapse text-left text-sm">
          <thead>
            <tr className="bg-surface-muted">
              <th className="w-48 border-b border-border px-3 py-2 text-xs font-semibold text-text-muted">{fieldLabel}</th>
              <th className="border-b border-border px-3 py-2 text-xs font-semibold text-text-muted">{valueLabel}</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr key={row[0]} className="odd:bg-surface even:bg-surface-muted">
                <th className="border-b border-border px-3 py-2 align-top font-mono text-xs font-medium text-text">{row[0]}</th>
                <td className="border-b border-border px-3 py-2 align-top">
                  <CellValue value={row[1] ?? ""} hiddenLabel={hiddenLabel} beforeLabel={beforeLabel} />
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  )
}

function CellValue({ value, hiddenLabel, beforeLabel }: { value: string; hiddenLabel: string; beforeLabel: string }) {
  if (!value || value === "null") return <span className="text-text-muted">—</span>
  if (value === "<đã ẩn>") {
    return <span className="inline-flex rounded-full bg-surface-muted px-2 py-0.5 text-xs text-text-muted">{hiddenLabel}</span>
  }
  const mark = " (trước đó "
  const at = value.indexOf(mark)
  if (at >= 0 && value.endsWith(")")) {
    return (
      <span>
        <span className="font-medium text-text">{value.slice(0, at)}</span>
        <span className="mt-0.5 block text-xs text-text-muted">
          {beforeLabel} {value.slice(at + mark.length, -1)}
        </span>
      </span>
    )
  }
  return <span className="break-words text-text">{value}</span>
}
