export type CsvPreview = { header: string[]; rows: string[][] }

/** Splits one CSV line on commas, honouring double quotes ("a,b" is one cell, "" is a quote). */
function splitLine(line: string): string[] {
  const cells: string[] = []
  let cell = ""
  let quoted = false
  for (let i = 0; i < line.length; i += 1) {
    const ch = line[i]
    if (quoted) {
      if (ch === '"' && line[i + 1] === '"') {
        cell += '"'
        i += 1
      } else if (ch === '"') {
        quoted = false
      } else {
        cell += ch
      }
    } else if (ch === '"') {
      quoted = true
    } else if (ch === ",") {
      cells.push(cell)
      cell = ""
    } else {
      cell += ch
    }
  }
  cells.push(cell)
  return cells
}

/** The header and every data row of a CSV text, only to look at (paged on the screen) before sending; the server still checks the whole file (SPECS 1.39). */
export function previewCsv(text: string): CsvPreview {
  const lines = text.replace(/^﻿/, "").split(/\r?\n/).filter((line) => line.trim() !== "")
  if (lines.length === 0) {
    return { header: [], rows: [] }
  }
  return { header: splitLine(lines[0]), rows: lines.slice(1).map(splitLine) }
}
