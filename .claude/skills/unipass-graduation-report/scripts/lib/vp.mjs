import { spawn, spawnSync } from "node:child_process"
import { existsSync, readFileSync, readdirSync } from "node:fs"
import { homedir } from "node:os"
import { join } from "node:path"
import { fail } from "./xml.mjs"

const WINDOWS_VP_HOMES = [
  "C:/Program Files/Visual Paradigm CE 18.1",
  "C:/Program Files/Visual Paradigm CE 17.2",
  "C:/Program Files/Visual Paradigm 18.0",
]

/**
 * Linux and macOS: an InstallFree archive unpacked in the home directory, or the .sh installer
 * run into the home directory (no root). Folder names look like Visual_Paradigm_CE_17.2; any
 * folder under these roots that starts with "Visual" and holds scripts/ImportXML.sh is a candidate.
 * UNTESTED against a real Linux install: written from the official command-line documentation.
 */
function unixVpHomes() {
  const roots = [join(homedir(), "opt"), homedir(), "/opt"]
  const found = []
  for (const root of roots) {
    let names = []
    try {
      names = readdirSync(root)
    } catch {
      continue
    }
    for (const name of names.sort().reverse()) if (/^Visual[ _-]?Paradigm/i.test(name)) found.push(join(root, name))
  }
  return found
}

const SCRIPT_EXT = process.platform === "win32" ? "bat" : "sh"

export function findVpHome(explicit) {
  const env = process.env.VP_HOME
  const candidates = explicit ? [explicit] : env ? [env] : process.platform === "win32" ? WINDOWS_VP_HOMES : unixVpHomes()
  const home = candidates.find((dir) => existsSync(join(dir, "scripts", `ImportXML.${SCRIPT_EXT}`)))
  if (!home) fail(`Visual Paradigm not found (looked for scripts/ImportXML.${SCRIPT_EXT}). Tried: ${candidates.join(", ") || "nothing"}. Pass --vp-home or set VP_HOME.`)
  return home
}

/**
 * Opens a project in the Visual Paradigm window so the human can move shapes by hand.
 * Starts the vendor's own launcher detached and returns at once (needs a desktop session).
 */
export function openVpProject(vpHome, vppPath) {
  const launcher = process.platform === "win32" ? join(vpHome, "bin", "Visual_Paradigm.exe") : join(vpHome, "bin", "Visual_Paradigm")
  if (!existsSync(launcher)) fail(`${launcher} not found`)
  const child = spawn(launcher, [vppPath], { detached: true, stdio: "ignore", cwd: join(vpHome, "bin") })
  child.unref()
}

/**
 * Windows: runs the command-line class with the classpath its own .bat file uses.
 * Linux and macOS: runs the vendor's own .sh script from the install folder, headless, so no
 * classpath is parsed from a file whose format was not checked.
 */
export function runVpCommand(vpHome, command, args) {
  let result
  if (process.platform === "win32") {
    const bat = readFileSync(join(vpHome, "scripts", `${command}.bat`), "utf8")
    const classpath = bat.match(/-cp "([^"]+)"/)?.[1]
    if (!classpath) fail(`Cannot read the classpath from ${command}.bat`)
    const java = join(vpHome, "jre", "bin", "java.exe")
    result = spawnSync(java, ["-Xms256m", "-Xmx1024m", "-Djava.awt.headless=true", "-cp", classpath, `com.vp.cmd.${command}`, ...args], { cwd: join(vpHome, "bin"), encoding: "utf8" })
  } else {
    const script = join(vpHome, "scripts", `${command}.sh`)
    if (!existsSync(script)) fail(`${script} not found`)
    result = spawnSync("sh", [script, ...args], {
      cwd: join(vpHome, "bin"),
      encoding: "utf8",
      env: { ...process.env, JAVA_TOOL_OPTIONS: `-Djava.awt.headless=true ${process.env.JAVA_TOOL_OPTIONS ?? ""}`.trim() },
    })
  }
  const output = `${result.stdout ?? ""}${result.stderr ?? ""}`
  if (result.status !== 0 || /Exception|failed!/i.test(withoutHostProbeNoise(output))) fail(`${command} failed:\n${output}`)
  return output
}

/**
 * Visual Paradigm runs "wmic" to read the machine id. Windows 11 no longer ships it, so every
 * command prints an IOException stack trace and still succeeds. Drop that trace before judging.
 */
function withoutHostProbeNoise(output) {
  return output
    .split(/\r?\n/)
    .filter((line) => !/wmic|CreateProcess error=2|^\s+at |^\s+\.\.\. \d+ more/.test(line))
    .join("\n")
}
