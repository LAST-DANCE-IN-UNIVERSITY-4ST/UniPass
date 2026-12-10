import { describe, expect, it } from "vitest"
import { isCccdPhotoFile } from "../../../src/features/identity/lib/photoPreview"

describe("isCccdPhotoFile", () => {
  it("accepts jpeg, jpg and png mime types", () => {
    expect(isCccdPhotoFile(new File(["x"], "a.jpeg", { type: "image/jpeg" }))).toBe(true)
    expect(isCccdPhotoFile(new File(["x"], "a.jpg", { type: "image/jpg" }))).toBe(true)
    expect(isCccdPhotoFile(new File(["x"], "a.png", { type: "image/png" }))).toBe(true)
  })

  it("accepts jpg/png extension when mime is empty", () => {
    expect(isCccdPhotoFile(new File(["x"], "scan.JPG", { type: "" }))).toBe(true)
    expect(isCccdPhotoFile(new File(["x"], "scan.PNG", { type: "" }))).toBe(true)
  })

  it("accepts webp mime and .webp with octet-stream", () => {
    expect(isCccdPhotoFile(new File(["x"], "a.webp", { type: "image/webp" }))).toBe(true)
    expect(isCccdPhotoFile(new File(["x"], "a.webp", { type: "application/octet-stream" }))).toBe(true)
  })

  it("accepts messenger-style octet-stream when the file name is .jpg", () => {
    expect(isCccdPhotoFile(new File(["x"], "IMG-20231206-WA0001.jpg", { type: "application/octet-stream" }))).toBe(true)
  })

  it("rejects heic and pdf", () => {
    expect(isCccdPhotoFile(new File(["x"], "a.heic", { type: "image/heic" }))).toBe(false)
    expect(isCccdPhotoFile(new File(["x"], "a.pdf", { type: "application/pdf" }))).toBe(false)
  })
})