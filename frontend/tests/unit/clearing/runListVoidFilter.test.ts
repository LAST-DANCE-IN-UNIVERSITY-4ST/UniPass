import { beforeEach, describe, expect, it, vi } from "vitest"
import { getSettlementRuns } from "../../../src/services/clearingService"

// UNI-88 follow-up: while voiding is switched off the list shows no VOID run; while it is on, or when the server does not say, it does.
const api = vi.hoisted(() => ({ apiRequest: vi.fn(), apiFormRequestWithProgress: vi.fn() }))

vi.mock("../../../src/lib/api/apiClient", () => api)

function page(items: Array<{ settlementRunId: string; status: string; voidEnabled?: boolean }>) {
  return {
    items: items.map((item, index) => ({
      runNo: `CLR-20261101-00${index + 1}`,
      runVersion: 1,
      ...item,
    })),
  }
}

describe("UNI-88 the run list and the voiding switch", () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it("U1 with voidEnabled false a VOID run is not listed, the others are", async () => {
    api.apiRequest.mockResolvedValue(
      page([
        { settlementRunId: "run-void", status: "VOID", voidEnabled: false },
        { settlementRunId: "run-draft", status: "DRAFT", voidEnabled: false },
      ]),
    )

    const runs = await getSettlementRuns()

    expect(runs.map((run) => run.settlementRunId)).toEqual(["run-draft"])
  })

  it("U2 with voidEnabled true a VOID run is still listed", async () => {
    api.apiRequest.mockResolvedValue(
      page([
        { settlementRunId: "run-void", status: "VOID", voidEnabled: true },
        { settlementRunId: "run-draft", status: "DRAFT", voidEnabled: true },
      ]),
    )

    const runs = await getSettlementRuns()

    expect(runs.map((run) => run.settlementRunId)).toEqual(["run-void", "run-draft"])
  })

  it("U3 when the server sends no voidEnabled, a VOID run is still listed", async () => {
    api.apiRequest.mockResolvedValue(page([{ settlementRunId: "run-void", status: "VOID" }]))

    const runs = await getSettlementRuns()

    expect(runs.map((run) => run.settlementRunId)).toEqual(["run-void"])
  })
})
