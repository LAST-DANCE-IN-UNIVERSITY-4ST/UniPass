#!/usr/bin/env node
// Copies the web files the mobile app shares, verbatim, into mobile/src with the same folder layout, so their relative
// imports keep working. Run it after a shared file changes on the web: node scripts/sync-mobile-shared.mjs
// Only pure TypeScript is copied (types, API services, formatters, dictionaries). Anything that touches the DOM,
// Ant Design or Next.js stays on the web side. UNI-83 Q13 = A.
import { cpSync, existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from "node:fs"
import { dirname, join, resolve } from "node:path"
import { fileURLToPath } from "node:url"

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..")
const from = join(root, "frontend/src")
const to = join(root, "mobile/src")

// Files and folders, relative to frontend/src. A folder copies its direct .ts and .json files.
const SHARED = [
  "types",
  "lib/i18n/dictionaries",
  "lib/i18n/i18nContext.tsx",
  "lib/util/uuid.ts",
  "stores/authStore.ts",
  "services/authService.ts",
  "services/entitlementService.ts",
  "services/fareMediumService.ts",
  "services/identityService.ts",
  "services/networkCatalogService.ts",
  "services/passengerProfileService.ts",
  "services/rideService.ts",
  "services/ticketOrderService.ts",
  "services/ticketRecommendationService.ts",
  "services/timetableService.ts",
  "services/transitAccountService.ts",
  "services/walletService.ts",
  "features/wallet/lib/ledgerLabel.ts",
  "features/wallet/lib/topUpFlow.ts",
  "features/tickets/lib/productLabel.ts",
  "features/tickets/lib/ticketErrorMessage.ts",
  "features/tickets/lib/ticketGrouping.ts",
  "features/ride/lib/formatRideDistance.ts",
  "features/ride/lib/rideFilter.ts",
  "features/timetable/lib/schedule.ts",
  "features/card/lib/pickQrTicket.ts",
  "features/gate/lib/mapGeometry.ts",
  "features/profile/lib/accessLabel.ts",
  "features/auth/lib/authErrorMessage.ts",
  "features/auth/lib/passwordPolicy.ts",
  "features/auth/lib/restoreSession.ts",
  "features/clearing/lib/clearingFormat.ts",
]
const SKIP = new Set(["pdfmake.d.ts"])

let copied = 0
for (const entry of SHARED) {
  const source = join(from, entry)
  if (!existsSync(source)) {
    console.error(`missing: frontend/src/${entry}`)
    process.exitCode = 1
    continue
  }
  const target = join(to, entry)
  mkdirSync(dirname(target), { recursive: true })
  if (entry.includes(".") && !entry.endsWith("dictionaries")) {
    cpSync(source, target)
    copied += 1
    continue
  }
  mkdirSync(target, { recursive: true })
  for (const name of readdirSync(source)) {
    if (SKIP.has(name) || !/\.(ts|json)$/.test(name)) continue
    cpSync(join(source, name), join(target, name))
    copied += 1
  }
}

// Keys only the app uses live in mobile/i18n/mobile.<locale>.json and are merged into the copied dictionaries, so a sync never
// loses them and the web dictionaries stay free of them.
function merge(target, extra) {
  for (const [key, value] of Object.entries(extra)) {
    if (value && typeof value === "object" && !Array.isArray(value)) {
      target[key] = merge(typeof target[key] === "object" && target[key] !== null ? target[key] : {}, value)
    } else {
      target[key] = value
    }
  }
  return target
}
for (const locale of ["vi", "en"]) {
  const extraFile = join(root, `mobile/i18n/mobile.${locale}.json`)
  if (!existsSync(extraFile)) continue
  const dictionaryFile = join(to, `lib/i18n/dictionaries/${locale}.json`)
  const merged = merge(JSON.parse(readFileSync(dictionaryFile, "utf8")), JSON.parse(readFileSync(extraFile, "utf8")))
  writeFileSync(dictionaryFile, `${JSON.stringify(merged, null, 2)}\n`)
}
console.log(`synced ${copied} files into mobile/src`)
