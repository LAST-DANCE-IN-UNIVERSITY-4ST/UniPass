import { describe, expect, it } from "vitest"
import * as auth from "../../../src/services/authService"
import { aUser, installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const user = aUser()

// SPECS §3: each function, its method, path under NEXT_PUBLIC_API_BASE_PATH=/api/v1, body and the data it reads.
const ROUTES = [
  { id: "login", call: () => auth.login({ email: "a@b.vn", password: "Password@123" }), method: "POST", path: "/api/v1/auth/login", body: { email: "a@b.vn", password: "Password@123" }, data: { otpRequired: true } },
  { id: "verifyLoginOtp", call: () => auth.verifyLoginOtp({ email: "a@b.vn", code: "123456" }), method: "POST", path: "/api/v1/auth/login/verify-otp", body: { email: "a@b.vn", code: "123456" }, data: user },
  { id: "resendLoginOtp", call: () => auth.resendLoginOtp({ email: "a@b.vn" }), method: "POST", path: "/api/v1/auth/login/resend-otp", body: { email: "a@b.vn" }, data: undefined },
  { id: "register", call: () => auth.register({ fullName: "Nguyễn Văn A", email: "a@b.vn", password: "Password@123" }), method: "POST", path: "/api/v1/auth/register", body: { fullName: "Nguyễn Văn A", email: "a@b.vn", password: "Password@123" }, data: undefined },
  { id: "verifyRegistration", call: () => auth.verifyRegistration({ email: "a@b.vn", code: "123456", fullName: "Nguyễn Văn A" }), method: "POST", path: "/api/v1/auth/register/verify-otp", body: { email: "a@b.vn", code: "123456", fullName: "Nguyễn Văn A" }, data: user },
  { id: "resendRegistrationOtp", call: () => auth.resendRegistrationOtp({ email: "a@b.vn" }), method: "POST", path: "/api/v1/auth/register/resend-otp", body: { email: "a@b.vn" }, data: undefined },
  { id: "requestPasswordReset", call: () => auth.requestPasswordReset({ email: "a@b.vn" }), method: "POST", path: "/api/v1/auth/forgot-password", body: { email: "a@b.vn" }, data: undefined },
  { id: "verifyPasswordResetOtp", call: () => auth.verifyPasswordResetOtp({ email: "a@b.vn", code: "123456" }), method: "POST", path: "/api/v1/auth/forgot-password/verify-otp", body: { email: "a@b.vn", code: "123456" }, data: undefined },
  { id: "resetPassword", call: () => auth.resetPassword({ email: "a@b.vn", code: "123456", newPassword: "Password@123" }), method: "POST", path: "/api/v1/auth/reset-password", body: { email: "a@b.vn", code: "123456", newPassword: "Password@123" }, data: undefined },
  { id: "getCurrentUser", call: () => auth.getCurrentUser(), method: "GET", path: "/api/v1/auth/me", body: undefined, data: user },
  { id: "logout", call: () => auth.logout(), method: "POST", path: "/api/v1/auth/logout", body: undefined, data: undefined },
  { id: "changePassword", call: () => auth.changePassword({ currentPassword: "Old@12345", newPassword: "Password@123" }), method: "POST", path: "/api/v1/auth/change-password", body: { currentPassword: "Old@12345", newPassword: "Password@123" }, data: undefined },
]

describe("authService", () => {
  it.each(ROUTES)("T6 $id sends $method $path with the SPECS §3 body", async ({ call, method, path, body, data }) => {
    // Given
    setCsrfCookie()
    const calls = installFakeApi({ [`${method} ${path}`]: ok(data) })

    // When
    await call()

    // Then — SPECS §1.1 mục 3, §3
    expect(calls).toHaveLength(1)
    expect(calls[0]).toMatchObject({ method, url: path, body })
  })
})
