import { act, fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { StaffOtpModal } from "../../../src/features/auth/components/StaffOtpModal"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

describe("StaffOtpModal", () => {
  it("T10 says the code lives 3 minutes, locks «Gửi lại mã» 60 s, then resends with the email only", async () => {
    // Given
    vi.useFakeTimers({ shouldAdvanceTime: true })
    setCsrfCookie()
    const calls = installFakeApi({ "POST /api/v1/auth/login/resend-otp": ok() })
    render(<StaffOtpModal open email="fmc.sys-admin@unipass.local" onCancel={() => {}} onSignedIn={() => {}} />)

    // Then — SPECS §1.3 mục 13 (Q18): 3 minutes, 60 seconds
    expect(screen.getByText("Mã có hiệu lực 3 phút và chỉ dùng được một lần.")).toBeTruthy()
    expect(screen.getByRole<HTMLButtonElement>("button", { name: "Gửi lại mã sau 60 giây" }).disabled).toBe(true)

    // When
    act(() => {
      vi.advanceTimersByTime(60_000)
    })
    fireEvent.click(screen.getByRole("button", { name: "Gửi lại mã" }))

    // Then — SPECS §1.3 mục 12 (UNI-13 Q64b), §1.3 mục 13
    await waitFor(() => expect(calls).toHaveLength(1))
    expect(calls[0]).toMatchObject({ method: "POST", url: "/api/v1/auth/login/resend-otp", body: { email: "fmc.sys-admin@unipass.local" } })
    expect(await screen.findByRole("button", { name: "Gửi lại mã sau 60 giây" })).toBeTruthy()
  })
})
