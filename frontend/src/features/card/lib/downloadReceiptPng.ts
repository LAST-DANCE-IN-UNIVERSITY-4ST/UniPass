export interface ReceiptImageRow {
  label: string
  value: string
}

export interface ReceiptImageInput {
  brand: string
  title: string
  subtitle: string
  amountLabel: string
  amountText: string
  statusText: string
  rows: ReceiptImageRow[]
  footer: string
  fileName: string
}

const WIDTH = 720
const SCALE = 2
const PAD = 48
const ROW_HEIGHT = 52

// Colors come from the design tokens on :root, so the saved image matches the screen in both themes.
function token(name: string, fallback: string): string {
  const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
  return value || fallback
}

function fitText(ctx: CanvasRenderingContext2D, text: string, maxWidth: number): string {
  if (ctx.measureText(text).width <= maxWidth) return text
  let cut = text
  while (cut.length > 1 && ctx.measureText(`${cut}…`).width > maxWidth) cut = cut.slice(0, -1)
  return `${cut}…`
}

/** Draws the receipt on a canvas and returns it as a PNG blob. Browser only. */
export function renderReceiptPng(input: ReceiptImageInput): Promise<Blob> {
  const height = 330 + input.rows.length * ROW_HEIGHT + 130
  const canvas = document.createElement("canvas")
  canvas.width = WIDTH * SCALE
  canvas.height = height * SCALE
  const ctx = canvas.getContext("2d")
  if (!ctx) return Promise.reject(new Error("canvas unavailable"))
  ctx.scale(SCALE, SCALE)

  const surface = token("--color-surface", "white")
  const text = token("--color-text", "black")
  const muted = token("--color-text-muted", "gray")
  const border = token("--color-border", "lightgray")
  const primary = token("--color-primary", "green")
  const success = token("--color-success", "green")

  ctx.fillStyle = surface
  ctx.fillRect(0, 0, WIDTH, height)
  ctx.strokeStyle = border
  ctx.lineWidth = 2
  ctx.strokeRect(1, 1, WIDTH - 2, height - 2)

  ctx.textBaseline = "alphabetic"
  ctx.textAlign = "center"
  ctx.fillStyle = primary
  ctx.font = "700 30px sans-serif"
  ctx.fillText(input.brand, WIDTH / 2, 70)

  ctx.fillStyle = text
  ctx.font = "700 26px sans-serif"
  ctx.fillText(input.title, WIDTH / 2, 120)
  ctx.fillStyle = muted
  ctx.font = "400 18px sans-serif"
  ctx.fillText(input.subtitle, WIDTH / 2, 150)

  ctx.fillStyle = muted
  ctx.font = "400 18px sans-serif"
  ctx.fillText(input.amountLabel, WIDTH / 2, 205)
  ctx.fillStyle = success
  ctx.font = "700 52px sans-serif"
  ctx.fillText(input.amountText, WIDTH / 2, 262)
  ctx.fillStyle = muted
  ctx.font = "600 18px sans-serif"
  ctx.fillText(input.statusText, WIDTH / 2, 295)

  ctx.strokeStyle = border
  ctx.lineWidth = 2
  ctx.setLineDash([8, 8])
  ctx.beginPath()
  ctx.moveTo(PAD, 318)
  ctx.lineTo(WIDTH - PAD, 318)
  ctx.stroke()
  ctx.setLineDash([])

  let y = 318 + 38
  input.rows.forEach((row) => {
    ctx.textAlign = "left"
    ctx.fillStyle = muted
    ctx.font = "400 18px sans-serif"
    ctx.fillText(row.label, PAD, y)
    ctx.textAlign = "right"
    ctx.fillStyle = text
    ctx.font = "600 19px sans-serif"
    ctx.fillText(fitText(ctx, row.value, WIDTH - PAD * 2 - 190), WIDTH - PAD, y)
    y += ROW_HEIGHT
  })

  ctx.strokeStyle = border
  ctx.setLineDash([8, 8])
  ctx.beginPath()
  ctx.moveTo(PAD, y - 18)
  ctx.lineTo(WIDTH - PAD, y - 18)
  ctx.stroke()
  ctx.setLineDash([])
  ctx.textAlign = "center"
  ctx.fillStyle = muted
  ctx.font = "400 16px sans-serif"
  ctx.fillText(input.footer, WIDTH / 2, y + 22)

  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error("png failed"))), "image/png")
  })
}

/** Saves the receipt as a PNG file through a temporary link. */
export async function downloadReceiptPng(input: ReceiptImageInput): Promise<void> {
  const blob = await renderReceiptPng(input)
  const url = URL.createObjectURL(blob)
  const link = document.createElement("a")
  link.href = url
  link.download = input.fileName
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
}
