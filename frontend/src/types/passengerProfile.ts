/** The passenger's own profile, from GET /passengers/me/profile. The phone is masked by the server (UNI-90). */
export type PassengerProfileDto = {
  fullName: string
  dateOfBirth: string | null
  gender: "MALE" | "FEMALE" | "OTHER" | null
  email: string | null
  phoneMasked: string | null
  preferredLanguage: "vi" | "en"
  verificationLevel: string
}

/** Send only the fields to change. An empty phoneNumber or gender removes it. The date of birth is accepted once. */
export type UpdateProfileBody = {
  dateOfBirth?: string
  gender?: "MALE" | "FEMALE" | "OTHER" | ""
  phoneNumber?: string
  preferredLanguage?: "vi" | "en"
}
