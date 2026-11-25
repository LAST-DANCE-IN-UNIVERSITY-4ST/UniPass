#!/usr/bin/env node
// Lists, in source order, what a screen shows and offers: buttons, form fields, tabs, modals, alerts, messages, texts.
// The label of every t("key", { fallback }) call is the Vietnamese text of frontend/src/lib/i18n/dictionaries/vi.json when the
// key exists, else the fallback. A use case scenario is written from this list, so a step names the real screen, field and button.
// Usage: node screen-facts.mjs <file-or-folder.tsx> [more ...] [--root <repo>]
import { existsSync, readFileSync, readdirSync, statSync } from "node:fs"
import { join, resolve } from "node:path"

const args = process.argv.slice(2)
const rootAt = args.indexOf("--root")
const root = resolve(rootAt >= 0 ? args.splice(rootAt, 2)[1] : process.cwd())
if (!args.length) {
  console.error("usage: node screen-facts.mjs <file-or-folder> [more ...] [--root <repo>]")
  process.exit(2)
}
const dictFile = join(root, "frontend/src/lib/i18n/dictionaries/vi.json")
const dict = new Map()
if (existsSync(dictFile)) {
  const walk = (o, p) => { for (const [k, v] of Object.entries(o)) typeof v === "string" ? dict.set(p + k, v) : walk(v, p + k + ".") }
  walk(JSON.parse(readFileSync(dictFile, "utf8")), "")
}
const files = []
const collect = (p) => {
  const full = resolve(root, p)
  if (!existsSync(full)) { console.error(`not found: ${p}`); return }
  if (statSync(full).isDirectory()) for (const f of readdirSync(full)) collect(join(p, f))
  else if (/\.tsx$/.test(full)) files.push(full)
}
args.forEach(collect)

const kindOf = (line) => {
  if (/<Button|<Link|onClick|htmlType="submit"/.test(line)) return "Nút"
  if (/<Modal|<Drawer|Modal\.(confirm|info)|modal\b.*title/.test(line)) return "Hộp thoại"
  if (/<Form\.Item|label=/.test(line)) return "Trường"
  if (/placeholder=/.test(line)) return "Gợi ý ô nhập"
  if (/<Alert|message\.(success|error|warning|info)|notification\./.test(line)) return "Thông báo"
  if (/<Tabs|tab(Search|History)|key:\s*"/.test(line)) return "Tab"
  if (/<Steps|<Step\b|title=/.test(line)) return "Bước"
  return "Chữ"
}
for (const file of files) {
  const lines = readFileSync(file, "utf8").split(/\r?\n/)
  console.log(`\n## ${file.replace(root + "/", "")}`)
  lines.forEach((line, i) => {
    for (const m of line.matchAll(/t\(\s*["'`]([\w.-]+)["'`](?:\s*,\s*\{[^}]*?fallback:\s*["'`]([^"'`]+)["'`])?/g)) {
      const text = dict.get(m[1]) ?? m[2]
      if (text) console.log(`${String(i + 1).padStart(4)}  ${kindOf(line).padEnd(13)} ${text}   (${m[1]})`)
    }
    for (const m of line.matchAll(/>\s*([A-ZÀ-Ỹa-zà-ỹ][^<>{}"`]{2,80}?)\s*</g)) {
      if (/[à-ỹ]/i.test(m[1]) && !/^\s*[a-z]+\s*$/.test(m[1])) console.log(`${String(i + 1).padStart(4)}  ${kindOf(line).padEnd(13)} ${m[1]}`)
    }
  })
}
