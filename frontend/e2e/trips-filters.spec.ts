import { expect, test } from "@playwright/test"
import { json, stubPassengerApi } from "./helpers/passengerApi"

/** UNI-80 S3, S13: the old addresses move, and the ride history sends the filters the server reads. */
test.describe("Trips and old addresses", () => {
  test("S3 the old /history address lands on the history tab of /trips", async ({ page }) => {
    await stubPassengerApi(page, {
      "GET /rides/mine": (route) => json(route, { page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
    })

    await page.goto("/history")

    await page.waitForURL(/\/trips\?tab=history/)
    await expect(page.getByPlaceholder("Tìm tuyến hoặc điểm lên, điểm xuống")).toBeVisible()
  })

  test("S3 the old /card address lands on the home page", async ({ page }) => {
    await stubPassengerApi(page, { "GET /fare-media/mine": (route) => json(route, []) })

    await page.goto("/card")

    await page.waitForURL(/\/home$/)
    await expect(page.getByRole("heading", { name: "Trang chủ" })).toBeVisible()
  })

  test("S13 typing a route and choosing Metro send q and mode to /rides/mine", async ({ page }) => {
    const seen = await stubPassengerApi(page, {
      "GET /rides/mine": (route) => json(route, { page: 0, size: 10, totalElements: 0, totalPages: 0, items: [] }),
    })

    await page.goto("/trips?tab=history")
    await page.getByPlaceholder("Tìm tuyến hoặc điểm lên, điểm xuống").fill("cát linh")
    await page.getByText("Metro", { exact: true }).click()

    await expect.poll(() => seen.some((call) => /q=c%C3%A1t\+linh/.test(call) && call.includes("mode=METRO"))).toBe(true)
    await expect(page.getByText("Không có chuyến nào khớp bộ lọc")).toBeVisible()
  })
})
