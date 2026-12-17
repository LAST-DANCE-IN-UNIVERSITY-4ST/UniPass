import { defineConfig, devices } from "@playwright/test";

/**
 * UniPass browser e2e. Only for T-rows when SPECS.md allows Playwright.
 * Vitest remains the default for screen tests with fakeApi.
 *
 * Run: npm run test:e2e  (or test:e2e:ui). JSON for test-report.mjs → test-results/playwright.json
 */
export default defineConfig({
  testDir: "./e2e",
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  reporter: [
    ["list"],
    ["json", { outputFile: "test-results/playwright.json" }],
    ["html", { open: "never" }],
  ],
  use: {
    // localhost (not 127.0.0.1): Next 16 blocks cross-origin HMR/dev from 127.0.0.1 by default.
    // Next may bind 3001 when 3000 is taken (another app). Override with PLAYWRIGHT_BASE_URL.
    baseURL: process.env.PLAYWRIGHT_BASE_URL ?? "http://localhost:3001",
    trace: "on-first-retry",
    screenshot: "only-on-failure",
    locale: "vi-VN",
    viewport: { width: 1920, height: 1080 },
    // Slow motions when headed so you can watch clicks (npm run test:e2e:headed).
    launchOptions: process.env.PW_HEADED_SLOW
      ? { slowMo: Number(process.env.PW_HEADED_SLOW) || 400 }
      : undefined,
  },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } }],
  // Prefer an already-running `npm run dev` (and real API when the T-row needs it).
  // Uncomment for production-like FE-only boot when PLAN says so:
  // webServer: {
  //   command: "npm run build && npm run start",
  //   url: "http://127.0.0.1:3000",
  //   reuseExistingServer: !process.env.CI,
  //   timeout: 180_000,
  // },
});
