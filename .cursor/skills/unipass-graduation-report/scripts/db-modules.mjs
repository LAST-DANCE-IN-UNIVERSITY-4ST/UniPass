#!/usr/bin/env node
// Writes the module-level database diagrams (thesis 3.3.1 class diagrams and 3.3.2 ER diagrams) from the Flyway migrations.
// One ER diagram and one class diagram per module of references/db-modules.json, so every table, every column and every foreign
// key of the database appears in exactly one module and nothing is typed by hand.
//   erd-<id>-<slug>/erd-<id>-<slug>.mmd    erDiagram: every column of every table of the module (audit columns too), one line per foreign key column
//   cls-<id>-<slug>/cls-<id>-<slug>.mmd    classDiagram: every column as an attribute, one association per foreign key column
//   rel-<id>-<slug>.md     every foreign key of the module (also the two audit keys, which are not drawn) with the multiplicity
//   list-<id>-<slug>.md    one bullet per table, every column
//   check.md               table, column and foreign key counts per module (the proof that nothing is left out)
// Each diagram has its own folder because it is drawn as its own Visual Paradigm project (a reference box has the name of a table
// that another module's diagram holds in full, and one project cannot hold both). Render with db-modules-render.mjs.
// A parent table that belongs to another module is drawn as a reference box that shows only its primary key ("partial").
// Usage: node db-modules.mjs <out-dir> [--no-audit-fk]    (by default every foreign key column is drawn, CreatedBy and UpdatedBy too)
import { mkdirSync, readFileSync, writeFileSync } from "node:fs"
import { dirname, join, resolve } from "node:path"
import { fileURLToPath } from "node:url"
import { findRepoRoot, loadDatabase } from "./lib/sources.mjs"
import { classRelationLines, loadClsRelations } from "./lib/clsrel.mjs"

const here = dirname(fileURLToPath(import.meta.url))
const clsRelations = loadClsRelations(join(here, "../references/cls-relations.json"))
const args = process.argv.slice(2)
const out = resolve(args.find((a) => !a.startsWith("--")) ?? "docs/specs/db/modules/mermaid")
const drawAuditFk = !args.includes("--no-audit-fk")
const config = JSON.parse(readFileSync(join(here, "../references/db-modules.json"), "utf8"))
const modules = [...config.modules, ...(config.alternatives ?? []).map((m) => ({ ...m, alternative: true }))]
const db = loadDatabase(findRepoRoot(process.cwd()))
mkdirSync(out, { recursive: true })

const JAVA = [
  [/^uuid$/, "UUID"], [/^(bigint|bigserial)$/, "Long"], [/^(integer|int|serial)$/, "Integer"], [/^smallint$/, "Short"], [/^boolean$/, "Boolean"],
  [/^(timestamptz|timestamp.*)$/, "OffsetDateTime"], [/^date$/, "LocalDate"], [/^time.*$/, "LocalTime"], [/^(numeric|decimal).*$/, "BigDecimal"],
  [/^(jsonb|json)$/, "Map"], [/^bytea$/, "byte[]"], [/^(varchar|char|text).*$/, "String"],
]
const javaType = (type) => JAVA.find(([re]) => re.test(type.toLowerCase().replace(/\s+/g, "")))?.[1] ?? "String"
const camel = (s) => s.charAt(0).toLowerCase() + s.slice(1)
const className = (t) => t.replace(/^tbl/, "").replace(/_(\w)/g, (_, c) => c.toUpperCase())
const tableOf = (name) => {
  const t = db.tables.get(name.toLowerCase())
  if (!t) throw new Error(`Not in any migration: ${name}`)
  return t
}
const AUDIT_FK = new Set(["createdby", "updatedby"])

