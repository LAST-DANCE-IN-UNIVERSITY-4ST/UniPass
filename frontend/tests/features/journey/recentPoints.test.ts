import { describe, expect, it } from "vitest"
import { MAX_RECENT_POINTS, addRecent, keyOf, parseRecents, toPointValue, type RecentPoint } from "../../../src/features/journey/lib/recentPoints"
import type { PointValue } from "../../../src/features/journey/types"

/** UNI-91 Q31: recent points stay in the browser, at most eight, newest first, never the device's own position. */
const stop = (stopId: number): PointValue => ({ kind: "stop", stopId })
const place = (latitude: number, longitude: number, label = "Nhà"): PointValue => ({ kind: "coords", latitude, longitude, label })

describe("recentPoints", () => {
  it("the newest point comes first and a point chosen again moves up instead of being listed twice", () => {
    let list: RecentPoint[] = []
    list = addRecent(list, stop(1), "Cát Linh")
    list = addRecent(list, stop(2), "La Thành")
    list = addRecent(list, stop(1), "Cát Linh")

    expect(list.map((entry) => entry.key)).toEqual(["stop:1", "stop:2"])
  })

  it("at most eight stay; the oldest drops", () => {
    let list: RecentPoint[] = []
    for (let id = 1; id <= MAX_RECENT_POINTS + 2; id++) list = addRecent(list, stop(id), `Stop ${id}`)

    expect(list).toHaveLength(8)
    expect(list[0].key).toBe("stop:10")
    expect(list.map((entry) => entry.key)).not.toContain("stop:1")
  })

  it("the device's own position is never kept", () => {
    const here: PointValue = { kind: "coords", latitude: 21.02851, longitude: 105.82737, label: "Vị trí của tôi", fromDevice: true }

    expect(addRecent([], here, "Vị trí của tôi")).toEqual([])
  })

  it("two typed addresses at the same place (5 decimals) are the same point", () => {
    expect(keyOf(place(21.028511, 105.827371))).toBe(keyOf(place(21.028514, 105.827374)))
    expect(keyOf(place(21.02851, 105.82737))).not.toBe(keyOf(place(21.02861, 105.82737)))
  })

  it("parseRecents: broken storage gives an empty list, a half-good list keeps the good entries", () => {
    expect(parseRecents(null)).toEqual([])
    expect(parseRecents("{not json")).toEqual([])
    expect(parseRecents('{"a":1}')).toEqual([])

    const raw = JSON.stringify([
      { key: "stop:3", label: "Ga 3", point: { kind: "stop", stopId: 3 } },
      { key: "x", label: "no point" },
      { key: "at:1,2", label: "Chỗ", point: { kind: "coords", latitude: 1, longitude: 2 } },
      "text",
    ])
    expect(parseRecents(raw).map((entry) => entry.key)).toEqual(["stop:3", "at:1,2"])
  })

  it("toPointValue puts a recent entry back as a stop or as a labelled place", () => {
    const list = addRecent(addRecent([], stop(7), "Ga 7"), place(21.0, 105.8, "Cơ quan"), "Cơ quan")

    expect(toPointValue(list[1])).toEqual({ kind: "stop", stopId: 7 })
    expect(toPointValue(list[0])).toEqual({ kind: "coords", latitude: 21.0, longitude: 105.8, label: "Cơ quan" })
  })
})
