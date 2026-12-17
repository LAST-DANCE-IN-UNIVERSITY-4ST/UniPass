import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { compressImageForUpload } from "../../../src/lib/images/compressImage"

// UNI-86 Q6: images are shrunk before upload, PDF/DOCX/XLSX/CSV and undecodable photos go unchanged.
// The 400 000 byte limit for a JPEG that is left as it is comes from the existing compressImage.ts rule.
function fileOf(bytes: number, name: string, type: string): File {
  return new File([new Uint8Array(bytes)], name, { type })
}

describe("compressImageForUpload (UNI-86 Q6)", () => {
  beforeEach(() => {
    vi.stubGlobal("createImageBitmap", vi.fn().mockResolvedValue({ width: 4000, height: 3000, close: vi.fn() }))
    vi.spyOn(HTMLCanvasElement.prototype, "getContext").mockReturnValue({ drawImage: vi.fn(), fillRect: vi.fn() } as unknown as CanvasRenderingContext2D)
    vi.spyOn(HTMLCanvasElement.prototype, "toBlob").mockImplementation((callback) => {
      callback(new Blob([new Uint8Array(200_000)], { type: "image/jpeg" }))
    })
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it("U10 a 3 MB photo becomes a smaller JPEG", async () => {
    const photo = fileOf(3_000_000, "chup.png", "image/png")

    const result = await compressImageForUpload(photo)

    expect(result.size).toBeLessThan(photo.size)
    expect(result.type).toBe("image/jpeg")
    expect(result.name).toBe("chup.jpg")
  })

  it("U10 a JPEG of 100 KB is returned as it is", async () => {
    const small = fileOf(100_000, "nho.jpg", "image/jpeg")

    expect(await compressImageForUpload(small)).toBe(small)
  })

  it("U10 a PDF is returned as it is", async () => {
    const pdf = fileOf(3_000_000, "tai-lieu.pdf", "application/pdf")

    expect(await compressImageForUpload(pdf)).toBe(pdf)
  })

  it("U10 a WEBP is re-encoded as JPEG when the browser can decode it", async () => {
    const webp = fileOf(2_000_000, "chat.webp", "image/webp")

    const result = await compressImageForUpload(webp)

    expect(result.type).toBe("image/jpeg")
    expect(result.name).toBe("chat.jpg")
    expect(result.size).toBeLessThan(webp.size)
  })

  it("U10 a photo the browser cannot decode is returned as it is, without an error", async () => {
    vi.stubGlobal("createImageBitmap", vi.fn().mockRejectedValue(new Error("cannot decode")))
    const heic = fileOf(3_000_000, "iphone.png", "image/png")

    expect(await compressImageForUpload(heic)).toBe(heic)
  })
})
