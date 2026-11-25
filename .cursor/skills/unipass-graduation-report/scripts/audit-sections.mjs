#!/usr/bin/env node
/**
 * Update pass: checks every local section draft in docs/report/doc-sections/ against the current rules, so a
 * section written earlier is not left behind when the rules, the code or the sources move on. Offline, read-only.
 *
 *   node .cursor/skills/unipass-graduation-report/scripts/audit-sections.mjs [--since-ledger]
 *
 * Checks per draft: code identifiers or Jira/SRS codes in the text; names of team members; a citation [n] that no
 * reference file defines; a detail use case figure with no bold "● Use case: ..." line; a caption label used twice
 * with different titles. With --since-ledger it also says how many commits touched the server or frontend after the
 * commit written in the section's ledger (docs/report/evidence/<same name>.md), the signal to rerun code-trace.mjs
 * with --since and regenerate. Exit code 1 when anything needs an update.
 */
import { existsSync, readFileSync, readdirSync } from "node:fs"
import { join, resolve } from "node:path"
import { spawnSync } from "node:child_process"

const root = spawnSync("git", ["rev-parse", "--show-toplevel"], { encoding: "utf8" }).stdout.trim()
const dir = join(root, "docs/report/doc-sections")
const evid = join(root, "docs/report/evidence")
const withLedger = process.argv.includes("--since-ledger")
const files = readdirSync(dir).filter((f) => f.endsWith(".md") && !f.startsWith("danh-muc") && !f.startsWith("4-6-"))

const defined = new Set()
for (const f of readdirSync(dir).filter((f) => f.startsWith("4-6-"))) {
  for (const m of readFileSync(join(dir, f), "utf8").matchAll(/^\[(\d+)\]\s/gm)) defined.add(Number(m[1]))
}

