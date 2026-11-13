// A cell with a comma, a quote or a line break is wrapped in quotes and its quotes are doubled (RFC 4180).
function cell(value: string | number | null | undefined): string {
  // A text cell that starts with = + - or @ would run as a formula in a spreadsheet: a leading quote keeps it text.
  const text = value == null ? "" : typeof value === "string" && /^[=+\-@]/.test(value) ? `'${value}` : String(value)
  return /[",\r\n]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text
}

/** A header row and the rows as CSV text. Numbers stay the integers the API sent. No library (UNI-89 SPECS 4.11, CSV only). */
export function toCsv(headers: readonly string[], rows: ReadonlyArray<ReadonlyArray<string | number | null | undefined>>): string {
  return [headers.map(cell).join(","), ...rows.map((row) => row.map(cell).join(","))].join("\r\n")
}

/** Saves CSV text as a file, with a byte-order mark so Excel reads the Vietnamese letters. Browser only. */
export function downloadCsv(fileName: string, csv: string): void {
  const blob = new Blob(["﻿", csv], { type: "text/csv;charset=utf-8" })
  const url = URL.createObjectURL(blob)
  const link = document.createElement("a")
  link.href = url
  link.download = fileName
  link.click()
  URL.revokeObjectURL(url)
}
