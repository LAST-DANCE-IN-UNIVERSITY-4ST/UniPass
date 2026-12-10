#!/usr/bin/env node
/**
 * One-off captures for thesis summary slides. Uses seeded demo accounts; reads password from repo .env only.
 */
import { existsSync, mkdirSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { chromium } from "playwright";

const __dir = dirname(fileURLToPath(import.meta.url));
const outDir = join(__dir, "images");
const root = join(__dir, "..", "..", "..");

function loadEnv() {
  const file = join(root, ".env");
  if (!existsSync(file)) throw new Error(".env missing");
  for (const line of readFileSync(file, "utf8").split(/\r?\n/)) {
    const m = line.match(/^\s*([A-Z0-9_]+)\s*=\s*(.*?)\s*$/);
    if (!m || m[1] in process.env) continue;
    process.env[m[1]] = m[2].replace(/^(['"])(.*)\1$/, "$2");
  }
}

async function login(page, email, password) {
  await page.goto("/login", { waitUntil: "domcontentloaded" });
  await page.getByRole("heading", { name: /Đăng nhập hệ thống/i }).waitFor({ timeout: 60_000 });
  await page.getByRole("textbox", { name: "Email" }).fill(email);
  await page.getByRole("textbox", { name: "Mật khẩu" }).fill(password);
  await page.getByRole("button", { name: /^Đăng nhập$/i }).click();
  await page.waitForURL((url) => !url.pathname.includes("/login"), { timeout: 60_000 });
}

const MAILPIT = process.env.MAILPIT_URL ?? "http://127.0.0.1:8025";

async function waitForOtp(email, afterMs, timeoutMs = 30_000) {
  const deadline = Date.now() + timeoutMs;
  const want = email.trim().toLowerCase();
  while (Date.now() < deadline) {
    const list = await fetch(`${MAILPIT}/api/v1/messages`).then((r) => r.json());
    const candidates = (list.messages ?? []).filter((m) =>
      (m.To ?? []).some((t) => (t.Address ?? "").toLowerCase() === want),
    );
    for (const m of candidates) {
      const raw = await fetch(`${MAILPIT}/api/v1/message/${m.ID}`).then((r) => r.json());
      const created = Date.parse(String(raw.Created ?? raw.Date ?? 0));
      if (created && created + 2000 < afterMs) continue;
      const body = `${raw.Text ?? ""}\n${raw.HTML ?? ""}`;
      const match = body.match(/\b(\d{6})\b/);
      if (match) return match[1];
    }
    await new Promise((r) => setTimeout(r, 500));
  }
  throw new Error(`No OTP in Mailpit for ${email}`);
}

/** Staff demo account: email login + OTP from Mailpit. */
async function loginStaff(page, localPart) {
  const email = `${localPart}@${domain}`;
  const sentAt = Date.now();
  await page.goto("/login", { waitUntil: "domcontentloaded" });
  await page.getByRole("heading", { name: /Đăng nhập hệ thống/i }).waitFor({ timeout: 60_000 });
  await page.getByRole("textbox", { name: "Email" }).fill(email);
  await page.getByRole("textbox", { name: "Mật khẩu" }).fill(password);
  await page.getByRole("button", { name: /^Đăng nhập$/i }).click();
  const otp = page.locator(".ant-otp input").first();
  await otp.waitFor({ state: "visible", timeout: 60_000 });
  const code = await waitForOtp(email, sentAt);
  await otp.click();
  await page.keyboard.type(code);
  await page.getByRole("button", { name: /Xác nhận và đăng nhập/i }).click();
  await page.waitForFunction(() => !window.location.pathname.includes("/login"), null, {
    timeout: 60_000,
  });
}

loadEnv();
const baseURL = process.env.PLAYWRIGHT_BASE_URL ?? "http://localhost:3000";
const domain = process.env.SEED_STAFF_EMAIL_DOMAIN ?? "unipass.local";
const password = process.env.SEED_STAFF_PASSWORD;
if (!password) throw new Error("SEED_STAFF_PASSWORD missing in .env");

mkdirSync(outDir, { recursive: true });

const browser = await chromium.launch({ channel: "chrome", headless: true });
const shots = [];

try {
  const paxCtx = await browser.newContext({
    baseURL,
    viewport: { width: 1280, height: 800 },
    locale: "vi-VN",
  });
  const pax = await paxCtx.newPage();
  await login(pax, `pax02@${domain}`, password);
  await pax.goto("/home");
  await pax.waitForLoadState("networkidle");
  const home = join(outDir, "ui-home.png");
  await pax.screenshot({ path: home, fullPage: false });
  shots.push(home);

  await pax.goto("/wallet");
  await pax.waitForLoadState("networkidle");
  const wallet = join(outDir, "ui-wallet.png");
  await pax.screenshot({ path: wallet, fullPage: false });
  shots.push(wallet);

  await pax.goto("/trips");
  await pax.waitForLoadState("networkidle");
  const trips = join(outDir, "ui-trips.png");
  await pax.screenshot({ path: trips, fullPage: false });
  shots.push(trips);
  await paxCtx.close();

  const staffCtx = await browser.newContext({
    baseURL,
    viewport: { width: 1280, height: 800 },
    locale: "vi-VN",
  });
  const staff = await staffCtx.newPage();
  await loginStaff(staff, "fmc.clearing-operator");
  await staff.goto("/settlement");
  await staff.waitForLoadState("networkidle");
  const clearing = join(outDir, "ui-clearing.png");
  await staff.screenshot({ path: clearing, fullPage: false });
  shots.push(clearing);
  await staffCtx.close();
} finally {
  await browser.close();
}

console.log(JSON.stringify({ baseURL, shots }, null, 2));