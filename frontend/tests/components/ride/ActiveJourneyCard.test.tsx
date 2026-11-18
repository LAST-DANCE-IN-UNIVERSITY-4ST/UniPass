import { render, screen } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { ActiveJourneyCard } from "../../../src/features/card/components/PassengerJourneyCards"
import type { RideHistory } from "../../../src/types/ride"

const OPEN_RIDE: RideHistory = {
  rideId: 7,
  routeCode: "08A",
  routeName: "Tuyến 08A",
  mode: "BUS",
  originStopName: "Bến xe Mỹ Đình",
  originStopCode: null,
  originLatitude: null,
  originLongitude: null,
  destinationStopName: null,
  destinationStopCode: null,
  destinationLatitude: null,
  destinationLongitude: null,
  boardedAt: "2026-11-13T00:42:00Z",
  alightedAt: null,
  distanceM: null,
  fareAmountVnd: null,
  heldAmountVnd: 9_750,
  paymentClass: "ELECTRONIC",
  coverageType: "STORED_VALUE",
  status: "OPEN",
}

describe("ActiveJourneyCard (UNI-89 C1, Q10 a)", () => {
  it("T48 a wallet ride shows the amount held, the number the backend sent", () => {
    render(<ActiveJourneyCard ride={OPEN_RIDE} onOpenDetail={() => {}} />)

    expect(screen.getByText(/Tạm giữ 9\.750/)).toBeTruthy()
    expect(screen.getByText("Đang chờ quyết toán khi xuống xe")).toBeTruthy()
  })

  it("T49 a time pass ride says the wallet is not charged and shows no amount", () => {
    render(<ActiveJourneyCard ride={{ ...OPEN_RIDE, coverageType: "TIME_PASS", heldAmountVnd: null }} onOpenDetail={() => {}} />)

    expect(screen.getByText("Vé hợp lệ · Không trừ ví")).toBeTruthy()
    expect(screen.queryByText(/Tạm giữ/)).toBeNull()
  })
})
