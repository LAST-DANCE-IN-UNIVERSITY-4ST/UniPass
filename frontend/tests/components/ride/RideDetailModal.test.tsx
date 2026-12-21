import { render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { RideDetailModal } from "../../../src/features/ride/components/RideHistoryList"
import { I18nProvider, translate } from "../../../src/lib/i18n/i18nContext"
import type { RideHistory } from "../../../src/types/ride"

const mapProps: Array<{ vehicle?: { latitude: number; longitude: number } | null }> = []
vi.mock("../../../src/features/gate/components/RouteMap", () => ({
  RouteMap: (props: { vehicle?: { latitude: number; longitude: number } | null }) => {
    mapProps.push(props)
    return <div data-testid="route-map" />
  },
}))
vi.mock("../../../src/services/networkCatalogService", () => ({
  listRoutes: async () => [{ routeId: 1, routeCode: "08A", routeName: "Tuyến 08A", modeId: 1, routeKind: "BUS_CITY", isSubsidized: false, status: "ACTIVE" }],
  fetchRouteStopSequence: async () => ({
    routeId: 1,
    routeCode: "08A",
    routeName: "Tuyến 08A",
    routeVariantId: 1,
    directionCode: "OUT",
    stops: [
      { seqNo: 1, stopId: 1, stopCode: "S1", stopName: "Mỹ Đình", zoneCode: "OUTSIDE", cumulativeDistanceM: 0, segmentDistanceM: 0, latitude: 21.0, longitude: 105.0, terminal: true },
      { seqNo: 2, stopId: 2, stopCode: "S2", stopName: "Cầu Giấy", zoneCode: "OUTSIDE", cumulativeDistanceM: 3000, segmentDistanceM: 3000, latitude: 21.0, longitude: 105.1, terminal: false },
      { seqNo: 3, stopId: 3, stopCode: "S3", stopName: "Cuối tuyến", zoneCode: "OUTSIDE", cumulativeDistanceM: 6000, segmentDistanceM: 3000, latitude: 21.0, longitude: 105.2, terminal: true },
    ],
  }),
}))

const BASE: RideHistory = {
  rideId: 9,
  routeCode: "08A",
  routeName: "Tuyến 08A",
  mode: "BUS",
  originStopName: "Mỹ Đình",
  originStopCode: "S1",
  originLatitude: 21.0,
  originLongitude: 105.0,
  destinationStopName: "Cầu Giấy",
  destinationStopCode: "S2",
  destinationLatitude: 21.0,
  destinationLongitude: 105.1,
  boardedAt: "2026-11-13T00:42:00Z",
  alightedAt: "2026-11-13T01:05:00Z",
  distanceM: 6_500,
  fareAmountVnd: 5_700,
  heldAmountVnd: 9_750,
  paymentClass: "ELECTRONIC",
  coverageType: "STORED_VALUE",
  status: "COMPLETED",
}

function modal(ride: RideHistory | null) {
  return (
    <I18nProvider>
      <RideDetailModal ride={ride} tag="vi-VN" t={(key, options) => translate("vi", key, options)} onClose={() => {}} />
    </I18nProvider>
  )
}

beforeEach(() => {
  mapProps.length = 0
})

describe("RideDetailModal (UNI-89 C3, C1b)", () => {
  it.each([
    [3695, "3,7 km"],
    [850, "0,85 km"],
    [4, "< 0,01 km"],
    [0, "0 km"],
    [null, "Chưa có"],
  ] as const)("shows %s metres consistently in the timeline and distance field", async (distanceM, expected) => {
    render(modal({ ...BASE, distanceM }))

    expect(await screen.findAllByText(expected)).toHaveLength(2)
  })

  it("T46 a finished ride shows the timeline from boarding to the fare", async () => {
    render(modal(BASE))

    expect(await screen.findByText("Mỹ Đình")).toBeTruthy()
    expect(screen.getAllByText("Cầu Giấy").length).toBeGreaterThan(0)
    expect(screen.getAllByText("5.700đ").length).toBeGreaterThan(0)
    expect(screen.getAllByText("Cước đã ghi nhận").length).toBeGreaterThan(0)
  })

  it("T47 a ride closed as EXIT_INFERRED says no tap-out was recorded", async () => {
    render(modal({ ...BASE, status: "EXIT_INFERRED", destinationStopName: null, alightedAt: null }))

    expect(await screen.findByText("Không ghi nhận lượt quẹt xuống; hệ thống tự đóng chuyến.")).toBeTruthy()
  })

  it("T50 an open ride shows an estimated vehicle on the map and says it is not the real position", async () => {
    render(modal({ ...BASE, status: "OPEN", alightedAt: null, destinationStopName: null, destinationStopCode: null, fareAmountVnd: null }))

    expect(await screen.findByText("Vị trí ước tính, không phải vị trí xe thật.")).toBeTruthy()
    expect(mapProps.some((props) => props.vehicle != null)).toBe(true)
  })

  it("T51 after the tap-out the vehicle stands at the alighting stop", async () => {
    const open = { ...BASE, status: "OPEN" as const, alightedAt: null, destinationStopName: null, destinationStopCode: null, fareAmountVnd: null }
    const { rerender } = render(modal(open))
    await screen.findByText("Vị trí ước tính, không phải vị trí xe thật.")

    rerender(modal(BASE))

    await waitFor(() => {
      expect(mapProps[mapProps.length - 1].vehicle).toEqual({ latitude: 21.0, longitude: 105.1 })
    })
  })

  it("a ride that was never open in this view shows no vehicle", async () => {
    render(modal(BASE))
    await screen.findByText("Mỹ Đình")

    expect(mapProps.every((props) => props.vehicle == null)).toBe(true)
    expect(screen.queryByText("Vị trí ước tính, không phải vị trí xe thật.")).toBeNull()
  })
})
