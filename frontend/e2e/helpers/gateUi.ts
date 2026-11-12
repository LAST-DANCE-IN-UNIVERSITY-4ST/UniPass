import { expect, type Page } from "@playwright/test"
import { createEvidenceRun, shotHighlighted } from "./evidenceShot"

async function pickAntSelect(page: Page, label: RegExp, optionPattern: RegExp) {
  const field = page.getByLabel(label)
  await field.click()
  const search = page.locator(".ant-select-dropdown:not(.ant-select-dropdown-hidden) input").first()
  if (await search.isVisible().catch(() => false)) {
    const hint = optionPattern.source.replace(/[\\^$*+?.()|[\]{}]/g, "").split("|")[0] ?? ""
    if (hint) await search.fill(hint.slice(0, 12))
  }
  const opt = page.locator(".ant-select-dropdown:not(.ant-select-dropdown-hidden) .ant-select-item-option").filter({
    hasText: optionPattern,
  }).first()
  await expect(opt).toBeVisible({ timeout: 15_000 })
  await opt.click()
}

/** Staff /gate: pick route, stop index, paste QR, submit. */
export async function gatePasteTap(
  page: Page,
  opts: {
    caseId: string
    stepPrefix: string
    routeHint: RegExp
    stopIndex: number
    qrCode: string
    expectAlight?: boolean
    /** Stay on the current /gate page (needed so BOARD→ALIGHT session is kept). */
    reusePage?: boolean
  },
) {
  const dir = createEvidenceRun(opts.caseId)
  if (!opts.reusePage) {
    await page.goto("/gate")
    await expect(page.getByRole("heading", { name: /Cổng soát vé/i })).toBeVisible({ timeout: 20_000 })
    await pickAntSelect(page, /^Tuyến$/i, opts.routeHint)
  } else if (opts.expectAlight) {
    const back = page.getByRole("button", { name: /Quay lại quẹt xuống/i })
    if (await back.isVisible().catch(() => false)) {
      await back.click()
    }
    await expect(page.getByText(/Quẹt xuống|Đã quẹt lên/i).first()).toBeVisible({ timeout: 10_000 })
  }

  const stopCombo = page.getByRole("combobox", { name: /Điểm dừng|Điểm xuống|ga/i })
  await stopCombo.click()
  const stopOpts = page.locator(
    ".ant-select-dropdown:not(.ant-select-dropdown-hidden) .ant-select-item-option",
  )
  await expect(stopOpts.first()).toBeVisible({ timeout: 15_000 })
  const outside = stopOpts.filter({ hasText: /OUTSIDE/i })
  const countOutside = await outside.count()
  if (countOutside > opts.stopIndex) {
    await outside.nth(opts.stopIndex).click()
  } else {
    await stopOpts.nth(opts.stopIndex).click()
  }

  const qrBox = page.getByLabel(/Mã QR hành khách/i)
  if (!(await qrBox.isVisible().catch(() => false))) {
    await page.getByRole("button", { name: /Dán mã/i }).click({ force: true })
  }
  await expect(qrBox).toBeVisible({ timeout: 15_000 })
  await shotHighlighted(page, dir, `${opts.stepPrefix}-paste`, [
    { locator: qrBox, shape: "rect" },
    { locator: page.getByRole("button", { name: /Gửi quẹt/i }), shape: "rect" },
  ])
  await qrBox.fill(opts.qrCode)
  const tapResp = page.waitForResponse(
    (r) => r.url().includes("/taps") && r.request().method() === "POST",
    { timeout: 20_000 },
  )
  await page.getByRole("button", { name: /Gửi quẹt/i }).click()
  const resp = await tapResp
  const bodyText = await resp.text()
  if (!resp.ok()) {
    throw new Error(`Tap HTTP ${resp.status()}: ${bodyText}`)
  }
  let allowed = true
  try {
    const json = JSON.parse(bodyText) as { data?: { allowed?: boolean; message?: string } }
    if (json.data && json.data.allowed === false) {
      allowed = false
    }
  } catch {
    /* ignore */
  }
  if (!allowed) {
    throw new Error(`Tap rejected: ${bodyText}`)
  }
  await expect(page.locator(".ant-alert-error")).toHaveCount(0)
  await shotHighlighted(page, dir, `${opts.stepPrefix}-result`, [
    { locator: page.locator(".ant-alert, .shadow-card").first(), shape: "rect", pad: 4 },
  ])
  return dir
}
