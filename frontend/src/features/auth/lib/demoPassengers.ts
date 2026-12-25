/** Demo passenger accounts for quick login on /login. They are not seeded: register them with these emails first. */
const DEMO_PASSENGER_ENTRIES = [
  { localPart: "passenger.normal", key: "normal", fallback: "Hành khách thường" },
  { localPart: "passenger.student", key: "student", fallback: "Sinh viên" },
  { localPart: "passenger.poor", key: "poorHousehold", fallback: "Hộ nghèo" },
  { localPart: "passenger.senior", key: "senior", fallback: "Người trên 60 tuổi" },
] as const

export interface DemoPassengerAccount {
  email: string
  /** Suffix of the `auth.login.demoPassengers.*` dictionary key. */
  key: (typeof DEMO_PASSENGER_ENTRIES)[number]["key"]
  fallback: string
}

/** An empty domain hides the box, like the staff demo box. */
export function demoPassengerAccounts(domain: string | undefined): DemoPassengerAccount[] {
  const trimmed = domain?.trim() ?? ""
  if (!trimmed) return []
  return DEMO_PASSENGER_ENTRIES.map(({ localPart, key, fallback }) => ({
    email: `${localPart}@${trimmed}`,
    key,
    fallback,
  }))
}
