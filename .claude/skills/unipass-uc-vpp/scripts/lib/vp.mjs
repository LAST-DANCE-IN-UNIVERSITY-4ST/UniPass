import { spawnSync } from "node:child_process"
import { existsSync, readFileSync } from "node:fs"
import { join } from "node:path"
import { fail } from "./xml.mjs"

const DEFAULT_VP_HOMES = [
  "C:/Program Files/Visual Paradigm CE 18.1",
  "C:/Program Files/Visual Paradigm CE 17.2",
  "C:/Program Files/Visual Paradigm 18.0",
]

export function findVpHome(explicit) {
  const candidates = explicit ? [explicit] : DEFAULT_VP_HOMES
  const home = candidates.find((dir) => existsSync(join(dir, "scripts", "ImportXML.bat")))
  if (!home) fail(`Visual Paradigm not found. Tried: ${candidates.join(", ")}. Pass --vp-home or set VP_HOME.`)
  return home
}

/** Runs a Visual Paradigm command-line class with the classpath its own .bat file uses. */
export function runVpCommand(vpHome, command, args) {
  const bat = readFileSync(join(vpHome, "scripts", `${command}.bat`), "utf8")
  const classpath = bat.match(/-cp "([^"]+)"/)?.[1]
  if (!classpath) fail(`Cannot read the classpath from ${command}.bat`)
  const java = join(vpHome, "jre", "bin", "java.exe")
  const result = spawnSync(
    java,
    ["-Xms256m", "-Xmx1024m", "-Djava.awt.headless=true", "-cp", classpath, `com.vp.cmd.${command}`, ...args],
    { cwd: join(vpHome, "bin"), encoding: "utf8" },
  )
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
