import { describe, expect, it } from "vitest"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser } from "../../support/fakeApi"

describe("authStore", () => {
  it("U10 sessionEnded leaves no user and one SESSION_ENDED notice that consumeNotice clears", () => {
    // Given
    useAuthStore.getState().signedIn(aUser())

    // When
    useAuthStore.getState().sessionEnded()
    const afterEnd = { ...useAuthStore.getState() }
    const consumed = useAuthStore.getState().consumeNotice()

    // Then — Q15 (4)
    expect(afterEnd).toMatchObject({ status: "anonymous", user: null, notice: "SESSION_ENDED" })
    expect(consumed).toBe("SESSION_ENDED")
    expect(useAuthStore.getState().notice).toBeNull()
  })
})
