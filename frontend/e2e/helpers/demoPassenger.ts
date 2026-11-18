import fs from "node:fs"
import path from "node:path"

/** Read KEY=value from repo-root `.env` (never print secrets). */
function readRootEnv(key: string): string | undefined {
  const envPath = path.resolve(__dirname, "../../../.env")
  if (!fs.existsSync(envPath)) return undefined
  const line = fs
    .readFileSync(envPath, "utf8")
    .split("\n")
    .find((row) => row.startsWith(`${key}=`))
  if (!line) return undefined
  let value = line.slice(key.length + 1).trim()
  if (
    (value.startsWith("'") && value.endsWith("'")) ||
    (value.startsWith('"') && value.endsWith('"'))
  ) {
    value = value.slice(1, -1)
  }
  return value || undefined
}

/** Seeded wallet demo passenger (WalletDemoSeeder): pax02@<SEED_STAFF_EMAIL_DOMAIN>. */
export function demoPassengerCredentials(): { email: string; password: string } {
  const email =
    process.env.PLAYWRIGHT_PASSENGER_EMAIL ??
    (() => {
      const domain = readRootEnv("SEED_STAFF_EMAIL_DOMAIN") ?? "unipass.local"
      return `pax02@${domain}`
    })()
  const password =
    process.env.PLAYWRIGHT_PASSENGER_PASSWORD ?? readRootEnv("SEED_STAFF_PASSWORD")
  if (!password) {
    throw new Error(
      "Missing password: set PLAYWRIGHT_PASSENGER_PASSWORD or SEED_STAFF_PASSWORD in repo .env",
    )
  }
  return { email, password }
}
