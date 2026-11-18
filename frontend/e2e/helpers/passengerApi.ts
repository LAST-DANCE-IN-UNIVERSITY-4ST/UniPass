import type { Page, Route } from "@playwright/test"

export const ACCOUNT_ID = "22222222-2222-4222-8222-222222222222"

type Handler = (route: Route, url: URL) => Promise<void> | void

export function json(route: Route, data: unknown, status = 200): Promise<void> {
  return route.fulfill({
    status,
    contentType: "application/json",
    body: JSON.stringify({ code: status, message: "OK", data }),
  })
}

/**
 * Answers every /api/v1 call of a passenger screen from memory, so the run needs no live Spring session.
 * `extra` handlers win over the defaults; a call nobody handles answers a null body.
 */
export async function stubPassengerApi(page: Page, extra: Record<string, Handler> = {}): Promise<string[]> {
  const seen: string[] = []
  await page.context().addCookies([{ name: "XSRF-TOKEN", value: "e2e-csrf", url: "http://localhost:3000" }])
  await page.route("**/api/v1/**", async (route) => {
    const url = new URL(route.request().url())
    const key = `${route.request().method()} ${url.pathname.replace("/api/v1", "")}`
    seen.push(`${key}${url.search}`)
    const handler = extra[key]
    if (handler) return handler(route, url)
    if (key === "GET /auth/me") {
      return json(route, {
        userAccountId: "11111111-1111-4111-8111-111111111111",
        userType: "PASSENGER",
        email: "pax.e2e@unipass.local",
        fullName: "Hành khách E2E",
        roles: [],
        permissions: [],
        mustChangePassword: false,
      })
    }
    if (key === "GET /transit-accounts/mine") {
      return json(route, { transitAccountId: ACCOUNT_ID, accountType: "STORED_VALUE", status: "ACTIVE" })
    }
    if (key === `GET /wallets/${ACCOUNT_ID}/balance`) {
      return json(route, {
        transitAccountId: ACCOUNT_ID,
        balanceVnd: 150_000,
        openHoldVnd: 0,
        postedAmountVnd: null,
        overdraftLimitVnd: 0,
        updatedAt: "2026-11-11T03:00:00Z",
        ledgerEntryId: null,
        topUpChannel: "GATEWAY_SANDBOX",
      })
    }
    if (key === `GET /wallets/${ACCOUNT_ID}/pin`) return json(route, { pinSet: true, lockedUntil: null })
    return json(route, null)
  })
  return seen
}
