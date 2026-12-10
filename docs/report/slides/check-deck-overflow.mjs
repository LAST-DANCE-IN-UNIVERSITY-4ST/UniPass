#!/usr/bin/env node
/** Opens the deck at a laptop viewport, reports slides whose content overflows, and saves preview shots. */
import { mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import { chromium } from "playwright";

const __dir = dirname(fileURLToPath(import.meta.url));
const deck = pathToFileURL(join(__dir, "UniPass-tom-tat-bao-ve.html")).href;
const outDir = join(__dir, "preview");
mkdirSync(outDir, { recursive: true });

const browser = await chromium.launch({ channel: "chrome", headless: true });
const page = await browser.newPage({ viewport: { width: 1366, height: 768 } });
await page.goto(deck, { waitUntil: "networkidle" });

const total = await page.locator(".deck .slide").count();
const overflowing = [];
for (let i = 0; i < total; i++) {
  await page.waitForTimeout(1100);
  const over = await page.evaluate((idx) => {
    const body = document.querySelectorAll(".deck .slide")[idx].querySelector(".slide-body");
    return body ? body.scrollHeight - body.clientHeight : 0;
  }, i);
  if (over > 2) overflowing.push({ slide: i + 1, px: over });
  await page.screenshot({ path: join(outDir, `slide-${String(i + 1).padStart(2, "0")}.png`) });
  await page.keyboard.press("ArrowRight");
}
await browser.close();
console.log(JSON.stringify({ total, overflowing }, null, 2));
