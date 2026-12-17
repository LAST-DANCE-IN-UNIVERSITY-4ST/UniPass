import { App } from "antd"
import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { StatementBillScreen } from "../../../src/features/wallet/components/StatementBillScreen"
import { rememberLedgerEntry } from "../../../src/features/wallet/lib/ledgerBillCache"
import { formatVnd } from "../../../src/features/wallet/lib/ledgerLabel"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok } from "../../support/fakeApi"
import type { LedgerEntryDto } from "../../../src/types/wallet"

const downloadReceiptPng = vi.fn().mockResolvedValue(undefined)
vi.mock("../../../src/features/card/lib/downloadReceiptPng", () => ({ downloadReceiptPng: (...args: unknown[]) => downloadReceiptPng(...args) }))
const push = vi.fn()
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push, replace: vi.fn() }),
  useParams: () => ({ id: "2" }),
}))

const TRIP: LedgerEntryDto = {
  ledgerEntryId: 2,
  businessDate: "2026-11-07",
  postedAt: "2026-11-07T03:00:00Z",
  entryType: "FARE_RELEASE",
  direction: "CR",
  amountVnd: 4_050,
  balanceAfterVnd: 92_500,
  cardKind: "TRIP",
  summaryCode: "TRIP",
  routeName: "Tuyến buýt 07",
  boardingStopName: "Cát Linh",
  alightingStopName: "Yên Nghĩa",
  heldVnd: 9_750,
  releasedVnd: 4_050,
  paidVnd: 5_700,
}

beforeEach(() => {
  push.mockClear()
  window.sessionStorage.clear()
})

describe("StatementBillScreen (UNI-89 S3)", () => {
  it("T64 shows the status, the amount and the held, released and paid amounts the API sent", () => {
    rememberLedgerEntry(TRIP)

    render(
      <I18nProvider>
        <App>
          <StatementBillScreen />
        </App>
      </I18nProvider>,
    )

    expect(screen.getByText("Giao dịch thành công")).toBeTruthy()
    expect(screen.getAllByText(`−${formatVnd(5_700)}`).length).toBeGreaterThan(0)
    expect(screen.getByText(formatVnd(9_750))).toBeTruthy()
    expect(screen.getByText(formatVnd(4_050))).toBeTruthy()
    expect(screen.getByText("Cát Linh")).toBeTruthy()
    expect(screen.getByText("Yên Nghĩa")).toBeTruthy()
    expect(screen.getByText("#2")).toBeTruthy()
  })

  it("T65 the copy button writes the transaction number to the clipboard", () => {
    rememberLedgerEntry(TRIP)
    const writeText = vi.fn().mockResolvedValue(undefined)
    vi.stubGlobal("navigator", { ...navigator, clipboard: { writeText } })

    render(
      <I18nProvider>
        <App>
          <StatementBillScreen />
        </App>
      </I18nProvider>,
    )
    fireEvent.click(screen.getAllByRole("button", { name: "Sao chép mã" })[0])

    expect(writeText).toHaveBeenCalledWith("2")
  })

  it("T70 opened by link with nothing remembered, it looks in the statement and says so when the line is not there", async () => {
    installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok({ transitAccountId: "acc-1", accountType: "STORED_VALUE", status: "ACTIVE" }),
      "GET /api/v1/wallets/acc-1/ledger?page=0&size=100": ok({ page: 0, size: 100, totalElements: 0, totalPages: 0, items: [] }),
    })

    render(
      <I18nProvider>
        <App>
          <StatementBillScreen />
        </App>
      </I18nProvider>,
    )

    expect(await screen.findByText("Không tìm thấy giao dịch này")).toBeTruthy()
  })

  it("T70 opened by link with nothing remembered, it finds the line in the statement", async () => {
    installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok({ transitAccountId: "acc-1", accountType: "STORED_VALUE", status: "ACTIVE" }),
      "GET /api/v1/wallets/acc-1/ledger?page=0&size=100": ok({ page: 0, size: 100, totalElements: 1, totalPages: 1, items: [TRIP] }),
    })

    render(
      <I18nProvider>
        <App>
          <StatementBillScreen />
        </App>
      </I18nProvider>,
    )

    expect(await screen.findByText("Giao dịch thành công")).toBeTruthy()
  })
  it("T66 Download receipt makes the picture with the amount, the status and the number the API sent", async () => {
    rememberLedgerEntry(TRIP)

    render(
      <I18nProvider>
        <App>
          <StatementBillScreen />
        </App>
      </I18nProvider>,
    )
    fireEvent.click(screen.getByRole("button", { name: /Tải biên lai/ }))

    await waitFor(() => expect(downloadReceiptPng).toHaveBeenCalled())
    expect(downloadReceiptPng.mock.calls[0][0]).toMatchObject({ amountText: `−${formatVnd(5_700)}`, statusText: "Thành công", fileName: "unipass-giao-dich-2.png" })
  })
})
