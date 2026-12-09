#!/usr/bin/env node
// Writes the thesis database diagrams from the Flyway migrations, so a column or a key is never typed by hand.
// For every group of references/db-groups.json it writes
//   erd-<id>-<slug>.mmd   Mermaid erDiagram (3.3.2): every column with type, PK, FK, UK, NULL, and one line per foreign key
//   cls-<id>-<slug>.mmd   Mermaid classDiagram (3.3.1): one class per table, Java types, one association per foreign key
//   db-<id>-<slug>.md     the relation table of the group (parent, child, foreign key, multiplicity)
// Usage: node db-diagrams.mjs <out-dir> [--groups references/db-groups.json]
import { mkdirSync, readFileSync, writeFileSync } from "node:fs"
import { dirname, join, resolve } from "node:path"
import { fileURLToPath } from "node:url"
import { findRepoRoot, loadDatabase } from "./lib/sources.mjs"
import { classRelationLines, loadClsRelations } from "./lib/clsrel.mjs"

const here = dirname(fileURLToPath(import.meta.url))
const args = process.argv.slice(2)
const out = resolve(args[0] ?? "docs/specs/db/mermaid")
const groupsFile = args.includes("--groups") ? args[args.indexOf("--groups") + 1] : join(here, "../references/db-groups.json")
const groups = JSON.parse(readFileSync(groupsFile, "utf8")).groups
const root = findRepoRoot(process.cwd())
const db = loadDatabase(root)
mkdirSync(out, { recursive: true })

const JAVA = [
  [/^uuid$/, "UUID"],
  [/^(bigint|bigserial)$/, "Long"],
  [/^(integer|int|serial)$/, "Integer"],
  [/^smallint$/, "Short"],
  [/^boolean$/, "Boolean"],
  [/^(timestamptz|timestamp.*)$/, "OffsetDateTime"],
  [/^date$/, "LocalDate"],
  [/^time.*$/, "LocalTime"],
  [/^(numeric|decimal).*$/, "BigDecimal"],
  [/^(jsonb|json)$/, "Map"],
  [/^bytea$/, "byte[]"],
  [/^(varchar|char|text).*$/, "String"],
]
const javaType = (type) => JAVA.find(([re]) => re.test(type.toLowerCase().replace(/\s+/g, "")))?.[1] ?? "String"
const camel = (s) => s.charAt(0).toLowerCase() + s.slice(1)
const className = (t) => t.replace(/^tbl/, "")
const tableOf = (name) => {
  const t = db.tables.get(name.toLowerCase())
  if (!t) throw new Error(`Not in any migration: ${name}`)
  return t
}

