"use client"

import { useCallback, useMemo, useRef, useState, type ReactNode, type ThHTMLAttributes } from "react"

export const MIN_TABLE_COL_WIDTH = 96

export function ResizableHeaderCell({
  width,
  onResize,
  children,
  ...rest
}: {
  width?: number
  onResize?: (next: number) => void
  children?: ReactNode
} & ThHTMLAttributes<HTMLTableCellElement>) {
  const startX = useRef(0)
  const startWidth = useRef(0)

  return (
    <th {...rest} style={{ ...rest.style, width, position: "relative", overflow: "visible", verticalAlign: "top" }}>
      {children}
      {onResize ? (
        <span
          role="separator"
          aria-orientation="vertical"
          aria-label="Resize column"
          className="absolute top-0 right-0 z-10 h-full w-1.5 cursor-col-resize touch-none select-none hover:bg-primary/30"
          onClick={(event) => event.stopPropagation()}
          onMouseDown={(event) => {
            event.preventDefault()
            event.stopPropagation()
            startX.current = event.clientX
            startWidth.current = width ?? MIN_TABLE_COL_WIDTH
            const onMove = (move: MouseEvent) => {
              onResize(Math.max(MIN_TABLE_COL_WIDTH, startWidth.current + move.clientX - startX.current))
            }
            const onUp = () => {
              document.removeEventListener("mousemove", onMove)
              document.removeEventListener("mouseup", onUp)
            }
            document.addEventListener("mousemove", onMove)
            document.addEventListener("mouseup", onUp)
          }}
        />
      ) : null}
    </th>
  )
}

export function resizableColumnProps(width: number, onResize: (next: number) => void) {
  return {
    width,
    ellipsis: true as const,
    onHeaderCell: () => ({
      width,
      onResize,
    }),
  }
}

/** Fixed layout + horizontal scroll from column widths; user drag on header adjusts widths only. */
export function useResizableColumnWidths<T extends string>(defaults: Record<T, number>) {
  const [widths, setWidths] = useState(defaults)
  const setWidth = useCallback((key: T) => (next: number) => {
    setWidths((prev) => ({ ...prev, [key]: next }))
  }, [])
  const scrollX = useMemo(() => {
    let sum = 0
    for (const w of Object.values(widths) as number[]) sum += w
    return sum
  }, [widths])
  const tableLayout = useMemo(
    () =>
      ({
        tableLayout: "fixed" as const,
        components: { header: { cell: ResizableHeaderCell } },
      }) as const,
    [],
  )
  return { widths, setWidth, scrollX, tableLayout }
}