import { describe, expect, it } from "vitest"
import { normalizeUploadImageMime, sniffImageMime } from "../../../src/lib/images/sniffImageMime"

describe("sniffImageMime", () => {
  it("detects WEBP magic bytes and normalizes octet-stream uploads", async () => {
    const riff = new Uint8Array(16)
    riff[0] = 0x52
    riff[1] = 0x49
    riff[2] = 0x46
    riff[3] = 0x46
    riff[8] = 0x57
    riff[9] = 0x45
    riff[10] = 0x42
    riff[11] = 0x50
    const file = new File([riff], "zalo.webp", { type: "application/octet-stream" })
    expect(await sniffImageMime(file)).toBe("image/webp")
    expect(normalizeUploadImageMime(file, "image/webp").type).toBe("image/webp")
  })

  it("detects JPEG magic bytes regardless of MIME", async () => {
    const bytes = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46])
    const file = new File([bytes], "messager", { type: "application/octet-stream" })
    expect(await sniffImageMime(file)).toBe("image/jpeg")
    const normalized = normalizeUploadImageMime(file, "image/jpeg")
    expect(normalized.type).toBe("image/jpeg")
    expect(normalized.name).toBe("messager.jpg")
  })
})