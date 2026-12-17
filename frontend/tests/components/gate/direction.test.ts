import { describe, expect, it } from "vitest"
import { catalogOptionLabel, directionLabelKey } from "../../../src/features/gate/lib/direction"

describe("gate direction helpers", () => {
  it("U1 catalogOptionLabel joins code and name", () => {
    expect(catalogOptionLabel("BUS_01", "Buýt demo 01")).toBe("BUS_01 — Buýt demo 01")
  })

  it("U2 directionLabelKey maps BOARD/ALIGHT to i18n keys", () => {
    expect(directionLabelKey("BOARD")).toBe("gate.directionBoard")
    expect(directionLabelKey("ALIGHT")).toBe("gate.directionAlight")
  })
})
