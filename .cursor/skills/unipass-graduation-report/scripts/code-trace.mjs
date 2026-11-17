#!/usr/bin/env node
/**
 * Code provenance for a thesis section. The source code at the latest commit is the one
 * authority for what the system does; this prints, for the files a section describes,
 * who wrote them, when they last changed, which tests mention them, and (with --since)
 * what changed after the commit a section was last written against.
 *
 * Usage (repo root):
 *   node .cursor/skills/unipass-graduation-report/scripts/code-trace.mjs <path ...> [--since <sha>] [--ref <branch>]
 *   <path> is a file or folder under the repo, e.g. server/src/main/java/vn/unipass/service/impl/FareServiceImpl.java
 * Output is markdown for the evidence ledger. It never edits anything.
 */
import { existsSync, readFileSync, readdirSync, statSync } from "node:fs"
import { basename, join, relative, resolve } from "node:path"
import { spawnSync } from "node:child_process"

const args = process.argv.slice(2)
const flag = (n) => (args.includes(n) ? args[args.indexOf(n) + 1] : null)
const since = flag("--since")
const ref = flag("--ref") ?? "origin/develop"
const paths = args.filter((a, i) => !a.startsWith("--") && args[i - 1] !== "--since" && args[i - 1] !== "--ref")
if (!paths.length) {
  console.error("Usage: code-trace.mjs <path ...> [--since <sha>] [--ref <branch>]")
  process.exit(2)
}

const git = (...a) => {
  const r = spawnSync("git", a, { encoding: "utf8" })
  return r.status === 0 ? r.stdout.trim() : ""
}
const root = git("rev-parse", "--show-toplevel")
const head = git("rev-parse", "--short", "HEAD")
const behind = git("rev-list", "--count", `HEAD..${ref}`)

console.log(`# Code trace\n`)
console.log(`HEAD: ${head} (${git("log", "-1", "--format=%an, %ad", "--date=short")}), branch ${git("branch", "--show-current")}`)
if (behind && behind !== "0") console.log(`WARN: ${ref} is ${behind} commit(s) ahead of HEAD. Fetch and read the code from ${ref} (or merge it) before describing behavior.`)
const dirty = git("status", "--porcelain", "--", ...paths)
if (dirty) console.log(`WARN: uncommitted changes in these paths, so HEAD is not what is on disk:\n${dirty}`)

function files(p) {
  const abs = resolve(root, p)
  if (!existsSync(abs)) {
    console.error(`not found: ${p}`)
    process.exit(1)
  }
  if (!statSync(abs).isDirectory()) return [relative(root, abs)]
  return git("ls-files", "--", p).split("\n").filter(Boolean)
}
const all = [...new Set(paths.flatMap(files))]
const testDir = join(root, "server/src/test")

function testsMentioning(file) {
  if (!file.endsWith(".java") || !existsSync(testDir)) return []
  const cls = basename(file, ".java")
  const out = []
  const walk = (d) => {
    for (const n of readdirSync(d)) {
      const p = join(d, n)
      if (statSync(p).isDirectory()) walk(p)
      else if (n.endsWith(".java") && new RegExp(`\\b${cls}\\b`).test(readFileSync(p, "utf8"))) out.push(relative(root, p))
    }
  }
  walk(testDir)
  return out
}

console.log(`\n## Files (${all.length})\n`)
console.log("| File | Last commit | Date | Author | Commits by author | Tests that mention it |")
console.log("|---|---|---|---|---|---|")
for (const f of all) {
  const last = git("log", "-1", "--format=%h|%ad|%an|%s", "--date=short", "--", f).split("|")
  const authors = git("shortlog", "-sn", "--no-merges", "HEAD", "--", f).split("\n").map((l) => l.trim().replace(/\s+/, " x ")).join("; ")
  const tests = testsMentioning(f)
  console.log(`| ${f} | ${last[0]} ${last.slice(3).join("|").slice(0, 50)} | ${last[1]} | ${last[2]} | ${authors} | ${tests.length ? tests.join(", ") : "none"} |`)
}

if (since) {
  console.log(`\n## Changed after ${since} (the commit the section was written against)\n`)
  const log = git("log", "--format=%h %ad %an %s", "--date=short", `${since}..HEAD`, "--", ...all)
  console.log(log || "Nothing changed in these files. The ledger claims about them still hold.")
  const stat = git("diff", "--stat", since, "HEAD", "--", ...all)
  if (stat) console.log(`\n${stat}\n\nRe-read the diff (git diff ${since} HEAD -- <file>) and recheck every claim that cites a changed file.`)
}
