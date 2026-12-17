/** DTOs of the UNI-13 `/auth` API (UNI-14 SPECS §3). Field names match the Spring Boot classes. */

export type UserType = "STAFF" | "PASSENGER"

/** `CurrentUserResponse.java`. */
export interface CurrentUser {
  userAccountId: string
  userType: UserType
  email: string
  fullName?: string
  organizationId?: number
  /** e.g. TRANSERCO, METRO — from tblOrganization. */
  organizationCode?: string
  /** e.g. BUS_OPERATOR, METRO_OPERATOR — from tblOrganization. */
  organizationType?: string
  roles: string[]
  permissions: string[]
  mustChangePassword: boolean
}

/** `CsrfTokenResponse.java`. */
export interface CsrfToken {
  headerName: string
  token: string
}

export interface LoginRequest {
  email: string
  password: string
}

/** `LoginResponse.java`: staff get `otpRequired = true` and no user; a passenger gets the user. */
export interface LoginResponse {
  otpRequired: boolean
  user?: CurrentUser
}

export interface EmailRequest {
  email: string
}

export interface OtpVerifyRequest {
  email: string
  code: string
}

export interface PassengerRegisterRequest {
  fullName: string
  email: string
  password: string
}

export interface PassengerVerifyRequest {
  email: string
  code: string
  fullName: string
}

export interface ResetPasswordRequest {
  email: string
  code: string
  newPassword: string
}

export interface ChangePasswordRequest {
  currentPassword: string
  newPassword: string
}
