import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { WalletLedgerList } from "../../../src/features/wallet/components/WalletLedgerList"
import { formatVnd } from "../../../src/features/wallet/lib/ledgerLabel"
import { installFakeApi, ok } from "../../support/fakeApi"
import type { LedgerEntryDto } from "../../../src/types/wallet"

const ACCOUNT_ID = "acc-1"

const TRIP: LedgerEntryDto = {
  ledgerEntryId: 2,
  businessDate: "2026-11-07",
  postedAt: "2026-11-07T03:00:00Z",
  entryType: "FARE_RELEASE",
  direction: "CR",
  amountVnd: 4_500,
  balanceAfterVnd: 92_500,
  cardKind: "TRIP",
  summaryCode: "TRIP",
  routeName: "Tuyến buýt 07",
  boardingStopName: "Cát Linh",
  alightingStopName: "Yên Nghĩa",
  heldVnd: 12_000,
  releasedVnd: 4_500,
  paidVnd: 7_500,
}

const HOLD: LedgerEntryDto = {
  ...TRIP,
  ledgerEntryId: 1,
  entryType: "FARE_HOLD",
  direction: "DR",
  amountVnd: 12_000,
  balanceAfterVnd: 88_000,
  cardKind: "LINE",
  summaryCode: "HOLD_OPEN",
  alightingStopName: null,
  heldVnd: null,
  releasedVnd: null,
  paidVnd: null,
}

function page(items: LedgerEntryDto[]) {
  return ok({ page: 0, size: 10, totalElements: items.length, totalPages: 1, items })
}

describe("WalletLedgerList", () => {
  it("shows one ride card with the stored hold, the stored release and the part kept", async () => {
    installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/ledger?page=0&size=10`]: page([TRIP]),
    })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)

    expect(await screen.findByText("Tuyến buýt 07")).toBeTruthy()
    expect(screen.getByText("Cát Linh → Yên Nghĩa")).toBeTruthy()
    expect(screen.getByText("Đã xuống xe. Phần không đi đã hoàn vào ví.")).toBeTruthy()
    expect(screen.getByText(`Đã giữ: ${formatVnd(12_000)}`)).toBeTruthy()
    expect(screen.getByText(`Đã hoàn: ${formatVnd(4_500)}`)).toBeTruthy()
    expect(screen.getByText(`Thực trả: ${formatVnd(7_500)}`)).toBeTruthy()
    expect(screen.queryByText(formatVnd(16_500))).toBeNull()
  })

  it("an open hold line says the surplus comes back on tap-out and does not invent a refund", async () => {
    installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/ledger?page=0&size=10`]: page([HOLD]),
    })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)

    expect(await screen.findByText("Giữ đến cuối tuyến xe buýt. Xuống xe sẽ hoàn phần không đi.")).toBeTruthy()
    expect(screen.getByText("Cát Linh → Chưa quẹt xuống")).toBeTruthy()
    expect(screen.queryByText(/Thực trả/)).toBeNull()
  })

  it("choosing a type asks the API for that type only", async () => {
    const calls = installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/ledger?page=0&size=10`]: page([TRIP]),
      [`GET /api/v1/wallets/${ACCOUNT_ID}/ledger?page=0&size=10&entryType=FARE_HOLD`]: page([HOLD]),
    })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)
    await screen.findByText("Tuyến buýt 07")

    fireEvent.mouseDown(screen.getByRole("combobox", { name: "Loại giao dịch" }))
    fireEvent.click(await screen.findByText("Tạm giữ"))

    await waitFor(() => {
      expect(calls.some((call) => call.url.endsWith("entryType=FARE_HOLD"))).toBe(true)
    })
    expect(await screen.findByText("Giữ đến cuối tuyến xe buýt. Xuống xe sẽ hoàn phần không đi.")).toBeTruthy()
  })
})
