"use strict"

/**
 * Starts the Next.js dev server over HTTPS so a phone on the same Wi-Fi can use "my location" (UNI-91 Q32: a browser allows
 * location only on a secure page, and http://<LAN address> is not one).
 *
 * `next dev --experimental-https` runs `mkcert -install`, which fails on Windows when the root CA cannot be added to the
 * system store, and its certificate names only localhost. This script instead:
 *   1. finds the mkcert program that Next already downloaded (or one on PATH),
 *   2. makes a certificate for localhost and for every LAN address of this computer, WITHOUT `-install`
 *      (the computer does not need to trust it; the phone does),
 *   3. prints the https:// addresses and serves the public root CA file (never the key) on the local network so the phone
 *      can download it in Safari,
 *   4. starts `next dev` with that certificate on every network interface.
 *
 * Run it with `npm run dev:https`. Arguments after `--` go to `next dev` (for example `-p 3001`).
 * The certificate and key go to `frontend/certificates/`, which git ignores. Never share `rootCA-key.pem`.
 */

const { execFileSync, spawn } = require("node:child_process")
const fs = require("node:fs")
const http = require("node:http")
const os = require("node:os")
const path = require("node:path")

const root = path.resolve(__dirname, "..")
const certDir = path.join(root, "certificates")
const keyFile = path.join(certDir, "lan-key.pem")
const certFile = path.join(certDir, "lan.pem")
const hostsFile = path.join(certDir, "lan-hosts.txt")

/** Where Next keeps the mkcert program it downloads, per operating system. */
function cacheDir() {
  if (process.platform === "win32") return path.join(process.env.LOCALAPPDATA || "", "mkcert")
  if (process.platform === "darwin") return path.join(os.homedir(), "Library", "Caches", "mkcert")
  return path.join(process.env.XDG_CACHE_HOME || path.join(os.homedir(), ".cache"), "mkcert")
}

/** The mkcert program: the one Next downloaded, else one on PATH, else null. */
function findMkcert() {
  const dir = cacheDir()
  if (fs.existsSync(dir)) {
    const found = fs
      .readdirSync(dir)
      .filter((name) => /^mkcert/i.test(name) && !/\.(zip|tar|gz)$/i.test(name))
      .sort()
    if (found.length > 0) return path.join(dir, found[found.length - 1])
  }
  try {
    execFileSync("mkcert", ["-version"], { stdio: "ignore" })
    return "mkcert"
  } catch {
    return null
  }
}

/** Every IPv4 address of this computer other than loopback, plus any in DEV_HTTPS_HOSTS (comma separated). */
function lanAddresses() {
  const found = Object.values(os.networkInterfaces())
    .flat()
    .filter((entry) => entry && entry.family === "IPv4" && !entry.internal)
    .map((entry) => entry.address)
  const extra = (process.env.DEV_HTTPS_HOSTS || "").split(",").map((v) => v.trim()).filter(Boolean)
  return [...new Set([...found, ...extra])]
}

const mkcert = findMkcert()
if (!mkcert) {
  console.error(
    "mkcert was not found. Run `npx next dev --experimental-https` once (it downloads mkcert), stop it, then run this again, " +
      "or install mkcert (https://github.com/FiloSottile/mkcert).",
  )
  process.exit(1)
}

const addresses = lanAddresses()
const names = ["localhost", "127.0.0.1", "::1", ...addresses]
const signature = names.join(",")

const upToDate = fs.existsSync(certFile) && fs.existsSync(keyFile) && fs.existsSync(hostsFile) && fs.readFileSync(hostsFile, "utf8") === signature
if (!upToDate) {
  fs.mkdirSync(certDir, { recursive: true })
  try {
    // No -install: the root CA is made but not put in this computer's trust store (that step needs administrator rights).
    execFileSync(mkcert, ["-key-file", keyFile, "-cert-file", certFile, ...names], { stdio: "inherit" })
    fs.writeFileSync(hostsFile, signature)
  } catch (error) {
    console.error("mkcert could not make the certificate:", error instanceof Error ? error.message : error)
    process.exit(1)
  }
}

let caRoot = ""
try {
  caRoot = execFileSync(mkcert, ["-CAROOT"], { encoding: "utf8" }).trim()
} catch {
  caRoot = ""
}

const port = (() => {
  const index = process.argv.findIndex((arg) => arg === "-p" || arg === "--port")
  return index >= 0 && process.argv[index + 1] ? process.argv[index + 1] : process.env.PORT || "3000"
})()

console.log("\nHTTPS dev server for a phone on the same Wi-Fi")
console.log(`  This computer:  https://localhost:${port}`)
addresses.forEach((address) => console.log(`  Phone:          https://${address}:${port}`))
const caFile = caRoot ? path.join(caRoot, "rootCA.pem") : ""
if (caFile && fs.existsSync(caFile)) {
  // Only this one public file is served; the key (rootCA-key.pem) is never read or sent.
  const caPort = Number(process.env.DEV_HTTPS_CA_PORT || 3999)
  http
    .createServer((request, response) => {
      if (request.url !== "/rootCA.crt") {
        response.writeHead(404)
        response.end()
        return
      }
      response.writeHead(200, { "Content-Type": "application/x-x509-ca-cert", "Content-Disposition": 'attachment; filename="rootCA.crt"' })
      fs.createReadStream(caFile).pipe(response)
    })
    .on("error", (error) => console.warn("Could not serve the root certificate:", error.message))
    .listen(caPort, "0.0.0.0")
  console.log('\nTrust the certificate on the phone once (mkcert README, "Mobile devices"):')
  addresses.forEach((address) => console.log(`  1. In Safari open  http://${address}:${caPort}/rootCA.crt  and allow the profile download`))
  console.log("  2. Settings > Profile Downloaded > Install")
  console.log("  3. Settings > General > About > Certificate Trust Settings > turn on full trust for the mkcert certificate")
  console.log(`  The file is ${caFile}. Never share rootCA-key.pem.\n`)
}

const nextBin = require.resolve("next/dist/bin/next")
const child = spawn(
  process.execPath,
  [nextBin, "dev", "--experimental-https", "--experimental-https-key", keyFile, "--experimental-https-cert", certFile, "-H", "0.0.0.0", ...process.argv.slice(2)],
  { cwd: root, stdio: "inherit" },
)
child.on("exit", (code) => process.exit(code === null ? 1 : code))
process.on("SIGINT", () => child.kill("SIGINT"))
process.on("SIGTERM", () => child.kill("SIGTERM"))