const check = ["# Kiểm tra độ đầy đủ của sơ đồ theo module", "", "| Module | Bảng | Cột | Khóa ngoại (cột) | Vẽ thành đường | Không vẽ (CreatedBy, UpdatedBy) | Khung tham chiếu |", "|---|---|---|---|---|---|---|"]
let totalTables = 0
let totalCols = 0
let totalFk = 0
for (const m of modules) {
  const tables = m.tables.map(tableOf)
  const names = new Set(tables.map((t) => t.name.toLowerCase()))
  const fks = []
  for (const t of tables) {
    for (const c of t.columns.values()) {
      if (!c.ref) continue
      const audit = AUDIT_FK.has(c.name.toLowerCase())
      fks.push({ parent: tableOf(c.ref), child: t, column: c.name, nullable: !c.notNull && !c.pk, audit, drawn: !audit || drawAuditFk })
    }
  }
  const drawn = fks.filter((f) => f.drawn)
  // a "...By" key to a user or staff row (createdBy, decidedBy, grantedBy, ...) says who acted, not what the row is part of
  const actedBy = (f) => f.audit || (/by$/i.test(f.column) && /^tbl(useraccount|staff)$/i.test(f.parent.name))
  const clsDrawn = drawn.filter((f) => !actedBy(f))
  const clsStubs = [...new Set(clsDrawn.filter((f) => !names.has(f.parent.name.toLowerCase())).map((f) => f.parent.name))].map(tableOf)
  const stubs = [...new Set(drawn.filter((f) => !names.has(f.parent.name.toLowerCase())).map((f) => f.parent.name))].map(tableOf)
  const base = `${m.id}-${m.slug}`
  const colCount = tables.reduce((n, t) => n + t.columns.size, 0)
  if (!m.alternative) {
    totalTables += tables.length
    totalCols += colCount
    totalFk += fks.length
  }

  // ---------- ER diagram
  const er = [`%% id: erd-${base}`, `%% name: ERD ${m.title}`, "%% layout: ortho"]
  if (stubs.length) er.push(`%% partial: ${stubs.map((t) => t.name).join(",")}`)
  er.push("erDiagram")
  const block = (t, onlyPk) => {
    er.push(`  ${t.name} {`)
    for (const c of t.columns.values()) {
      if (onlyPk && !c.pk) continue
      const keys = [c.pk && "PK", c.ref && "FK", t.uniqueColumns.has(c.name.toLowerCase()) && !c.pk && "UK"].filter(Boolean)
      er.push(`    ${c.type.replace(/\s+/g, "_")} ${camel(c.name)}${keys.length ? ` ${keys.join(", ")}` : ""}${!c.notNull && !c.pk ? ' "NULL"' : ""}`)
    }
    er.push("  }")
  }
  for (const t of tables) block(t, false)
  for (const t of stubs) block(t, true)
  const seen = new Set()
  for (const f of drawn) {
    seen.add(`${f.parent.name}>${f.child.name}>${f.column}`)
    er.push(`  ${f.parent.name} ${f.nullable ? "|o" : "||"}--o{ ${f.child.name} : ${camel(f.column)}`)
  }
  mkdirSync(join(out, `erd-${base}`), { recursive: true })
  writeFileSync(join(out, `erd-${base}`, `erd-${base}.mmd`), er.join("\n") + "\n")

  // ---------- class diagram (every column is an attribute)
  const cls = [`%% id: cls-${base}`, `%% name: Lop thuc the ${m.title}`, "%% layout: ortho"]
  if (clsStubs.length) cls.push(`%% partial: ${clsStubs.map((t) => className(t.name)).join(",")}`)
  cls.push("classDiagram")
  const klass = (t, onlyPk) => {
    cls.push(`  class ${className(t.name)} {`)
    for (const c of t.columns.values()) {
      if (onlyPk && !c.pk) continue
      cls.push(`    -${camel(c.name)}: ${javaType(c.type)}`)
    }
    cls.push("  }")
  }
  for (const t of tables) klass(t, false)
  for (const t of clsStubs) klass(t, true)
  // CreatedBy, UpdatedBy and the other "...By" keys stay attributes in the class diagram: "who edited the row" is not a whole-part link (the ER diagram draws them).
  cls.push(...classRelationLines(clsDrawn, clsRelations, className, camel))
  mkdirSync(join(out, `cls-${base}`), { recursive: true })
  writeFileSync(join(out, `cls-${base}`, `cls-${base}.mmd`), cls.join("\n") + "\n")

  // ---------- relation table and column list
  const rel = ["| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |", "|---|---|---|---|---|"]
  for (const f of fks) rel.push(`| ${f.parent.name} | ${f.child.name} | ${f.column} | 1 - ${f.nullable ? "0..*, khóa ngoại có thể trống" : "0..*"} | ${f.audit || (/by$/i.test(f.column) && /^tbl(useraccount|staff)$/i.test(f.parent.name)) ? "ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính)" : "có"} |`)
  writeFileSync(join(out, `rel-${base}.md`), rel.join("\n") + "\n")
  const list = tables.map((t) => {
    const cols = [...t.columns.values()].map((c) => {
      const marks = [c.pk && "PK", c.ref && `FK → ${tableOf(c.ref).name}`, !c.pk && t.uniqueColumns.has(c.name.toLowerCase()) && "UK"].filter(Boolean)
      return marks.length ? `${c.name} (${marks.join(", ")})` : c.name
    })
    return `- ${t.name}: ${cols.join(", ")}.`
  })
  writeFileSync(join(out, `list-${base}.md`), list.join("\n") + "\n")
  check.push(`| ${m.title} | ${tables.length} | ${colCount} | ${fks.length} | ${drawn.length} (mỗi cột một đường) | ${fks.length - drawn.length} | ${stubs.length} |`)
  console.log(`${base}: ${tables.length} tables, ${colCount} columns, ${fks.length} foreign key columns (${drawn.length} drawn), ${stubs.length} reference boxes`)
}
// ---------- overview ER diagram: every table of the database with its primary key only, no CreatedBy/UpdatedBy lines.
// The standard overview of a large schema: one box per table, its keys, and one crow's-foot line per foreign key.
{
  // Spring Session's own tables hold login sessions, not business data: left out of the overview.
  const all = config.modules.flatMap((m) => m.tables.map(tableOf)).filter((t) => !/^tblusersession/i.test(t.name))
  // One cluster per module (Thu, Đo, Chia và Duyệt, Xác minh): the finer split of the alternatives first, then the modules.
  const groupOf = new Map()
  for (const m of [...(config.alternatives ?? []), ...config.modules]) for (const name of m.tables) if (!groupOf.has(name.toLowerCase())) groupOf.set(name.toLowerCase(), m.id)
  const er = ["%% id: erd-00-tong-quan", "%% name: ERD tong quan co so du lieu UniPass", "%% layout: clusters", `%% group: ${all.map((t) => `${t.name}=${groupOf.get(t.name.toLowerCase())}`).join(", ")}`, `%% partial: ${all.map((t) => t.name).join(",")}`, "erDiagram"]
  for (const t of all) {
    er.push(`  ${t.name} {`)
    for (const c of t.columns.values()) {
      const uk = t.uniqueColumns.has(c.name.toLowerCase()) && !c.pk
      if (!c.pk) continue // overview: name and primary key only; the columns are in the module diagrams
      const keys = [c.pk && "PK", c.ref && "FK", uk && "UK"].filter(Boolean)
      er.push(`    ${c.type.replace(/\s+/g, "_")} ${camel(c.name)} ${keys.join(", ")}${!c.notNull && !c.pk ? ' "NULL"' : ""}`)
    }
    er.push("  }")
  }
  for (const t of all) for (const c of t.columns.values()) {
    if (!c.ref || AUDIT_FK.has(c.name.toLowerCase())) continue
    // "who did it" keys (decidedBy, reviewedBy, approvedBy, ...) to a user or staff row are drawn in the module diagrams only.
    if (/by(staffid)?$/i.test(c.name) && /^tbl(useraccount|staff)$/i.test(c.ref)) continue
    er.push(`  ${tableOf(c.ref).name} ${!c.notNull && !c.pk ? "|o" : "||"}--o{ ${t.name} : ${camel(c.name)}`)
  }
  mkdirSync(join(out, "erd-00-tong-quan"), { recursive: true })
  writeFileSync(join(out, "erd-00-tong-quan", "erd-00-tong-quan.mmd"), er.join("\n") + "\n")
  console.log(`erd-00-tong-quan: ${all.length} tables, keys only`)
}
check.push(`| Tổng | ${totalTables} | ${totalCols} | ${totalFk} | | | |`, "", `Cơ sở dữ liệu có ${db.tables.size} bảng theo Flyway: ${totalTables === db.tables.size ? "mỗi bảng nằm đúng một module." : "SỐ BẢNG KHÔNG KHỚP, kiểm tra db-modules.json."}`)
writeFileSync(join(out, "check.md"), check.join("\n") + "\n")
if (totalTables !== db.tables.size) {
  console.error(`Tables in modules ${totalTables} but ${db.tables.size} in Flyway`)
  process.exit(1)
}
