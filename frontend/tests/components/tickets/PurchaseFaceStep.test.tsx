import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { PurchaseFaceStep } from "../../../src/features/tickets/components/PurchaseFaceStep"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

function renderStep(onContinue = vi.fn()) {
  render(
    <I18nProvider>
      <PurchaseFaceStep passengerEntitlementId="e-1" onContinue={onContinue} />
    </I18nProvider>,
  )
  return onContinue
}

describe("PurchaseFaceStep: the face photo is uploaded, not taken (UNI-97)", () => {
  it("asks for an uploaded portrait and the Tiếp tục button waits for a file", () => {
    renderStep()
    expect(screen.getByText("Ảnh khuôn mặt")).toBeTruthy()
    expect(screen.getByText(/Tải ảnh chân dung/)).toBeTruthy()
    expect((screen.getByRole("button", { name: "Tiếp tục" }) as HTMLButtonElement).disabled).toBe(true)
  })

  it("the file picker takes JPG, PNG and WEBP only, up to 3 photos", () => {
    renderStep()
    const input = document.querySelector("input[type=file]") as HTMLInputElement
    expect(input.accept).toContain("image/webp")
    expect(input.accept).toContain("image/png")
    expect(input.accept).not.toContain("image/*")
    expect(input.multiple).toBe(true)
    expect(screen.getByText(/tối đa 3 ảnh, mỗi ảnh ≤ 5 MB/)).toBeTruthy()
  })

  it("a chosen WEBP is sent to the face-photos route and the step continues", async () => {
    setCsrfCookie()
    const calls = installFakeApi({ "POST /api/v1/passengers/me/entitlements/e-1/face-photos": ok(1) })
    const onContinue = renderStep()
    const input = document.querySelector("input[type=file]") as HTMLInputElement
    fireEvent.change(input, { target: { files: [new File([new Uint8Array(10)], "me.webp", { type: "image/webp" })] } })

    const next = screen.getByRole("button", { name: "Tiếp tục" }) as HTMLButtonElement
    await waitFor(() => expect(next.disabled).toBe(false))
    fireEvent.click(next)

    await waitFor(() => expect(onContinue).toHaveBeenCalled())
    expect(calls.some((c) => c.method === "POST" && c.url.endsWith("/face-photos"))).toBe(true)
  })
})
