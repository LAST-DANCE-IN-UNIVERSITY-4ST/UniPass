#!/usr/bin/env node
/**
 * One command from Mermaid to a checked Visual Paradigm project.
 *   Mermaid (.mmd, written by the AI)
 *     1. mermaid-to-spec.mjs   -> <project>.uc.json   (parse; error names file and line)
 *     2. uc-to-vpp.mjs --lint-only -> UML 2.5.1 standards lint (Kiên, UNI-96 merge), then the repo check
 *     2b verify-diagrams.mjs   -> must have 0 errors  (names, types, keys, endpoints, methods, SRS codes)
 *     3. verify-diagrams.mjs --describe -> <project>.describe.md (text for the paragraph under each figure)
 *     4. uc-to-vpp.mjs         -> <project>.vpp + img/*.png (Visual Paradigm CE, Windows or Linux)
 *     5. verify-diagrams.mjs --check-images --final -> the PNG belongs to this JSON
 *
 * Usage (repo root):
 *   node .cursor/skills/unipass-graduation-report/scripts/mermaid-to-vpp.mjs <dir-with-.mmd> --project <name> [--out-dir DIR] [--check-only] [--vp-home DIR]
 *
 * --check-only stops after step 3 (Linux, macOS, or no Visual Paradigm). A figure that was not
 * rendered is reported as "NOT RENDERED" and is never sent to the Doc.
 */
import { existsSync, mkdirSync, writeFileSync } from "node:fs"
import { dirname, join, resolve } from "node:path"
import { spawnSync } from "node:child_process"
import { fileURLToPath } from "node:url"
import { findVpHome } from "./lib/vp.mjs"

const here = dirname(fileURLToPath(import.meta.url))
const args = process.argv.slice(2)
const flag = (name) => args.includes(name)
const value = (name) => (args.includes(name) ? args[args.indexOf(name) + 1] : null)

const input = args.find((a) => !a.startsWith("--") && ![value("--project"), value("--out-dir"), value("--vp-home")].includes(a))
const project = value("--project")
if (!input || !project) {
  console.error("Usage: mermaid-to-vpp.mjs <dir-with-.mmd> --project <name> [--out-dir DIR] [--check-only] [--vp-home DIR]")
  process.exit(2)
}
const outDir = resolve(value("--out-dir") ?? join(resolve(input), ".."))
mkdirSync(outDir, { recursive: true })
const spec = join(outDir, `${project}.uc.json`)

function run(label, script, scriptArgs, { capture = false } = {}) {
  console.log(`\n== ${label}`)
  const r = spawnSync("node", [join(here, script), ...scriptArgs], { encoding: "utf8" })
  if (capture) return r
  process.stdout.write(r.stdout ?? "")
  process.stderr.write(r.stderr ?? "")
  if (r.status !== 0) {
    console.error(`\nSTOP at "${label}". Fix the Mermaid file named above and run again. Nothing was rendered or sent.`)
    process.exit(1)
  }
  return r
}

run("1 Mermaid to spec", "mermaid-to-spec.mjs", [resolve(input), "--project", project, "--out", spec])
run("2 UML standards lint and repo check", "uc-to-vpp.mjs", [spec, "--lint-only"])
run("2b Repo check (names, types, keys, endpoints, codes)", "verify-diagrams.mjs", [spec])

const described = run("3 Text for the figures", "verify-diagrams.mjs", [spec, "--describe"], { capture: true })
const describePath = join(outDir, `${project}.describe.md`)
writeFileSync(describePath, described.stdout)
console.log(`written ${describePath}`)

if (flag("--check-only")) {
  console.log("\nNOT RENDERED (--check-only). Source and text are checked. Render on Windows with Visual Paradigm CE before any figure goes to the Doc.")
  process.exit(0)
}
try {
  findVpHome(value("--vp-home"))
} catch (e) {
  console.log(`\nNOT RENDERED: ${e.message}\nInstall Visual Paradigm CE (see README.md), set VP_HOME, or use --check-only. The source and the text above are checked.`)
  process.exit(0)
}
const render = ["--vp-home"].flatMap((f) => (value(f) ? [f, value(f)] : []))
run("4 Render with Visual Paradigm", "uc-to-vpp.mjs", [spec, "--out", outDir, ...render])
run("5 Prove the PNG matches the JSON", "verify-diagrams.mjs", [spec, "--check-images", "--final"])
console.log(`\nDone. Now look at every PNG in ${join(outDir, "img")} (Read tool) against the checklist in references/vpp-recipe.md section 3, then register the figures.`)
void existsSync
