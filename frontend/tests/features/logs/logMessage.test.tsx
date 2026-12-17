import { render, screen } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { LogDetailDrawer } from "../../../src/features/logs/components/LogDetailDrawer"
import { parseLogMessage } from "../../../src/features/logs/logMessage"
import type { SystemLogRow } from "../../../src/types/systemLog"

const ROUTES = [
  "Người thực hiện: (chưa đăng nhập)",
  "GET /api/v1/routes status=200",
  "ĐỌC Route id=1 | routeCode=BUS_01 | routeName=Buýt 01 Bến xe Gia Lâm–Bến xe Yên Nghĩa | status=ACTIVE | modeId=1",
  "ĐỌC Route id=5 | routeCode=METRO_2A | routeName=Metro 2A Cát Linh–Yên Nghĩa | status=ACTIVE | modeId=2",
].join("\n")

describe("parseLogMessage", () => {
  it("keeps the list line to the request and counts repeated rows", () => {
    const parsed = parseLogMessage(ROUTES)

    expect(parsed.summary).toBe("GET /api/v1/routes status=200")
    expect(parsed.hint).toBe("2 ĐỌC Route")
    expect(parsed.actor[0]).toEqual({ name: "Người thực hiện", value: "(chưa đăng nhập)" })
    const grid = parsed.blocks.find((block) => block.kind === "grid")
    expect(grid?.columns.slice(0, 3)).toEqual(["routeName", "routeCode", "status"])
    expect(grid?.rows[0]).toContain("Buýt 01 Bến xe Gia Lâm–Bến xe Yên Nghĩa")
    expect(grid?.rows[1]).toContain("Metro 2A Cát Linh–Yên Nghĩa")
  })

  it("lays ride records out as one table and keeps tapInId visible", () => {
    const parsed = parseLogMessage(
      "SELECT tblRide | TransitAccountId=abc | kết quả=RideRecord{rideId=1, tapInId=21, fullName=An} ;; RideRecord{rideId=2, tapInId=22, fullName=Bình}",
    )

    expect(parsed.summary).toBe("SELECT tblRide")
    const grid = parsed.blocks.find((block) => block.title === "RideRecord")
    expect(grid?.columns[0]).toBe("fullName")
    expect(grid?.columns).toContain("tapInId")
    expect(grid?.rows).toEqual([
      ["An", "1", "21"],
      ["Bình", "2", "22"],
    ])
  })

  it("leaves a short message as the summary", () => {
    const parsed = parseLogMessage("Người thực hiện: (chưa đăng nhập)\nUniPass API is up")

    expect(parsed.summary).toBe("UniPass API is up")
    expect(parsed.hint).toBe("")
  })

  it("keeps a changed value and a hidden secret for the detail table", () => {
    const parsed = parseLogMessage(
      "SỬA UserAccount id=9 | passwordHash=<đã ẩn> | status=ACTIVE (trước đó LOCKED)",
    )

    expect(parsed.blocks[0].rows).toEqual([
      ["id", "9"],
      ["passwordHash", "<đã ẩn>"],
      ["status", "ACTIVE (trước đó LOCKED)"],
    ])
  })
})

describe("LogDetailDrawer", () => {
  it("shows route names in a column instead of one long line", () => {
    const row: SystemLogRow = {
      logId: 1,
      createdAt: "2026-11-10T17:00:00Z",
      logLevel: "INFO",
      feature: "system",
      serviceName: "HttpTrace",
      methodName: "get",
      message: ROUTES,
    }

    render(<LogDetailDrawer row={row} timeLabel="10/11/2026 17:00:00" onClose={() => {}} />)

    expect(screen.getByRole("columnheader", { name: "routeName" })).toBeTruthy()
    expect(screen.getByRole("cell", { name: "Buýt 01 Bến xe Gia Lâm–Bến xe Yên Nghĩa" })).toBeTruthy()
    expect(screen.queryByText(/closedDate=/)).toBeNull()
  })
})
