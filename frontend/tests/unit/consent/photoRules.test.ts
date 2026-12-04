import { describe, expect, it } from "vitest"
import { isCccdPhotoFile, isPhotoWithinLimit } from "../../../src/features/identity/lib/photoPreview"
import { PHOTO_MAX_BYTES } from "../../../src/lib/policy/privacyPolicy"

function fileOf(name: string, type: string, size = 10): File {
  return new File([new Uint8Array(size)], name, { type })
}

describe("photo rules (UNI-97 Q84)", () => {
  it("accepts JPG, PNG and WEBP", () => {
    expect(isCccdPhotoFile(fileOf("a.jpg", "image/jpeg"))).toBe(true)
    expect(isCccdPhotoFile(fileOf("a.png", "image/png"))).toBe(true)
    expect(isCccdPhotoFile(fileOf("a.webp", "image/webp"))).toBe(true)
  })

  it("accepts a WEBP whose browser type is empty, by its extension", () => {
    expect(isCccdPhotoFile(fileOf("a.webp", ""))).toBe(true)
  })

  it("refuses HEIC and PDF", () => {
    expect(isCccdPhotoFile(fileOf("a.heic", "image/heic"))).toBe(false)
    expect(isCccdPhotoFile(fileOf("a.pdf", "application/pdf"))).toBe(false)
  })

  it("the limit is 5 MB: exactly 5 MB passes, one byte more does not", () => {
    expect(PHOTO_MAX_BYTES).toBe(5 * 1024 * 1024)
    expect(isPhotoWithinLimit(fileOf("a.webp", "image/webp", PHOTO_MAX_BYTES))).toBe(true)
    expect(isPhotoWithinLimit(fileOf("a.webp", "image/webp", PHOTO_MAX_BYTES + 1))).toBe(false)
  })
})
