import { describe, expect, it } from "vitest"
import { restoreSession } from "../../../src/features/auth/lib/restoreSession"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser, fail, installFakeApi, ok, type FakeReply } from "../../support/fakeApi"

const user = aUser()

// SPECS §1.4 mục 15 (Q15 (2)) and mục 19; status texts from ErrorCode.UNAUTHENTICATED, PASSWORD_CHANGE_REQUIRED.
const ANSWERS: { id: string; reply: FakeReply; status: string; user: unknown }[] = [
  { id: "200 logged in", reply: ok(user), status: "authenticated", user },
  { id: "401 not logged in", reply: fail(401, "Chưa đăng nhập hoặc phiên đã hết hạn"), status: "anonymous", user: null },
  { id: "403 must change password", reply: fail(403, "Bạn cần đổi mật khẩu trước khi dùng chức năng khác"), status: "passwordChangeRequired", user: null },
]

describe("restoreSession", () => {
  it.each(ANSWERS)("T20 GET /auth/me $id", async ({ reply, status, user: expectedUser }) => {
    // Given
    installFakeApi({ "GET /api/v1/auth/me": reply })

    // When
    await restoreSession()

    // Then
    expect(useAuthStore.getState()).toMatchObject({ status, user: expectedUser })
  })
})
