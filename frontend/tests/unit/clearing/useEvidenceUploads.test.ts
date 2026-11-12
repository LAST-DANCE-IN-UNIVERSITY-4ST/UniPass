import { act, renderHook } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import type { UploadProgress } from "../../../src/lib/api/apiClient"
import { useEvidenceUploads } from "../../../src/features/clearing/lib/useEvidenceUploads"
import type { StatementEvidence } from "../../../src/types/clearing"

// Limits: at most 5 files of 5 MB each (srs-08 UP-CLR-29, locked figures); behavior from the UNI-86 request of 12/11/2026.
const MAX_FILES = 5
const MAX_BYTES = 5 * 1024 * 1024

function pdf(name: string, bytes = 10): File {
  return new File([new Uint8Array(bytes)], name, { type: "application/pdf" })
}

function evidence(id: number): StatementEvidence {
  return { evidenceId: id, fileName: `f${id}.pdf`, uploadedAt: "2026-11-12T03:00:00Z" }
}

type Pending = {
  file: File
  onProgress: (progress: UploadProgress) => void
  resolve: (value: StatementEvidence) => void
  reject: (reason: unknown) => void
}

// An upload function that stays pending until the test settles it, so what runs at the same time can be seen.
function pendingUploads() {
  const calls: Pending[] = []
  const upload = (file: File, onProgress: (progress: UploadProgress) => void) =>
    new Promise<StatementEvidence>((resolve, reject) => {
      calls.push({ file, onProgress, resolve, reject })
    })
  return { calls, upload }
}

describe("sending several evidence files at once (UNI-86)", () => {
  it("U17 takes the files that fit in the limit of 5 and leaves out the rest, each reason reported once", () => {
    const { calls, upload } = pendingUploads()
    const onRejected = vi.fn()
    const { result } = renderHook(() =>
      useEvidenceUploads({
        upload,
        countAttached: () => 3,
        maxFiles: MAX_FILES,
        maxBytes: MAX_BYTES,
        onRejected,
        onUploaded: vi.fn(),
        onFailed: () => "lỗi",
      }),
    )
    const [a, b, c, d] = [pdf("a.pdf"), pdf("b.pdf"), pdf("c.pdf"), pdf("d.pdf")]
    const tooBig = pdf("lon.pdf", MAX_BYTES + 1)

    act(() => result.current.start([a, b, c, d, tooBig]))

    expect(calls.map((call) => call.file)).toEqual([a, b])
    expect(onRejected).toHaveBeenCalledTimes(2)
    expect(onRejected).toHaveBeenCalledWith("size", [tooBig])
    expect(onRejected).toHaveBeenCalledWith("count", [c, d])
  })

  it("U18 sends every file at the same time, shows each one's progress, and refreshes the page once at the end", async () => {
    const { calls, upload } = pendingUploads()
    const onUploaded = vi.fn()
    const onBatchFinished = vi.fn()
    const { result } = renderHook(() =>
      useEvidenceUploads({
        upload,
        countAttached: () => 0,
        maxFiles: MAX_FILES,
        maxBytes: MAX_BYTES,
        onRejected: vi.fn(),
        onUploaded,
        onFailed: () => "lỗi",
        onBatchFinished,
      }),
    )

    act(() => result.current.start([pdf("a.pdf"), pdf("b.pdf"), pdf("c.pdf")]))
    expect(calls).toHaveLength(3)

    act(() => calls[0].onProgress({ percent: 40, sent: false }))
    expect(result.current.items[0]).toMatchObject({ name: "a.pdf", percent: 40, phase: "uploading" })

    act(() => calls[0].onProgress({ percent: 100, sent: true }))
    expect(result.current.items[0]).toMatchObject({ percent: 100, phase: "saving" })

    await act(async () => calls[0].resolve(evidence(1)))
    await act(async () => calls[1].resolve(evidence(2)))
    await act(async () => calls[2].resolve(evidence(3)))

    expect(result.current.items).toEqual([])
    expect(onUploaded).toHaveBeenCalledTimes(3)
    expect(onBatchFinished).toHaveBeenCalledTimes(1)
  })

  it("U18 a file that fails keeps its row with the error message; the others are not affected", async () => {
    const { calls, upload } = pendingUploads()
    const onUploaded = vi.fn()
    const { result } = renderHook(() =>
      useEvidenceUploads({
        upload,
        countAttached: () => 0,
        maxFiles: MAX_FILES,
        maxBytes: MAX_BYTES,
        onRejected: vi.fn(),
        onUploaded,
        onFailed: () => "Không thể tải lên tệp",
      }),
    )

    act(() => result.current.start([pdf("a.pdf"), pdf("b.pdf")]))
    await act(async () => calls[0].reject(new Error("boom")))
    await act(async () => calls[1].resolve(evidence(2)))

    expect(result.current.items).toHaveLength(1)
    expect(result.current.items[0]).toMatchObject({ name: "a.pdf", phase: "error", error: "Không thể tải lên tệp" })
    expect(onUploaded).toHaveBeenCalledTimes(1)
  })
})
