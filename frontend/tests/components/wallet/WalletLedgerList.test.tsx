import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { WalletLedgerList } from "../../../src/features/wallet/components/WalletLedgerList"
import { formatVnd } from "../../../src/features/wallet/lib/ledgerLabel"
import { installFakeApi, ok } from "../../support/fakeApi"
import type { LedgerEntryDto } from "../../../src/types/wallet"

const push = vi.fn()
vi.mock("next/navigation", () => ({ useRouter: () => ({ push, replace: vi.fn() }) }))

const ACCOUNT_ID = "acc-1"
const LEDGER = `GET /api/v1/wallets/${ACCOUNT_ID}/ledger?page=0&size=15`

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

const TOPUP: LedgerEntryDto = {
  ...TRIP,
  ledgerEntryId: 3,
  entryType: "TOPUP",
  direction: "CR",
  amountVnd: 100_000,
  balanceAfterVnd: 100_000,
  cardKind: "LINE",
  summaryCode: null,
  routeName: null,
  boardingStopName: null,
  alightingStopName: null,
  heldVnd: null,
  releasedVnd: null,
  paidVnd: null,
}

function page(items: LedgerEntryDto[], totalElements = items.length) {
  return ok({ page: 0, size: 15, totalElements, totalPages: 1, items })
}

beforeEach(() => {
  push.mockClear()
})

describe("WalletLedgerList (UNI-89 S1 to S4)", () => {
  it("T62 a trip line shows what was paid with a minus sign and the held and released amounts the API sent", async () => {
    installFakeApi({ [LEDGER]: page([TRIP]) })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)

    expect(await screen.findByText("Tuyến buýt 07")).toBeTruthy()
    expect(screen.getByText("Cát Linh → Yên Nghĩa")).toBeTruthy()
    expect(screen.getByText(`−${formatVnd(7_500)}`)).toBeTruthy()
    expect(screen.getByText(`Giữ ${formatVnd(12_000)} · hoàn ${formatVnd(4_500)}`)).toBeTruthy()
    expect(screen.queryByText(formatVnd(16_500))).toBeNull()
  })

  it("T61 a top-up line shows + and the amount, with the balance after it", async () => {
    installFakeApi({ [LEDGER]: page([TOPUP]) })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)

    expect(await screen.findByText(`+${formatVnd(100_000)}`)).toBeTruthy()
    expect(screen.getByText(`Dư ${formatVnd(100_000)}`)).toBeTruthy()
  })

  it("T63 an open hold line is marked as on hold, shows the held amount and does not invent a refund", async () => {
    installFakeApi({ [LEDGER]: page([HOLD]) })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)

    expect(await screen.findByText("Đang tạm giữ")).toBeTruthy()
    expect(screen.getByText("Cát Linh → Chưa quẹt xuống")).toBeTruthy()
    expect(screen.getByText(`−${formatVnd(12_000)}`)).toBeTruthy()
    expect(screen.queryByText(/hoàn/)).toBeNull()
  })

  it("T60 lines are grouped under a heading for their day", async () => {
    installFakeApi({ [LEDGER]: page([TRIP]) })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)
    await screen.findByText("Tuyến buýt 07")

    expect(screen.getByRole("region", { name: /07\/11\/2026/ })).toBeTruthy()
  })

  it("T64 a line opens its bill on a page of its own", async () => {
    installFakeApi({ [LEDGER]: page([TRIP]) })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)
    fireEvent.click(await screen.findByText("Tuyến buýt 07"))

    expect(push).toHaveBeenCalledWith("/wallet/transactions/2")
  })

  it("UNI-80 Q7 choosing the Spending chip asks the API for that category only", async () => {
    const calls = installFakeApi({
      [LEDGER]: page([TRIP]),
      [`${LEDGER}&category=SPEND`]: page([HOLD]),
    })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)
    await screen.findByText("Tuyến buýt 07")

    fireEvent.click(screen.getByText("Chi tiêu"))

    await waitFor(() => {
      expect(calls.some((call) => call.url.endsWith("category=SPEND"))).toBe(true)
    })
    expect(await screen.findByText("Đang tạm giữ")).toBeTruthy()
  })

  it("T68 Load more asks for the next page and adds its lines under the first ones", async () => {
    const calls = installFakeApi({
      [LEDGER]: page([TRIP], 2),
      [`GET /api/v1/wallets/${ACCOUNT_ID}/ledger?page=1&size=15`]: page([TOPUP], 2),
    })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)
    await screen.findByText("Tuyến buýt 07")
    fireEvent.click(screen.getByText("Xem thêm"))

    expect(await screen.findByText(`+${formatVnd(100_000)}`)).toBeTruthy()
    expect(screen.getByText("Tuyến buýt 07")).toBeTruthy()
    expect(calls.some((call) => call.url.includes("page=1"))).toBe(true)
  })
  it("T67 the 7 days button asks for the last seven days and the list refreshes", async () => {
    const calls = installFakeApi({ [LEDGER]: page([TRIP]) })

    render(<WalletLedgerList transitAccountId={ACCOUNT_ID} refreshToken={0} />)
    await screen.findByText("Tuyến buýt 07")
    fireEvent.click(screen.getByRole("button", { name: "7 ngày" }))

    await waitFor(() => {
      expect(calls.some((call) => call.url.includes("from=") && call.url.includes("to="))).toBe(true)
    })
  })
})
