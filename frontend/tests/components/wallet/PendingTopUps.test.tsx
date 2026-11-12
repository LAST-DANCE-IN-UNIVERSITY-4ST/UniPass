import { fireEvent, render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { PendingTopUps } from "../../../src/features/wallet/components/PendingTopUps"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const ACCOUNT_ID = "acc-1"
const URL_PENDING = `GET /api/v1/wallets/${ACCOUNT_ID}/top-up-requests?status=PENDING`

function order(appTransId: string, amountVnd: number, createdAt: string) {
  return {
    paymentId: `p-${appTransId}`,
    transitAccountId: ACCOUNT_ID,
    amountVnd,
    status: "PENDING",
    paymentUrl: "https://qcgateway.zalopay.vn/openinapp?order=abc",
    appTransId,
    expiresAt: "2099-01-01T00:00:00Z",
    createdAt,
    sandbox: true,
  }
}

describe("PendingTopUps (UNI-83 U5)", () => {
  it("U5 two open orders show two cards, newest first, and 'Continue payment' opens that order", async () => {
    setCsrfCookie()
    installFakeApi({
      [URL_PENDING]: ok([
        order("a", 100000, "2026-11-12T02:00:00Z"),
        order("b", 200000, "2026-11-12T02:05:00Z"),
      ]),
    })
    const onResume = vi.fn()
    render(<PendingTopUps transitAccountId={ACCOUNT_ID} refreshToken={0} onResume={onResume} />)

    const resumeButtons = await screen.findAllByRole("button", { name: "Tiếp tục thanh toán" })
    expect(resumeButtons).toHaveLength(2)
    expect(screen.getAllByText(/đ$/).map((node) => node.textContent)).toEqual(["200.000đ", "100.000đ"])

    fireEvent.click(resumeButtons[0])
    expect(onResume).toHaveBeenCalledWith(expect.objectContaining({ appTransId: "b" }))
  })

  it("U5 no open order shows nothing", async () => {
    setCsrfCookie()
    const calls = installFakeApi({ [URL_PENDING]: ok([]) })
    const { container } = render(<PendingTopUps transitAccountId={ACCOUNT_ID} refreshToken={0} onResume={vi.fn()} />)

    await vi.waitFor(() => expect(calls.length).toBeGreaterThan(0))
    expect(container.firstChild).toBeNull()
  })

  it("U5 an order already past its time is not shown", async () => {
    setCsrfCookie()
    installFakeApi({ [URL_PENDING]: ok([{ ...order("old", 100000, "2000-01-01T00:00:00Z"), expiresAt: "2000-01-01T00:15:00Z" }]) })
    const { container } = render(<PendingTopUps transitAccountId={ACCOUNT_ID} refreshToken={0} onResume={vi.fn()} />)

    await vi.waitFor(() => expect(container.firstChild).toBeNull())
  })
})
