import fs from "node:fs"
import path from "node:path"

/** Read KEY=value from repo-root `.env` (never print secrets). */
export function readRootEnv(key: string): string | undefined {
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

export function staffCredentials(localPart: string): { email: string; password: string } {
  const domain = process.env.PLAYWRIGHT_STAFF_DOMAIN ?? readRootEnv("SEED_STAFF_EMAIL_DOMAIN") ?? "unipass.local"
  const password = process.env.PLAYWRIGHT_STAFF_PASSWORD ?? readRootEnv("SEED_STAFF_PASSWORD")
  if (!password) {
    throw new Error("Missing SEED_STAFF_PASSWORD (or PLAYWRIGHT_STAFF_PASSWORD) in repo .env")
  }
  return { email: `${localPart}@${domain}`, password }
}
