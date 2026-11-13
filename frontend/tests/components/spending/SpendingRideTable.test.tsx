import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { SpendingRideTable } from "../../../src/features/spending/components/SpendingRideTable"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import type { RideHistory } from "../../../src/types/ride"

const RIDE: RideHistory = {
  rideId: 9,
  routeCode: "08A",
  routeName: "Tuyến 08A",
  mode: "BUS",
  originStopName: "Mỹ Đình",
  originStopCode: null,
  originLatitude: null,
  originLongitude: null,
  destinationStopName: "Cầu Giấy",
  destinationStopCode: null,
  destinationLatitude: null,
  destinationLongitude: null,
  boardedAt: "2026-11-13T00:42:00Z",
  alightedAt: "2026-11-13T01:05:00Z",
  distanceM: 6_000,
  fareAmountVnd: 5_700,
  heldAmountVnd: null,
  paymentClass: "ELECTRONIC",
  coverageType: "STORED_VALUE",
  status: "COMPLETED",
}

vi.mock("../../../src/services/rideService", () => ({
  listMyRides: async () => ({ page: 0, size: 10, totalElements: 1, totalPages: 1, items: [RIDE] }),
}))
vi.mock("../../../src/services/networkCatalogService", () => ({ listRoutes: async () => [], fetchRouteStopSequence: async () => ({ stops: [] }) }))
vi.mock("../../../src/features/gate/components/RouteMap", () => ({ RouteMap: () => null }))

function table() {
  return (
    <I18nProvider>
      <SpendingRideTable query={{ from: "2026-11-01T00:00:00+07:00" }} />
    </I18nProvider>
  )
}

beforeEach(() => {
  vi.restoreAllMocks()
})

describe("SpendingRideTable (UNI-89 4.8)", () => {
  it("T43 a row opens the detail of that ride", async () => {
    render(table())
    fireEvent.click(await screen.findByRole("button", { name: "Xem chi tiết" }))

    expect(await screen.findByText("Chi tiết chuyến đi")).toBeTruthy()
  })

  it("T44 Export CSV saves a file with the header and one line for the ride, the fare as the integer the API sent", async () => {
    const createObjectURL = vi.fn(() => "blob:csv")
    vi.stubGlobal("URL", { ...URL, createObjectURL, revokeObjectURL: vi.fn() })
    const click = vi.spyOn(HTMLAnchorElement.prototype, "click").mockImplementation(() => {})
    render(table())
    fireEvent.click(await screen.findByRole("button", { name: /Xuất CSV/ }))

    await waitFor(() => expect(click).toHaveBeenCalled())
    const blob = (createObjectURL.mock.calls[0] as unknown as [Blob])[0]
    const text = await blob.text()
    expect(text).toContain("rideId,boardedAt")
    expect(text).toContain(",5700,")
  })
})
