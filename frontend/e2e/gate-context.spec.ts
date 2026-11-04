import { expect, test } from "@playwright/test"

/**
 * T7 — staff gate context form (UNI-71 Q6 a).
 * Mocks /auth/me + catalog so the run does not need a live Spring session.
 */
test.describe("Gate context", () => {
  test("T7 /gate shows title and four context selects for staff", async ({ page }) => {
    await page.route("**/api/v1/auth/me", async (route) => {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          code: 200,
          message: "OK",
          data: {
            userAccountId: "11111111-1111-4111-8111-111111111111",
            userType: "STAFF",
            email: "gate.demo@unipass.local",
            fullName: "Gate Demo",
            roles: ["OPERATOR_STAFF"],
            permissions: [],
            mustChangePassword: false,
          },
        }),
      })
    })

    await page.route("**/api/v1/routes", async (route) => {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          code: 200,
          message: "OK",
          data: [
            {
              routeId: 1,
              routeCode: "BUS_01",
              routeName: "Buýt demo 01",
              modeId: 1,
              routeKind: "BUS_CITY",
              isSubsidized: true,
              status: "ACTIVE",
            },
          ],
        }),
      })
    })

    await page.route("**/api/v1/stops", async (route) => {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          code: 200,
          message: "OK",
          data: [
            {
              stopId: 1,
              stopCode: "BUS_S01",
              stopName: "Buýt điểm lên",
              stopKind: "BUS_STOP",
              zoneCode: "OUTSIDE",
              status: "ACTIVE",
            },
          ],
        }),
      })
    })

    await page.route("**/api/v1/afc-devices", async (route) => {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          code: 200,
          message: "OK",
          data: [
            {
              deviceId: 1,
              deviceSerial: "BUS-VAL-DEMO-01",
              deviceType: "BUS_VALIDATOR",
              organizationId: 4,
              stopId: 1,
              status: "ACTIVE",
            },
          ],
        }),
      })
    })

    await page.setViewportSize({ width: 1280, height: 800 })
    await page.goto("/gate")

    await expect(page.getByRole("heading", { name: "Cổng soát vé" })).toBeVisible()
    await expect(page.getByLabel("Tuyến")).toBeVisible()
    await expect(page.getByLabel("Điểm dừng / ga")).toBeVisible()
    await expect(page.getByLabel("Chiều")).toBeVisible()
    await expect(page.getByLabel("Thiết bị AFC")).toBeVisible()
  })
})
