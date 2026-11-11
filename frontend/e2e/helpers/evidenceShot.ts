import fs from "node:fs"
import path from "node:path"
import type { Locator, Page } from "@playwright/test"

/** `docs/testing/evidence/` — cùng cấp với file TC markdown. */
export const EVIDENCE_ROOT = path.resolve(__dirname, "../../../docs/testing/evidence")

const OVERLAY_ATTR = "data-pw-evidence-ring"

function stamp(): string {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, "0")
  return (
    `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}` +
    `-${pad(d.getHours())}${pad(d.getMinutes())}${pad(d.getSeconds())}`
  )
}

/** Một thư mục / lần chạy: `docs/testing/evidence/<caseId>-<timestamp>/` */
export function createEvidenceRun(caseId: string): string {
  const dir = path.join(EVIDENCE_ROOT, `${caseId}-${stamp()}`)
  fs.mkdirSync(dir, { recursive: true })
  return dir
}

type RingShape = "oval" | "rect"

type HighlightTarget = {
  locator: Locator
  /** oval = khoanh tròn/elip đỏ; rect = khung đỏ bo góc (nút dài). */
  shape?: RingShape
  /** Padding quanh bounding box (px). */
  pad?: number
}

async function clearRings(page: Page) {
  await page.evaluate((attr) => {
    document.querySelectorAll(`[${attr}]`).forEach((el) => el.remove())
  }, OVERLAY_ATTR)
}

/** Vẽ khoanh đỏ fixed overlay lên các locator (theo viewport). */
async function paintRings(page: Page, targets: HighlightTarget[]) {
  await clearRings(page)
  const boxes: Array<{ x: number; y: number; w: number; h: number; shape: RingShape; pad: number }> =
    []
  for (const target of targets) {
    const box = await target.locator.boundingBox()
    if (!box || box.width < 1 || box.height < 1) continue
    boxes.push({
      x: box.x,
      y: box.y,
      w: box.width,
      h: box.height,
      shape: target.shape ?? "oval",
      pad: target.pad ?? 8,
    })
  }
  if (boxes.length === 0) return

  await page.evaluate(
    ({ boxes: next, attr }) => {
      for (const b of next) {
        const el = document.createElement("div")
        el.setAttribute(attr, "1")
        const pad = b.pad
        const left = Math.max(0, b.x - pad)
        const top = Math.max(0, b.y - pad)
        const width = b.w + pad * 2
        const height = b.h + pad * 2
        Object.assign(el.style, {
          position: "fixed",
          left: `${left}px`,
          top: `${top}px`,
          width: `${width}px`,
          height: `${height}px`,
          border: "3px solid #e11d48",
          borderRadius: b.shape === "oval" ? "50%" : "12px",
          boxShadow: "0 0 0 3px rgba(225, 29, 72, 0.35)",
          pointerEvents: "none",
          zIndex: "2147483647",
          boxSizing: "border-box",
        } as Partial<CSSStyleDeclaration>)
        document.documentElement.appendChild(el)
      }
    },
    { boxes, attr: OVERLAY_ATTR },
  )
}

/** Chụp full page (không khoanh). */
export async function shot(page: Page, dir: string, step: string): Promise<string> {
  const file = path.join(dir, `${step}.png`)
  await page.screenshot({ path: file, fullPage: true })
  return file
}

/**
 * Khoanh đỏ các control chủ chốt rồi chụp evidence (deliverable).
 * Overlay bị gỡ sau khi chụp để không ảnh hưởng click tiếp theo.
 */
export async function shotHighlighted(
  page: Page,
  dir: string,
  step: string,
  targets: HighlightTarget[],
): Promise<string> {
  await paintRings(page, targets)
  // Cho layout/paint kịp 1 frame
  await page.waitForTimeout(80)
  try {
    return await shot(page, dir, step)
  } finally {
    await clearRings(page)
  }
}
