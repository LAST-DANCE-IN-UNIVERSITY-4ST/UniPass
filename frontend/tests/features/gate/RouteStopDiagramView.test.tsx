import { render, screen } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { RouteStopDiagramView } from "../../../src/features/gate/components/RouteStopDiagramView"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import type { RouteStopSequenceDto } from "../../../src/types/routeDiagram"

const sample: RouteStopSequenceDto = {
  routeId: 2,
  routeCode: "METRO_2A",
  routeName: "Metro demo 2A",
  routeVariantId: 1,
  directionCode: "OUT",
  stops: [
    {
      seqNo: 1,
      stopId: 1,
      stopCode: "METRO_G01",
      stopName: "Metro ga 1",
      zoneCode: "OUTSIDE",
      cumulativeDistanceM: 0,
      segmentDistanceM: 0,
      latitude: 21.04,
      longitude: 105.84,
      terminal: false,
    },
    {
      seqNo: 2,
      stopId: 2,
      stopCode: "METRO_G02",
      stopName: "Metro ga 2",
      zoneCode: "OUTSIDE",
      cumulativeDistanceM: 700,
      segmentDistanceM: 700,
      latitude: 21.041,
      longitude: 105.841,
      terminal: false,
    },
  ],
}

describe("RouteStopDiagramView", () => {
  it("shows stop codes and segment distance", () => {
    render(
      <I18nProvider>
        <RouteStopDiagramView sequence={sample} />
      </I18nProvider>,
    )
    expect(screen.getByText("METRO_G01")).toBeTruthy()
    expect(screen.getByText("METRO_G02")).toBeTruthy()
    expect(screen.getByText("+700 m")).toBeTruthy()
  })
})