const AUDIT = new Set(["createdat", "createdby", "updatedat", "updatedby", "rowversion"])
const purposes = JSON.parse(readFileSync(join(here, "../references/db-table-purposes.json"), "utf8"))
const clsRelations = loadClsRelations(join(here, "../references/cls-relations.json"))
const listed = new Set()
const summary = []
for (const g of groups) {
  const tables = [...new Set(g.tables)].map(tableOf)
  const names = new Set(tables.map((t) => t.name.toLowerCase()))
  const relations = []
  for (const t of tables) {
    for (const c of t.columns.values()) {
      // CreatedBy and UpdatedBy point at tblUserAccount in every table; they are explained once in the text, not drawn
      if (c.ref && names.has(c.ref) && !["createdby", "updatedby"].includes(c.name.toLowerCase())) {
        const parent = tableOf(c.ref)
        relations.push({ parent: parent.name, child: t.name, column: c.name, nullable: !c.notNull && !c.pk })
      }
    }
  }
  const base = `${g.id}-${g.slug}`

  // ---------- ER diagram
  const er = [`%% id: erd-${base}`, `%% name: ERD ${g.title}`, "erDiagram"]
  for (const t of tables) {
    er.push(`  ${t.name} {`)
    for (const c of t.columns.values()) {
      const keys = [c.pk && "PK", c.ref && "FK", t.uniqueColumns.has(c.name.toLowerCase()) && !c.pk && "UK"].filter(Boolean)
      er.push(`    ${c.type.replace(/\s+/g, "_")} ${c.name}${keys.length ? ` ${keys.join(", ")}` : ""}${!c.notNull && !c.pk ? ' "NULL"' : ""}`)
    }
    er.push("  }")
  }
  const seen = new Set()
  for (const r of relations) {
    const key = `${r.parent}>${r.child}`
    if (seen.has(key)) continue
    seen.add(key)
    er.push(`  ${r.parent} ||--o{ ${r.child} : has`)
  }
  writeFileSync(join(out, `erd-${base}.mmd`), er.join("\n") + "\n")

  // ---------- class diagram
  const cls = [`%% id: cls-${base}`, `%% name: Lop thuc the ${g.title}`, "classDiagram"]
  for (const t of tables) {
    cls.push(`  class ${className(t.name)} {`)
    for (const c of t.columns.values()) {
      if (AUDIT.has(c.name.toLowerCase())) continue // the five audit columns every table carries are written once in the text
      cls.push(`    -${camel(c.name)}: ${javaType(c.type)}`)
    }
    cls.push("  }")
  }
  const seenCls = new Set()
  const uniqueRelations = relations.filter((r) => {
    const key = `${r.child}>${r.parent}>${r.column}`
    if (seenCls.has(key)) return false
    seenCls.add(key)
    return true
  })
  cls.push(...classRelationLines(uniqueRelations.map((r) => ({ ...r, child: { name: r.child }, parent: { name: r.parent } })), clsRelations, className, camel))
  writeFileSync(join(out, `cls-${base}.mmd`), cls.join("\n") + "\n")

  // ---------- relation table
  const md = ["| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |", "|---|---|---|---|"]
  for (const r of relations) md.push(`| ${r.parent} | ${r.child} | ${r.column} | 1 - ${r.nullable ? "0..*, khóa ngoại có thể trống" : "0..*"} |`)
  writeFileSync(join(out, `db-${base}.md`), md.join("\n") + "\n")
  // ---------- table list of the group
  const tl = ["| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |", "|---|---|---|---|---|"]
  for (const t of tables) {
    const pk = [...t.columns.values()].filter((c) => c.pk).map((c) => c.name).join(", ")
    const uk = [...t.columns.values()].filter((c) => !c.pk && t.uniqueColumns.has(c.name.toLowerCase())).map((c) => c.name).join(", ")
    if (!purposes[t.name]) throw new Error(`No purpose sentence for ${t.name} in db-table-purposes.json`)
    tl.push(`| ${t.name} | ${purposes[t.name]} | ${pk} | ${uk || "không có"} | ${t.columns.size} |`)
  }
  writeFileSync(join(out, `tables-${base}.md`), tl.join("\n") + "\n")
  // ---------- compact bullet list, one bullet per table (the style of the thesis chapter 3.3.2)
  const bl = []
  for (const t of tables) {
    if (listed.has(t.name)) continue // a table is listed once, in the first group that holds it; later groups only draw it for context
    listed.add(t.name)
    const cols = [...t.columns.values()].filter((c) => !AUDIT.has(c.name.toLowerCase())).map((c) => {
      const marks = [c.pk && "PK", c.ref && `FK → ${tableOf(c.ref).name}`, !c.pk && t.uniqueColumns.has(c.name.toLowerCase()) && "UK"].filter(Boolean)
      return marks.length ? `${c.name} (${marks.join(", ")})` : c.name
    })
    bl.push(`- ${t.name}: ${cols.join(", ")}.`)
  }
  writeFileSync(join(out, `list-${base}.md`), bl.join("\n") + "\n")
  summary.push(`${base}: ${tables.length} tables, ${relations.length} foreign keys`)
}
console.log(summary.join("\n"))
