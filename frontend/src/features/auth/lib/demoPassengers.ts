/** WalletDemoSeeder creates the three pax accounts. The four category demos require prior registration. */
const DEMO_PASSENGER_ENTRIES = [
  { localPart: "pax01", key: "emptyWallet", fallback: "PAX01 · Ví trống", seeded: true },
  { localPart: "pax02", key: "fundedWallet", fallback: "PAX02 · Ví có tiền", seeded: true },
  { localPart: "pax03", key: "suspendedWallet", fallback: "PAX03 · Ví bị khóa", seeded: true },
  { localPart: "passenger.normal", key: "normal", fallback: "Hành khách thường", seeded: false },
  { localPart: "passenger.student", key: "student", fallback: "Sinh viên", seeded: false },
  { localPart: "passenger.poor", key: "poorHousehold", fallback: "Hộ nghèo", seeded: false },
  { localPart: "passenger.senior", key: "senior", fallback: "Người trên 60 tuổi", seeded: false },
] as const

export interface DemoPassengerAccount {
  email: string
  seeded: boolean
  /** Suffix of the `auth.login.demoPassengers.*` dictionary key. */
  key: (typeof DEMO_PASSENGER_ENTRIES)[number]["key"]
  fallback: string
}

/** An empty domain hides the box, like the staff demo box. */
export function demoPassengerAccounts(domain: string | undefined): DemoPassengerAccount[] {
  const trimmed = domain?.trim() ?? ""
  if (!trimmed) return []
  return DEMO_PASSENGER_ENTRIES.map((entry) => ({
    email: `${entry.localPart}@${trimmed}`,
    seeded: entry.seeded,
    key: entry.key,
    fallback: entry.fallback,
  }))
}
