#!/usr/bin/env node
/**
 * Rebuilds docs/report/doc-sections/danh-muc-bang-hinh.md (the register of every Hình and Bảng) from the real Doc.
 *
 *   node scripts/gdocs.mjs renumber-captions --out-dir <dir>          # reads the Doc, writes <dir>/doi-chieu-so-hieu.md
 *   node .claude/skills/unipass-graduation-report/scripts/build-register.mjs <dir>/doi-chieu-so-hieu.md
 *
 * The register lists, in Doc order: new number, old number, title, section, and for a diagram the PNG listed in
 * docs/report/figure-images.json. Captions that exist only in the local section files (not yet sent to the Doc) are listed apart.
 * Writes only the register file.
 */
import { existsSync, readFileSync, readdirSync, writeFileSync } from "node:fs"
import { join, resolve } from "node:path"
import { findRepoRoot } from "./lib/sources.mjs"

const input = process.argv[2]
if (!input) {
  console.error("Usage: build-register.mjs <doi-chieu-so-hieu.md>")
  process.exit(2)
}
const root = findRepoRoot(process.cwd())
const sections = join(root, "docs/report/doc-sections")
const rows = readFileSync(resolve(input), "utf8")
  .split("\n")
  .filter((l) => /^\| (Hình|Bảng) \d+\.\d+ \|/.test(l))
  .map((l) => l.split("|").slice(1, -1).map((c) => c.trim()))
  .map(([oldLabel, newLabel, section, title]) => ({ oldLabel, newLabel, section, title, kind: newLabel.split(" ")[0] }))
const date = (readFileSync(resolve(input), "utf8").match(/ngày (\d{4}-\d{2}-\d{2})/) ?? [])[1] ?? new Date().toISOString().slice(0, 10)

const mapPath = join(root, "docs/report/figure-images.json")
const images = existsSync(mapPath) ? JSON.parse(readFileSync(mapPath, "utf8")) : {}
const norm = (t) => t.replace(/\s+/g, " ").trim().replace(/\.$/, "")
const imageOf = new Map(Object.entries(images).filter(([k]) => !k.startsWith("_")).map(([k, v]) => [norm(k), v.replace(/^docs\//, "")]))

const inDoc = new Set(rows.map((r) => norm(r.title)))
const local = []
for (const file of readdirSync(sections).filter((f) => f.endsWith(".md") && f !== "danh-muc-bang-hinh.md")) {
  for (const line of readFileSync(join(sections, file), "utf8").split("\n")) {
    const m = /^(?:\*\*)?(Hình|Bảng) (\d+\.\d+)\. (.+?)(?:\*\*)?$/.exec(line.trim())
    if (!m) continue
    const title = norm(m[3])
    if (!inDoc.has(title)) local.push({ label: `${m[1]} ${m[2]}`, title, file })
  }
}
const seen = new Set()
const onlyLocal = local.filter((l) => (seen.has(l.title) ? false : seen.add(l.title)))

const table = (kind) => {
  const list = rows.filter((r) => r.kind === kind)
  const head = kind === "Hình" ? "| STT | Số mới | Số cũ | Tên | Mục | Ảnh nguồn |\n|---|---|---|---|---|---|" : "| STT | Số mới | Số cũ | Tên | Mục |\n|---|---|---|---|---|"
  const body = list.map((r, i) => `| ${i + 1} | ${r.newLabel} | ${r.oldLabel === r.newLabel ? "giữ" : r.oldLabel} | ${r.title} | ${r.section} |${kind === "Hình" ? ` ${imageOf.get(norm(r.title)) ?? "-"} |` : ""}`)
  return [head, ...body].join("\n")
}

const out = `# Danh mục bảng và hình

File đăng ký của skill \`unipass-graduation-report\`. Không gửi file này vào Doc. Dựng lại bằng \`build-register.mjs\` từ Google Doc ngày ${date}. Không sửa tay.

Quy tắc số hiệu: số đầu là số chương của mục chứa nó (CHƯƠNG III là 3), số sau đếm từ 1 theo thứ tự xuất hiện trong Doc, tách riêng Hình và Bảng. Cột "Số cũ" là số đang có trong Doc trước khi chạy \`node scripts/gdocs.mjs renumber-captions --yes\`; "giữ" là số đã đúng.

## Hình (theo thứ tự trong Doc)

${table("Hình")}

## Bảng (theo thứ tự trong Doc)

${table("Bảng")}

## Có trong file mục cục bộ nhưng chưa có trong Doc

Số ở đây là số ghi trong file cục bộ, sẽ đổi khi mục được đưa vào Doc (lấy số kế tiếp của chương).

| Số trong file | Tên | File mục |
|---|---|---|
${onlyLocal.map((l) => `| ${l.label} | ${l.title} | ${l.file} |`).join("\n")}
`
writeFileSync(join(sections, "danh-muc-bang-hinh.md"), out, "utf8")
console.log(`Wrote the register: ${rows.filter((r) => r.kind === "Hình").length} Hình, ${rows.filter((r) => r.kind === "Bảng").length} Bảng in the Doc, ${onlyLocal.length} only in local files.`)