const rules = [
  [/`/, "backtick (code in running text)"],
  [/\/api\/|tbl[A-Z]|\bUNI-\d+|\bUP-[A-Z]+-\d+|\bQ\d{1,3}\b/, "code identifier, Jira key, SRS code or Q number"],
  [/Tuấn Anh|\bKiên\b|\bBảo\b/, "name of a team member (the split of work is filled in at the end)"],
]
const head = spawnSync("git", ["rev-parse", "--short", "HEAD"], { encoding: "utf8" }).stdout.trim()
const labels = new Map()
let issues = 0
const say = (file, msg) => {
  issues++
  console.log(`${file}: ${msg}`)
}

for (const f of files) {
  const text = readFileSync(join(dir, f), "utf8")
  // Design sections (2.3.1 classes, 2.3.2 database, 2.3.3 sequence) name classes, functions, endpoints and tables on purpose,
  // each with its plain meaning next to it. Only the names of team members stay forbidden there.
  const design = /^[23]-3-[123]-/.test(f) // design sections (class, database, sequence) may name classes, tables, columns and functions
  text.split("\n").forEach((line, i) => {
    for (const [re, what] of rules) if ((!design || what.startsWith("name of")) && re.test(line)) say(f, `line ${i + 1}: ${what}`)
    for (const m of line.matchAll(/\[(\d+)\]/g)) if (!defined.has(Number(m[1]))) say(f, `line ${i + 1}: citation [${m[1]}] is in no reference file`)
    const cap = /^(Hình|Bảng) (\d+\.\d+)\. (.+)$/.exec(line.trim())
    if (cap) {
      const key = `${cap[1]} ${cap[2]}`
      if (labels.has(key) && labels.get(key).title !== cap[3]) say(f, `caption ${key} is also used for "${labels.get(key).title}" in ${labels.get(key).file}`)
      else labels.set(key, { title: cap[3], file: f })
    }
  })
  if (/^Hình \d+\.\d+\. Biểu đồ use case chi tiết/m.test(text) && !/^\*\*● Use case:/m.test(text)) say(f, 'a detail use case figure needs the bold line "**● Use case: <name>**" before its text')
  if (withLedger) {
    const led = join(evid, f)
    if (existsSync(led)) {
      const sha = /(?:Commit checked|Code authority: HEAD)\s*:?\s*([0-9a-f]{7,})/i.exec(readFileSync(led, "utf8"))?.[1]
      if (sha) {
        const n = spawnSync("git", ["rev-list", "--count", `${sha}..HEAD`, "--", "server/src", "frontend/src", "api", "mobile/src"], { encoding: "utf8" }).stdout.trim()
        if (n && n !== "0") say(f, `ledger commit ${sha} is ${n} code commit(s) behind HEAD ${head}; run code-trace.mjs <files> --since ${sha}`)
      }
    } else say(f, "no ledger file in docs/report/evidence/")
  }
}
// Sequence diagrams: each message carries its step number 1..n, so the numbered steps of the section text must equal the
// message count of the Mermaid file, diagram by diagram, in order. Pairs are found by name: 2-3-3-seq-<k>*.md with seq-<k>-NN-*.mmd.
const specsDir = join(root, "docs/specs")
const mmdOf = (k) => {
  const out = []
  if (!existsSync(specsDir)) return out
  for (const owner of readdirSync(specsDir)) {
    const d = join(specsDir, owner, "seq", "mermaid")
    if (!existsSync(d)) continue
    for (const f of readdirSync(d).sort()) if (f.startsWith(`seq-${k}-`) && f.endsWith(".mmd")) out.push(join(d, f))
  }
  return out
}
for (const f of files.filter((x) => /^2-3-3-seq-/.test(x))) {
  const k = f.replace(/^2-3-3-seq-/, "").split(/[-.]/)[0]
  const mmds = mmdOf(k)
  const blocks = readFileSync(join(dir, f), "utf8").split(/^Hình \d+\.\d+\. /m).slice(0, -1)
  const steps = blocks.map((b) => (b.match(/^\d+\. /gm) ?? []).length).map((n, i, arr) => n)
  const counts = mmds.map((m) => (readFileSync(m, "utf8").match(/(-->>|->>)/g) ?? []).length)
  if (!mmds.length) say(f, `no sequence Mermaid files named seq-${k}-NN-*.mmd under docs/specs/*/seq/mermaid`)
  else if (blocks.length !== mmds.length) say(f, `${blocks.length} figure block(s) in the draft but ${mmds.length} Mermaid file(s)`)
  else counts.forEach((c, i) => { if (steps[i] !== c) say(f, `figure ${i + 1} (${mmds[i].split("/").pop()}): ${c} numbered messages but ${steps[i]} numbered steps in the text`) })
  for (const m of mmds) if (!/^\s*autonumber\s*$/m.test(readFileSync(m, "utf8"))) say(f, `${m.split("/").pop()} has no "autonumber" line`)
}
console.log(issues ? `\n${issues} point(s) to update.` : `\nAll ${files.length} drafts pass.`)
process.exit(issues ? 1 : 0)
// Scenario depth (SKILL.md rule 12a): the main flow of a use case scenario walks the real screens, so it is not a four-step
// summary. A table whose caption names a use case with no screen of its own is exempt (list it here).
const NO_SCREEN = [/Tính giá vé lượt/]
for (const f of files.filter((x) => /^2-2-3-uc-/.test(x))) {
  const text = readFileSync(join(dir, f), "utf8")
  for (const m of text.matchAll(/^(Bảng \d+\.\d+\. [^\n]+)\n\n([\s\S]*?)(?=\n\n|$)/gm)) {
    if (NO_SCREEN.some((re) => re.test(m[1]))) continue
    const main = /^\| Luồng sự kiện chính \| (.*) \|$/m.exec(m[2])?.[1]
    if (!main) continue
    const n = main.split("<br>").filter((s) => /^\d+\. /.test(s)).length
    if (n < 6) say(f, `${m[1].split(". ")[0]}: main flow has ${n} step(s); walk the screens (menu, screen, fields, buttons, dialogs, result) from screen-facts.mjs, at least 6`)
  }
}
