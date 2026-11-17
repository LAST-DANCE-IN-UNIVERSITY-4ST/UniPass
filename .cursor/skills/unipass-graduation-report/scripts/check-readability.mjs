#!/usr/bin/env node
/**
 * Readability and evidence check for docs/overview files (skill unipass-graduation-report).
 * A lecturer who has never seen the code must be able to read the page, and every rule must
 * point to a named source. Plain Node, no package.
 *
 * Usage: node check-readability.mjs <file.md> [more.md ...] [--summary]
 * Exit 1 when any file has an ERROR. WARN never fails.
 */
import { readFileSync } from "node:fs"

const IDENTIFIER_RULES = [
  ["code-constant", /\b[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+\b/g, "constant such as FARE_HOLD: say the idea in plain Vietnamese"],
  ["table-name", /\btbl[A-Z]\w*/g, "table name: describe what is stored; names belong in the code-reference table"],
  ["class-name", /\b[A-Z]\w*(?:ServiceImpl|Service|Controller|Calculator|Repository|Mapper|Dto|DTO|Entity|Seeder|Handler|Exception)\b/g, "class name: describe the role in words"],
  ["camel-case", /\b[a-z]+(?:[A-Z][a-z0-9]+)+\b/g, "camelCase identifier: say the idea in words"],
  ["file-path", /\b(?:src|docs|server|frontend|api|mobile|scripts|\.vibe)\/[\w./-]+|[\w.-]+\.(?:java|tsx?|mjs|sql|ps1|sh)\b/g, "file path: name the document or leave it to the code-reference table"],
  ["jira-key", /\bUNI-\d+\b/g, "Jira key: the reader cannot open it"],
  ["question-number", /\bQ\d+[a-z]?\b/g, "internal question number: write the question in words"],
  ["internal-file", /\b(?:SPECS|PLAN|TEST|REVIEW)(?:-\d)?(?:\.md)?\b/g, "internal task file: cite the SRS or the legal document instead"],
  ["endpoint-in-prose", /\b(?:GET|POST|PUT|PATCH|DELETE)\s+\/\S+/g, "endpoint: put it in the call table with its purpose in words"],
]

const STYLE_RULES = [
  ["first-person", /\b(?:tôi|chúng em|chúng tôi)\b/gi, "first person: write 'luận văn' or 'nhóm'"],
  ["stock-phrase", /đóng vai trò (?:then chốt|quan trọng)|mang tính đột phá|bước ngoặt|là minh chứng|góp phần nâng cao|hiệu quả vượt trội|toàn diện|tận dụng|nổi bật|thúc đẩy|không chỉ\b|cần lưu ý rằng|dưới đây là|hy vọng nội dung/gi, "stock wording: state the plain fact or delete"],
  ["placeholder", /\[…\]|XX\/XX|INSERT_|Mô tả ở đây|2026-xx|example\.com/g, "placeholder left in the text"],
]

const RULE_TRIGGER = /\d[\d.,]*\s?(?:đ\b|VND|%|km|m\b|giây|phút|ngày|tháng|năm)|\b(?:phải|không được|tối đa|tối thiểu|kể từ|từ ngày|bắt buộc|miễn phí|làm tròn)\b/i

function sectionOf(line, current) {
  const m = line.match(/^(#{1,3})\s+(.*)$/)
  if (!m) return current
  const title = m[2].toLowerCase()
  if (title.includes("tham chiếu mã nguồn")) return "code-ref"
  if (title.includes("tài liệu tham chiếu")) return "refs"
  return "body"
}

export function checkFile(path) {
  const text = readFileSync(path, "utf8")
  const lines = text.split(/\r?\n/)
  const issues = []
  const chapter3 = /chuong-3|Chương 3/.test(path + lines.slice(0, 12).join("\n"))
  const add = (line, level, rule, detail, snippet = "") => issues.push({ line, level, rule, detail, snippet })

  let section = "head"
  let inHeader = true
  const used = new Set()
  const listed = new Map()
  let paragraph = { start: 0, text: "", marked: false }
  const flush = () => {
    if (paragraph.text && !paragraph.marked && RULE_TRIGGER.test(paragraph.text)) {
      add(paragraph.start, "ERROR", "no-source-marker", "paragraph states a rule or figure but carries no [n] marker", paragraph.text.slice(0, 90))
    }
    paragraph = { start: 0, text: "", marked: false }
  }

  lines.forEach((raw, i) => {
    const n = i + 1
    const line = raw.trim()
    if (inHeader) {
      if (/^#\s/.test(line)) inHeader = false
      else return
    }
    section = sectionOf(line, section === "head" ? "body" : section)
    if (/^---+$/.test(line)) {
      flush()
      return
    }
    const isTable = line.startsWith("|")
    const isHeading = /^#{1,6}\s/.test(line)

    if (section === "refs") {
      const entry = line.match(/^\[(\d+)\]\s+(.+)/)
      if (entry) listed.set(entry[1], n)
      return
    }
    if (section === "code-ref") return

    for (const [rule, re, detail] of IDENTIFIER_RULES) {
      if (isTable && chapter3 && (rule === "endpoint-in-prose" || rule === "file-path")) continue
      for (const m of line.matchAll(re)) add(n, "ERROR", rule, detail, m[0])
    }
    // A quoted screen or button name ("Thẻ của tôi") is a label, not the author speaking.
    const unquoted = line.replace(/«[^»]*»|“[^”]*”|"[^"]*"/g, " ")
    for (const [rule, re, detail] of STYLE_RULES) for (const m of unquoted.matchAll(re)) add(n, "ERROR", rule, detail, m[0])

    for (const m of line.matchAll(/\[(\d+)\](?!\()/g)) used.add(m[1])

    if (isHeading || isTable || line === "") {
      flush()
      return
    }
    if (!paragraph.text) paragraph.start = n
    paragraph.text += ` ${line}`
    if (/\[\d+\]/.test(line)) paragraph.marked = true
    if (/^\*\*Kết đoạn\.\*\*/.test(line)) paragraph = { start: 0, text: "", marked: false }
  })
  flush()

  if (!/\*\*Kết đoạn\.\*\*/.test(text)) add(0, "ERROR", "no-closing-line", "the file has no '**Kết đoạn.**' line")
  if (listed.size === 0) add(0, "ERROR", "no-reference-list", "the file has no 'Tài liệu tham chiếu' list with [n] entries")
  for (const id of used) if (!listed.has(id)) add(0, "ERROR", "marker-without-entry", `marker [${id}] has no entry in the reference list`)
  for (const [id, at] of listed) if (!used.has(id)) add(at, "ERROR", "entry-never-cited", `reference [${id}] is never cited in the text`)
  if (chapter3 && !/tham chiếu mã nguồn/i.test(text)) add(0, "WARN", "no-code-reference", "chapter 3 has no 'Tham chiếu mã nguồn' table")
  return issues
}

function main() {
  const args = process.argv.slice(2)
  const summary = args.includes("--summary")
  const files = args.filter((a) => !a.startsWith("--"))
  if (files.length === 0) {
    console.error("Usage: check-readability.mjs <file.md> [more.md ...] [--summary]")
    process.exit(2)
  }
  let errors = 0
  let failing = 0
  for (const file of files) {
    const issues = checkFile(file)
    const count = issues.filter((i) => i.level === "ERROR").length
    errors += count
    if (count) failing++
    if (summary) console.log(`${count === 0 ? "OK  " : "FAIL"} ${String(count).padStart(4)}  ${file}`)
    else for (const i of issues) console.log(`${i.level} ${file}:${i.line} [${i.rule}] ${i.detail}${i.snippet ? ` -> ${i.snippet}` : ""}`)
  }
  console.log(`\n${files.length} file(s), ${failing} failing, ${errors} error(s)`)
  process.exit(errors ? 1 : 0)
}

main()
