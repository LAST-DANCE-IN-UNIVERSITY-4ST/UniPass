import { fireEvent, render, screen } from "@testing-library/react"
import type React from "react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { EntitlementDecision } from "../../../src/features/entitlement/components/EntitlementDecision"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../src/types/entitlement"
import { installFakeApi, setCsrfCookie } from "../../support/fakeApi"

// UNI-97 SPECS 4.18 Q125 to Q127: three frames judged on their own, a note for each failed one, a verified citizen ID not judged.
function row(overrides: Partial<EntitlementApplicationDto> = {}): EntitlementApplicationDto {
  return {
    passengerEntitlementId: "11111111-1111-4111-8111-111111111111",
    passengerId: "22222222-2222-4222-8222-222222222222",
    passengerFullName: "TRAN VAN MINH",
    entitlementCode: "PRIORITY_STUDENT",
    entitlementClass: "PRIORITY",
    approvalStatus: "PENDING",
    validFrom: "2026-12-10",
    sourceChannel: "APP",
    passengerIdentityReviewStatus: "PENDING",
    evidenceFiles: [
      { evidenceId: 1, documentType: "STUDENT_CARD", sha256: "ab", uploadedAt: "2026-12-10T00:00:00Z" },
      { evidenceId: 2, documentType: "FACE_PHOTO", sha256: "cd", uploadedAt: "2026-12-10T00:00:00Z" },
    ],
    ...overrides,
  }
}

// The app always has the i18n provider; without it the translate function changes on every render and the image loader loops.
function show(ui: React.ReactElement) {
  return render(<I18nProvider>{ui}</I18nProvider>)
}

function judge(label: string, index: number) {
  fireEvent.click(screen.getAllByRole("radio", { name: label })[index])
}

describe("EntitlementDecision", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    setCsrfCookie()
    installFakeApi({})
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("T-PR8 a pending application shows the citizen ID, the proof and the face photo in their own frames, none judged yet", () => {
    show(<EntitlementDecision row={row()} />)

    expect(screen.getByRole("heading", { name: "Căn cước" })).toBeTruthy()
    expect(screen.getByRole("heading", { name: "Giấy tờ minh chứng" })).toBeTruthy()
    expect(screen.getByRole("heading", { name: "Ảnh khuôn mặt" })).toBeTruthy()
    expect(screen.getAllByRole("radio", { name: "Đạt" })).toHaveLength(3)
    expect((screen.getByRole("button", { name: /Duyệt hồ sơ/ }) as HTMLButtonElement).disabled).toBe(true)
    expect((screen.getByRole("button", { name: /Từ chối/ }) as HTMLButtonElement).disabled).toBe(true)
    expect(screen.getByText("Chọn Đạt hoặc Không đạt cho từng phần.")).toBeTruthy()
  })

  it("T-PR8 every part Đạt enables approve and approving calls onApprove", () => {
    const onApprove = vi.fn()
    show(<EntitlementDecision row={row()} onApprove={onApprove} />)

    judge("Đạt", 0)
    judge("Đạt", 1)
    judge("Đạt", 2)
    const approve = screen.getByRole("button", { name: /Duyệt hồ sơ/ }) as HTMLButtonElement
    expect(approve.disabled).toBe(false)
    fireEvent.click(approve)

    expect(onApprove).toHaveBeenCalledTimes(1)
  })

  it("T-PR8 a part Không đạt needs its own note before reject is enabled, and reject sends only the failed parts", () => {
    const onReject = vi.fn()
    show(<EntitlementDecision row={row()} onReject={onReject} />)

    judge("Đạt", 0)
    judge("Không đạt", 1)
    judge("Đạt", 2)
    const reject = screen.getByRole("button", { name: /Từ chối/ }) as HTMLButtonElement
    expect(reject.disabled).toBe(true)
    expect((screen.getByRole("button", { name: /Duyệt hồ sơ/ }) as HTMLButtonElement).disabled).toBe(true)

    fireEvent.change(screen.getByLabelText("Ghi chú Giấy tờ minh chứng"), { target: { value: "Thẻ sinh viên đã hết hạn" } })
    expect(reject.disabled).toBe(false)
    fireEvent.click(reject)

    expect(onReject).toHaveBeenCalledWith([{ part: "PROOF", reason: "Thẻ sinh viên đã hết hạn" }])
  })

  it("T-PR8 two failed parts are sent each with its own note", () => {
    const onReject = vi.fn()
    show(<EntitlementDecision row={row()} onReject={onReject} />)

    judge("Không đạt", 0)
    judge("Đạt", 1)
    judge("Không đạt", 2)
    fireEvent.change(screen.getByLabelText("Ghi chú Căn cước"), { target: { value: "Ảnh căn cước bị mờ" } })
    fireEvent.change(screen.getByLabelText("Ghi chú Ảnh khuôn mặt"), { target: { value: "Ảnh mặt bị che" } })
    fireEvent.click(screen.getByRole("button", { name: /Từ chối/ }))

    expect(onReject).toHaveBeenCalledWith([
      { part: "IDENTITY", reason: "Ảnh căn cước bị mờ" },
      { part: "FACE", reason: "Ảnh mặt bị che" },
    ])
  })

  it("T-PR8 a citizen ID that is already approved shows Đã xác thực and is not judged", () => {
    show(<EntitlementDecision row={row({ passengerIdentityReviewStatus: "APPROVED" })} />)

    expect(screen.getByText("Đã xác thực")).toBeTruthy()
    expect(screen.getAllByRole("radio", { name: "Đạt" })).toHaveLength(2)
  })

  it("T-PR8 a decided application shows each part with its result and the note, no buttons", () => {
    show(
      <EntitlementDecision
        readOnly
        row={row({
          approvalStatus: "REJECTED",
          passengerIdentityReviewStatus: "APPROVED",
          evidenceFiles: [
            { evidenceId: 1, documentType: "STUDENT_CARD", sha256: "ab", uploadedAt: "2026-12-10T00:00:00Z", reviewStatus: "REJECTED", rejectReason: "Thẻ hết hạn" },
            { evidenceId: 2, documentType: "FACE_PHOTO", sha256: "cd", uploadedAt: "2026-12-10T00:00:00Z", reviewStatus: "ACCEPTED" },
          ],
        })}
      />,
    )

    expect(screen.getByText("Thẻ hết hạn")).toBeTruthy()
    expect(screen.queryByRole("radio")).toBeNull()
    expect(screen.queryByRole("button", { name: /Duyệt hồ sơ/ })).toBeNull()
  })
})
