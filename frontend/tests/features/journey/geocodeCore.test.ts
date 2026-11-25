import { describe, expect, it } from "vitest"
import { HANOI_BOUNDS, isInHanoi, parsePhotonResponse, photonUrl, queryVariants } from "../../../src/features/journey/lib/geocodeCore"

/** UNI-91 Q26 (any typed address), Q30 (a far-away position is warned about): the pure parts of the address search. */
describe("geocodeCore", () => {
  it("isInHanoi: a point on the edge of the box counts, one just outside does not", () => {
    expect(isInHanoi(HANOI_BOUNDS.south, HANOI_BOUNDS.west)).toBe(true)
    expect(isInHanoi(HANOI_BOUNDS.north, HANOI_BOUNDS.east)).toBe(true)
    expect(isInHanoi(HANOI_BOUNDS.south - 0.0001, 105.8)).toBe(false)
    expect(isInHanoi(21.0, HANOI_BOUNDS.east + 0.0001)).toBe(false)
    expect(isInHanoi(10.7769, 106.7009)).toBe(false) // Sài Gòn
  })

  it("queryVariants: the long Vietnamese address gives a form without P., Q., TP. and a shorter one without the house number", () => {
    const variants = queryVariants("22, Ngõ 332 Nguyễn Trãi, P. Thanh Xuân Trung, Q. Thanh Xuân, TP. Hà Nội")

    expect(variants[0]).toBe("22 Ngõ 332 Nguyễn Trãi Thanh Xuân Trung Thanh Xuân Hà Nội")
    expect(variants).toContain("Ngõ 332 Nguyễn Trãi Thanh Xuân Trung Thanh Xuân Hà Nội")
    expect(variants.every((text) => !/\b(?:P|Q|TP)\./u.test(text))).toBe(true)
    expect(new Set(variants).size).toBe(variants.length)
  })

  it("queryVariants: an empty or very short text gives nothing to ask", () => {
    expect(queryVariants("   ")).toEqual([])
    expect(queryVariants("ab")).toEqual([])
  })

  it("photonUrl: carries the text, the limit of 5 and the box around Hà Nội", () => {
    const url = new URL(photonUrl("https://photon.example/api", "Hồ Gươm"))

    expect(url.searchParams.get("q")).toBe("Hồ Gươm")
    expect(url.searchParams.get("limit")).toBe("5")
    expect(url.searchParams.get("bbox")).toBe("105.4,20.7,106.1,21.4")
  })

  it("parsePhotonResponse: reads [lon, lat] as latitude and longitude, joins the label once, and drops features without a name or a point", () => {
    const answer = {
      features: [
        {
          geometry: { coordinates: [105.8524, 21.0288] },
          properties: { name: "Hồ Hoàn Kiếm", district: "Hoàn Kiếm", city: "Hà Nội", osm_type: "W", osm_id: 1 },
        },
        { geometry: { coordinates: [105.8, 21.0] }, properties: { name: "", street: "", district: "", city: "" } },
        { geometry: { coordinates: ["x", 21.0] }, properties: { name: "Bad point" } },
        { geometry: { coordinates: [105.7, 20.9] }, properties: { name: "Hà Nội", city: "Hà Nội", osm_type: "N", osm_id: 2 } },
      ],
    }

    const found = parsePhotonResponse(answer)

    expect(found).toHaveLength(2)
    expect(found[0]).toEqual({ id: "W1", label: "Hồ Hoàn Kiếm, Hoàn Kiếm, Hà Nội", latitude: 21.0288, longitude: 105.8524 })
    expect(found[1].label).toBe("Hà Nội") // the same word is not repeated
  })

  it("parsePhotonResponse: anything that is not a Photon answer is an empty list, not an error", () => {
    expect(parsePhotonResponse(null)).toEqual([])
    expect(parsePhotonResponse({ features: "no" })).toEqual([])
    expect(parsePhotonResponse("text")).toEqual([])
  })
})
