#!/usr/bin/env node
// Draws every module diagram written by db-modules.mjs, one Visual Paradigm project per diagram, and puts the PNGs in <out>/img.
// Usage: node db-modules-render.mjs <mermaid-dir> [--only erd-m1-tuan-anh,cls-m2-kien]
import { readdirSync, statSync } from "node:fs"
import { dirname, join, resolve } from "node:path"
import { spawnSync } from "node:child_process"
import { fileURLToPath } from "node:url"

const here = dirname(fileURLToPath(import.meta.url))
const args = process.argv.slice(2)
const dir = resolve(args.find((a) => !a.startsWith("--")) ?? "docs/specs/db/modules/mermaid")
const only = args.includes("--only") ? args[args.indexOf("--only") + 1].split(",") : null
const out = resolve(dir, "..")
let failed = 0
for (const name of readdirSync(dir).filter((n) => statSync(join(dir, n)).isDirectory() && (!only || only.includes(n))).sort()) {
  console.log(`\n##### ${name}`)
  const r = spawnSync("node", [join(here, "mermaid-to-vpp.mjs"), join(dir, name), "--project", name, "--out-dir", out], { encoding: "utf8" })
  const text = `${r.stdout ?? ""}${r.stderr ?? ""}`
  console.log(text.split("\n").filter((l) => /ERROR|STOP|failed|Error|^Done|error\(s\)/.test(l)).slice(0, 6).join("\n"))
  if (r.status !== 0) failed++
}
process.exit(failed ? 1 : 0)
