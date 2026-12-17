/**
 * Export table data to CSV file with UTF-8 BOM so Excel opens Vietnamese characters cleanly.
 */

export function exportToCsv(filename: string, headers: string[], rows: (string | number)[][]): void {
  const processCell = (cell: string | number): string => {
    const str = cell === undefined || cell === null ? "" : String(cell)
    if (str.includes(",") || str.includes('"') || str.includes("\n")) {
      return `"${str.replace(/"/g, '""')}"`
    }
    return str
  }

  const csvContent =
    "\uFEFF" +
    [headers.map(processCell).join(","), ...rows.map((row) => row.map(processCell).join(","))].join("\r\n")

  const blob = new Blob([csvContent], { type: "text/csv;charset=utf-8;" })
  const url = URL.createObjectURL(blob)
  const link = document.createElement("a")
  link.setAttribute("href", url)
  link.setAttribute("download", filename.endsWith(".csv") ? filename : `${filename}.csv`)
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

