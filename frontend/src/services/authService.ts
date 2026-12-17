import { clearAllRegistrationDrafts } from "../lib/storage/registrationDraft"
import { ApiError, apiRequest } from "../lib/api/apiClient"
import type {
  ChangePasswordRequest,
  CurrentUser,
  EmailRequest,
  LoginRequest,
  LoginResponse,
  OtpVerifyRequest,
  PassengerRegisterRequest,
  PassengerVerifyRequest,
  ResetPasswordRequest,
} from "../types/auth"

function isStringArray(value: unknown): value is string[] {
  return Array.isArray(value) && value.every((item) => typeof item === "string")
}

/** Narrows `data` to the user shape of `CurrentUserResponse.java`; anything else is an unreadable answer (SPECS §3; F2). */
function toCurrentUser(data: unknown): CurrentUser {
  const user = data as Partial<Record<keyof CurrentUser, unknown>> | null
  if (
    user !== null &&
    typeof user === "object" &&
    typeof user.userAccountId === "string" &&
    (user.userType === "STAFF" || user.userType === "PASSENGER") &&
    typeof user.email === "string" &&
    isStringArray(user.roles) &&
    isStringArray(user.permissions) &&
    typeof user.mustChangePassword === "boolean"
  ) {
    return {
      userAccountId: user.userAccountId,
      userType: user.userType,
      email: user.email,
      fullName: typeof user.fullName === "string" ? user.fullName : undefined,
      organizationId: typeof user.organizationId === "number" ? user.organizationId : undefined,
      roles: user.roles,
      permissions: user.permissions,
      mustChangePassword: user.mustChangePassword,
    }
  }
  throw new ApiError(0, "")
}

/** Narrows `data` of `POST /auth/login` (`LoginResponse.java`). */
function toLoginResponse(data: unknown): LoginResponse {
  const response = data as { otpRequired?: unknown; user?: unknown } | null
  if (response === null || typeof response !== "object" || typeof response.otpRequired !== "boolean") {
    throw new ApiError(0, "")
  }
  return response.otpRequired ? { otpRequired: true } : { otpRequired: false, user: toCurrentUser(response.user) }
}

/** Email and password for staff and passengers; staff get `otpRequired`, a passenger is logged in (srs-01 UP-IAM-21, 24, 26). */
export async function login(request: LoginRequest): Promise<LoginResponse> {
  return toLoginResponse(await apiRequest<unknown>("/auth/login", { method: "POST", body: request }))
}

/** Staff login step 2: the emailed code starts the staff session (srs-01 UP-IAM-21). */
export async function verifyLoginOtp(request: OtpVerifyRequest): Promise<CurrentUser> {
  return toCurrentUser(await apiRequest<unknown>("/auth/login/verify-otp", { method: "POST", body: request }))
}

/** Sends a new staff login code; same answer whether a mail went out or not (UNI-13 Q64b). */
export function resendLoginOtp(request: EmailRequest): Promise<void> {
  return apiRequest<void>("/auth/login/resend-otp", { method: "POST", body: request })
}

/** Passenger sign-up: emails a REGISTER code; the name is stored only at verify (srs-01 UP-IAM-18). */
export function register(request: PassengerRegisterRequest): Promise<void> {
  return apiRequest<void>("/auth/register", { method: "POST", body: request })
}

/** Passenger sign-up code with the name again; activates the account and logs the passenger in (srs-01 UP-IAM-18, 24). */
export async function verifyRegistration(request: PassengerVerifyRequest): Promise<CurrentUser> {
  return toCurrentUser(await apiRequest<unknown>("/auth/register/verify-otp", { method: "POST", body: request }))
}

/** Sends a new sign-up code to a pending passenger (srs-01 UP-IAM-22). */
export function resendRegistrationOtp(request: EmailRequest): Promise<void> {
  return apiRequest<void>("/auth/register/resend-otp", { method: "POST", body: request })
}

/** Forgot password step 1; same answer whether the email exists or not (srs-01 UP-IAM-13, UNI-13 Q66). */
export function requestPasswordReset(request: EmailRequest): Promise<void> {
  return apiRequest<void>("/auth/forgot-password", { method: "POST", body: request })
}

/** Forgot password step 2: checks the code without using it (UNI-13 Q79). */
export function verifyPasswordResetOtp(request: OtpVerifyRequest): Promise<void> {
  return apiRequest<void>("/auth/forgot-password/verify-otp", { method: "POST", body: request })
}

/** Forgot password step 3: the code sets the new password and ends every session (srs-01 UP-IAM-13, 25). */
export function resetPassword(request: ResetPasswordRequest): Promise<void> {
  return apiRequest<void>("/auth/reset-password", { method: "POST", body: request })
}

/** The logged-in user with roles and permissions valid now (srs-01 UP-IAM-04, UP-IAM-09). */
export async function getCurrentUser(): Promise<CurrentUser> {
  return toCurrentUser(await apiRequest<unknown>("/auth/me"))
}

/** Ends the server session at once (srs-01 UP-IAM-25). */
export async function logout(): Promise<void> {
  // The photos of an unfiled registration must not stay on a shared browser (UNI-97 SPECS 4.16 Q115).
  await clearAllRegistrationDrafts()
  return apiRequest<void>("/auth/logout", { method: "POST" })
}

/** Changes the password with the current one; other sessions end (srs-01 UP-IAM-25, UP-IAM-27). */
export function changePassword(request: ChangePasswordRequest): Promise<void> {
  return apiRequest<void>("/auth/change-password", { method: "POST", body: request })
}
