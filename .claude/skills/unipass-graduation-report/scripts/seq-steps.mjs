#!/usr/bin/env node
// Prints the numbered steps (1..N) of a Mermaid sequence diagram, one step per message, in the report language.
// The step numbers equal the numbers Visual Paradigm prints on the diagram (autonumber), so the text and the figure cannot drift.
// Usage: node seq-steps.mjs <file.mmd> [--entities]
//   --entities also prints the table of entities the diagram touches (name, kind, what the flow does with it).
import { readFileSync } from "node:fs"
import { dirname, join } from "node:path"
import { fileURLToPath } from "node:url"

const glossary = JSON.parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "../references/seq-glossary.json"), "utf8")).functions

const file = process.argv[2]
if (!file) {
  console.error("usage: node seq-steps.mjs <file.mmd> [--entities]")
  process.exit(2)
}
const lines = readFileSync(file, "utf8").split(/\r?\n/)
const who = new Map()
const kind = new Map()
for (const l of lines) {
  const m = l.match(/^\s*(actor|participant)\s+(\w+)(?:@\{\s*"type":\s*"(\w+)"\s*\})?\s+as\s+(.+?)\s*$/)
  if (m) {
    who.set(m[2], m[4])
    kind.set(m[2], m[1] === "actor" ? "actor" : m[3] ?? "lifeline")
  }
}
const names = new Set(who.values())
const lower = (s) => (names.has(s.split(/\s/)[0]) || /^[A-Z][a-z0-9]+[A-Z]/.test(s) || /^[A-Z]{2,}/.test(s) ? s : s.charAt(0).toLowerCase() + s.slice(1))
const strip = (s) => s.replace(/^return\s+/i, "")
const steps = []
const notes = []
const touched = new Map()
let pending = null
// What the called function does, from the glossary: "Class.function" first, then "function", then a rule by name.
function purpose(fn, className) {
  const entity = className.replace(/(Jdbc)?Repository$/, "")
  const raw = glossary[`${className}.${fn}`] ?? glossary[fn] ??
    (/^get[A-Z]/.test(fn) || /^is[A-Z]/.test(fn) ? glossary._getter : /^set[A-Z]/.test(fn) ? glossary._setter : /^find/.test(fn) ? glossary._finder : null)
  return raw ? raw.replaceAll("{E}", entity).replaceAll("{C}", className).replaceAll("{A}", fn.replace(/^(get|set|is)/, "")) : null
}
for (const l of lines) {
  const t = l.trim()
  let m = t.match(/^(alt|opt)\s+(.*)$/)
  if (m) { pending = `Nếu ${lower(m[2])}: `; continue }
  if (/^else\b/.test(t)) { pending = "Nếu không: "; continue }
  m = t.match(/^Note over \w+:\s*(.*)$/)
  if (m) { notes.push(m[1]); continue }
  m = t.match(/^(\w+)\s*(->>|-->>)\s*(\w+):\s*(.*)$/)
  if (!m) continue
  const [, a, arrow, b, text] = m
  const A = who.get(a) ?? a
  const B = who.get(b) ?? b
  const fn = text.match(/^([a-z]\w*)\s*\(/)
  const http = text.match(/^(GET|POST|PUT|PATCH|DELETE)\s+(\S+)/)
  let s
  if (arrow === "-->>") s = kind.get(b) === "actor" ? `${A} ${lower(strip(text))}.` : `${A} trả ${lower(strip(text))} về ${B}.`
  else if (kind.get(a) === "actor") s = `${A} ${lower(text)}.`
  else if (http) s = `${A} gửi yêu cầu ${http[1]} ${http[2]} tới ${B}.`
  else if (a === b && kind.get(a) === "entity" && /^[A-Z]\w*\(\)$/.test(text)) s = `${A} tự khởi tạo bằng hàm khởi tạo ${text}.`
  else if (fn && a === b) s = `${A} tự gọi hàm ${fn[1]}().`
  else if (fn) s = `${A} gọi hàm ${fn[1]}() của ${B}.`
  else if (kind.get(b) === "entity") s = `${A} làm việc với thực thể ${B}: ${lower(text)}.`
  else s = `${A} gửi tới ${B}: ${lower(text)}.`
  if (fn && arrow !== "-->>" && !http && kind.get(a) !== "actor") {
    const what = purpose(fn[1], B)
    if (what) s += ` Hàm này ${what}.`
  }
  if (kind.get(b) === "entity" && arrow === "->>") touched.set(B, [...(touched.get(B) ?? []), lower(text)])
  steps.push(`${steps.length + 1}. ${pending ?? ""}${s}`)
  pending = null
}
console.log(steps.join("\n"))
if (notes.length) console.log(`\nGhi chú trên biểu đồ: ${notes.join(" ")}`)
if (process.argv.includes("--entities")) {
  console.log("\n| Thực thể | Việc hệ thống làm với thực thể trong luồng này |\n|---|---|")
  for (const [name, acts] of touched) console.log(`| ${name} | ${[...new Set(acts)].join("; ")} |`)
}
console.error(`${steps.length} steps`)
