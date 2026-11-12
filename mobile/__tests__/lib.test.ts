import { describe, expect, it } from "@jest/globals"
import { checkPasswordPolicy } from "../src/features/auth/lib/passwordPolicy"
import { buildMapHtml } from "../src/features/map/buildMapHtml"
import { periodOf, minutesOf, dayTypeOf, formatSlash } from "../src/features/timetable/lib/schedule"
import { apiBaseUrl, mapTileUrl, topUpSocketUrl } from "../src/lib/config"

describe("mobile lib (UNI-83 M6 to M10)", () => {
  it("M6 the socket address comes from the API address, https becomes wss", () => {
    process.env.EXPO_PUBLIC_API_BASE_URL = "https://api.example.vn/"
    process.env.EXPO_PUBLIC_API_BASE_PATH = "api/v1"
    expect(topUpSocketUrl()).toBe("wss://api.example.vn/api/v1/ws/top-ups")
  })

  it("M7 a weak password lists the missing rules, a strong one lists none", () => {
    expect(checkPasswordPolicy("abc").length).toBeGreaterThan(0)
    expect(checkPasswordPolicy("Abcdef1!x")).toEqual([])
  })

  it("M8 the map page carries Leaflet inside it (no script or style from a CDN) and shows the empty text when there is no stop", () => {
    const empty = buildMapHtml([], "bus", false, "Chưa có toạ độ")
    expect(empty).toContain("Chưa có toạ độ")
    const html = buildMapHtml([{ id: 1, name: "A", latitude: 21, longitude: 105 }], "bus", false, "")
    expect(html).not.toMatch(/<script[^>]+src=/)
    expect(html).not.toContain("unpkg.com")
    expect(html).toContain("L.map(")
    expect(html).toContain("1.9.4")
  })

  it("M9 a stop name with markup is not written into the page as markup", () => {
    const html = buildMapHtml([{ id: 1, name: "<img src=x onerror=alert(1)>", latitude: 21, longitude: 105, kind: "stop" }], "bus", false, "")
    expect(html).not.toContain("<img src=x")
  })

  it("M10 the schedule helpers: parts of the day, minutes, weekday type, slash date", () => {
    expect(minutesOf("06:30")).toBe(390)
    expect(periodOf("06:30")).toBe("morning")
    expect(dayTypeOf(new Date(2026, 10, 14))).toBe("weekend")
    expect(dayTypeOf(new Date(2026, 10, 12))).toBe("weekday")
    expect(formatSlash("2026-11-12")).toBe("12/11/2026")
  })

  it("M13 a release build refuses an http API address; the dev server and Expo Go accept it", () => {
    process.env.EXPO_PUBLIC_API_BASE_URL = "http://192.168.1.10:8080"
    expect(apiBaseUrl()).toBe("http://192.168.1.10:8080")
    const flags = globalThis as unknown as { __DEV__: boolean }
    flags.__DEV__ = false
    try {
      expect(() => apiBaseUrl()).toThrow("https://")
    } finally {
      flags.__DEV__ = true
    }
  })

  it("M14 the map tile server is the default one, or the https template from EXPO_PUBLIC_MAP_TILE_URL", () => {
    delete process.env.EXPO_PUBLIC_MAP_TILE_URL
    expect(mapTileUrl()).toContain("tile.openstreetmap.fr")
    process.env.EXPO_PUBLIC_MAP_TILE_URL = "http://insecure/{z}/{x}/{y}.png"
    expect(mapTileUrl()).toContain("tile.openstreetmap.fr")
    process.env.EXPO_PUBLIC_MAP_TILE_URL = "https://tiles.example.vn/{z}/{x}/{y}.png"
    expect(mapTileUrl()).toBe("https://tiles.example.vn/{z}/{x}/{y}.png")
  })
})
