#!/usr/bin/env node
/**
 * Checks that a diagram spec says only what the repo says, and that the rendered PNG still
 * matches the spec. Needs no Visual Paradigm, so it runs on Linux too.
 *
 * Usage (repo root):
 *   node .cursor/skills/unipass-graduation-report/scripts/verify-diagrams.mjs <spec.json> [options]
 *     --describe        print a numbered reading guide of every diagram (text for the thesis)
 *     --check-images    manifest + PNG checks (fresh, not blank, white corners)
 *     --final           with --check-images: also require Community Edition (no evaluation watermark)
 *     --md a.md,b.md    markdown files: every PNG link exists, is fresh, has one "Hình x.y." caption, label unique
 * Exit code 1 when any ERROR is found. WARN never fails.
 */
import { createHash } from "node:crypto"
import { existsSync, readFileSync, writeFileSync } from "node:fs"
import { dirname, join, resolve } from "node:path"
import { fileURLToPath } from "node:url"
import { inflateSync } from "node:zlib"
import {
  findRepoRoot, hasRoute, javaFields, javaHasMethod, loadApi, loadDatabase, loadFrontendNames, loadJava, loadSpecText, normalizeType,
} from "./lib/sources.mjs"
import { lintNotation } from "./lib/notation.mjs"

export function sha256(data) {
  return createHash("sha256").update(data).digest("hex")
}

/** Same JSON with sorted keys, so a key reorder is not a change. */
export function canonical(value) {
  if (Array.isArray(value)) return `[${value.map(canonical).join(",")}]`
  if (value && typeof value === "object") return `{${Object.keys(value).sort().map((k) => `${JSON.stringify(k)}:${canonical(value[k])}`).join(",")}}`
  return JSON.stringify(value)
}

export const diagramHash = (diagram) => sha256(canonical(diagram))

class Report {
  constructor() {
    this.errors = []
    this.warnings = []
    this.notes = []
  }
  error(where, text) {
    this.errors.push(`ERROR ${where}: ${text}`)
  }
  warn(where, text) {
    this.warnings.push(`WARN  ${where}: ${text}`)
  }
  note(text) {
    this.notes.push(text)
  }
}

/** "RideId bigint PK FK U NULL" or an object -> one shape. */
function columnOf(column) {
  if (typeof column === "object") return { name: column.name, type: column.type, pk: !!column.pk, fk: !!column.fk, nullable: !!column.nullable, unique: !!column.unique }
  const [name, type, ...flags] = String(column).trim().split(/\s+/)
  const up = flags.map((f) => f.toUpperCase())
  return { name, type, pk: up.includes("PK"), fk: up.includes("FK"), nullable: up.includes("NULL"), unique: up.includes("U") }
}

function checkErd(diagram, ctx, report) {
  const where = `ERD "${diagram.id}"`
  const byId = new Map()
  for (const spec of diagram.tables ?? []) {
    const t = ctx.db.tables.get(String(spec.name).toLowerCase())
    byId.set(spec.id, { spec, t })
    if (!t) {
      report.error(where, `table ${spec.name} is in no Flyway migration`)
      continue
    }
    const seen = new Set()
    for (const raw of spec.columns ?? []) {
      const c = columnOf(raw)
      const real = t.columns.get(c.name.toLowerCase())
      seen.add(c.name.toLowerCase())
      const at = `${spec.name}.${c.name}`
      if (!real) {
        report.error(where, `${at}: column is in no migration`)
        continue
      }
      if (normalizeType(c.type) !== real.type) report.error(where, `${at}: diagram says ${c.type}, migration says ${real.type}`)
      if (c.pk !== real.pk) report.error(where, `${at}: PK flag ${c.pk ? "set" : "missing"}, migration ${real.pk ? "has" : "has no"} primary key`)
      if (c.fk !== !!real.ref) report.error(where, `${at}: FK flag ${c.fk ? "set" : "missing"}, migration ${real.ref ? `references ${real.ref}` : "has no foreign key"}`)
      if (c.nullable !== !real.notNull) report.error(where, `${at}: ${c.nullable ? "NULL flag set" : "NULL flag missing"}, migration column is ${real.notNull ? "not null" : "nullable"}`)
      if (c.unique !== t.uniqueColumns.has(c.name.toLowerCase())) report.warn(where, `${at}: U flag ${c.unique ? "set" : "missing"} against a single-column unique in migrations`)
    }
    const missing = [...t.columns.values()].filter((c) => !seen.has(c.name.toLowerCase())).map((c) => c.name)
    if (missing.length && !spec.partial) report.error(where, `${spec.name} omits columns ${missing.join(", ")}; list them or set "partial": true on the table`)
  }
  const drawn = new Set()
  for (const r of diagram.relations ?? []) {
    const child = byId.get(r.child)
    const parent = byId.get(r.parent)
    if (!child?.t || !parent?.t) continue
    const links = [...child.t.columns.values()].some((c) => c.ref === parent.t.name.toLowerCase())
    if (!links) report.error(where, `relation ${child.spec.name} -> ${parent.spec.name}: no foreign key in migrations`)
    drawn.add(`${child.t.name.toLowerCase()}>${parent.t.name.toLowerCase()}`)
  }
  for (const { t, spec } of byId.values()) {
    if (!t || spec?.partial) continue // a reference box (partial) shows only its primary key, its own keys are drawn in its own module
    for (const c of t.columns.values()) {
      if (c.ref && [...byId.values()].some((o) => o.t?.name.toLowerCase() === c.ref) && !drawn.has(`${t.name.toLowerCase()}>${c.ref}`)) {
        report.warn(where, `${t.name}.${c.name} references ${c.ref}, both are in the diagram but no line is drawn`)
      }
    }
  }
  report.note(`${where}: ${(diagram.tables ?? []).length} tables checked against ${ctx.db.files.length} migrations`)
}

function checkClass(diagram, ctx, report) {
  const where = `class "${diagram.id}"`
  let bound = 0
  for (const cls of diagram.classes ?? []) {
    if (!cls.entity) {
      report.warn(where, `${cls.name}: analysis class, no "entity" given, attributes not checked against code`)
      continue
    }
    const source = ctx.java.read(cls.entity)
    if (!source) {
      report.error(where, `${cls.name}: Java class ${cls.entity} not found under server/src/main/java`)
      continue
    }
    bound++
    const fields = javaFields(source)
    for (const attribute of cls.attributes ?? []) {
      const name = attribute.replace(/^[-+#~]\s*/, "").split(":")[0].trim()
      if (!fields.has(name)) report.error(where, `${cls.name}.${name}: no such field in ${cls.entity}.java`)
    }
    for (const operation of cls.operations ?? []) {
      const name = operation.replace(/^[-+#~]\s*/, "").split("(")[0].trim()
      if (!javaHasMethod(source, name)) report.error(where, `${cls.name}.${name}(): no such method in ${cls.entity}.java`)
    }
  }
  report.note(`${where}: ${bound} of ${(diagram.classes ?? []).length} classes bound to Java code`)
}

function* messages(steps) {
  for (const step of steps ?? []) {
    if (step.fragment) for (const op of step.operands ?? []) yield* messages(op.steps)
    else if (step.from) yield step
  }
}

function checkSequence(diagram, ctx, report) {
  const where = `sequence "${diagram.id}"`
  const byId = new Map((diagram.participants ?? []).map((p) => [p.id, p]))
  for (const p of byId.values()) {
    if (/^[A-Z]\w*(Controller|Service|ServiceImpl|Calculator|Repository|Mapper)$/.test(p.name) && !ctx.java.files.has(p.name)) {
      report.error(where, `participant ${p.name}: no such Java class`)
    }
    if (p.kind === "entity") {
      const known = ctx.java.files.has(p.name) || ctx.db.tables.has(`tbl${p.name}`.toLowerCase())
      if (!known) report.error(where, `entity ${p.name}: neither a Java class nor a table tbl<Name> of a Flyway migration`)
    }
    if (/^[A-Z]\w*(Page|Panel|Form|Modal)$/.test(p.name) && !ctx.frontend.has(p.name)) report.warn(where, `participant ${p.name}: no file of that name under frontend/src`)
  }
  let total = 0
  let verified = 0
  for (const step of messages(diagram.steps)) {
    if (step.type === "return") continue
    total++
    const http = step.text.match(/^(GET|POST|PUT|PATCH|DELETE)\s+(\S+)/)
    if (http) {
      if (!ctx.api.loaded) report.warn(where, "docs/api/openapi.json missing, endpoints not checked")
      else if (!hasRoute(ctx.api, http[1], http[2])) report.error(where, `"${step.text}": endpoint is not in docs/api/openapi.json`)
      else verified++
      continue
    }
    // An entity creates itself: a self message `Name()` on an entity lifeline is its constructor (Lombok or written).
    const ctor = step.text.match(/^([A-Z]\w*)\(\)$/)
    if (ctor && step.from === step.to) {
      const source = ctx.java.read(ctor[1])
      if (!source && ctx.db.tables.has(`tbl${ctor[1]}`.toLowerCase())) verified++ // a JDBC entity: the row is a table, mapped into a record
      else if (!source) report.error(where, `"${step.text}": no Java class ${ctor[1]}`)
      else if (/@(?:NoArgsConstructor|AllArgsConstructor|RequiredArgsConstructor|Data|Value)\b/.test(source) || new RegExp(`\\b${ctor[1]}\\s*\\(`).test(source)) verified++
      else report.error(where, `"${step.text}": ${ctor[1]}.java has no constructor`)
      continue
    }
    const call = step.text.match(/^(?:([A-Z]\w*)\.)?([a-z]\w*)\s*\(/)
    if (!call) continue
    const target = call[1] ?? byId.get(step.to)?.name
    const source = target ? ctx.java.read(target) : null
    if (!source) continue
    if (javaHasMethod(source, call[2])) verified++
    else report.error(where, `"${step.text}": ${target}.java has no method ${call[2]}`)
  }
  report.note(`${where}: ${verified} of ${total} messages verified against API or code; the rest are plain-language steps`)
}

function checkUseCase(diagram, ctx, report) {
  const where = `use case "${diagram.id}"`
  let coded = 0
  for (const uc of diagram.useCases ?? []) {
    const codes = new Set([...(uc.srs ? [].concat(uc.srs) : []), ...(uc.name.match(/\b(?:UC|UP)-[A-Z0-9]+-\d+[a-z]?\b/g) ?? [])])
    for (const code of codes) {
      if (!ctx.specText.includes(code)) report.error(where, `"${uc.name}": code ${code} is in no file under docs/specs`)
    }
    if (codes.size) coded++
    if (uc.source && !existsSync(join(ctx.root, uc.source.split("#")[0]))) report.error(where, `"${uc.name}": source file ${uc.source} does not exist`)
  }
  const total = (diagram.useCases ?? []).length
  if (coded < total) report.warn(where, `${total - coded} of ${total} use cases carry no requirement code ("srs") to check`)
  report.note(`${where}: ${coded} of ${total} use cases tied to a requirement code`)
}

export function verifySource(spec, root) {
  const report = new Report()
  const ctx = { root, db: loadDatabase(root), api: loadApi(root), java: loadJava(root), specText: loadSpecText(root), frontend: loadFrontendNames(root) }
  const checks = { usecase: checkUseCase, sequence: checkSequence, class: checkClass, erd: checkErd }
  for (const diagram of spec.diagrams ?? []) {
    lintNotation(diagram, report)
    checks[diagram.type ?? "usecase"]?.(diagram, ctx, report)
  }
  return report
}

/** ---------- PNG ---------- */

function decodePng(buffer) {
  if (buffer.length < 33 || buffer.readUInt32BE(0) !== 0x89504e47) return null
  const width = buffer.readUInt32BE(16)
  const height = buffer.readUInt32BE(20)
  const depth = buffer[24]
  const colorType = buffer[25]
  const interlace = buffer[28]
  const idat = []
  for (let i = 8; i < buffer.length;) {
    const length = buffer.readUInt32BE(i)
    const type = buffer.toString("latin1", i + 4, i + 8)
    if (type === "IDAT") idat.push(buffer.subarray(i + 8, i + 8 + length))
    i += 12 + length
  }
  const channels = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[colorType]
  if (depth !== 8 || interlace !== 0 || !channels || colorType === 3) return { width, height, pixels: null }
  const raw = inflateSync(Buffer.concat(idat))
  const stride = width * channels
  const out = Buffer.alloc(height * stride)
  for (let y = 0; y < height; y++) {
    const filter = raw[y * (stride + 1)]
    for (let x = 0; x < stride; x++) {
      const byte = raw[y * (stride + 1) + 1 + x]
      const a = x >= channels ? out[y * stride + x - channels] : 0
      const b = y > 0 ? out[(y - 1) * stride + x] : 0
      const c = x >= channels && y > 0 ? out[(y - 1) * stride + x - channels] : 0
      let value = byte
      if (filter === 1) value += a
      else if (filter === 2) value += b
      else if (filter === 3) value += (a + b) >> 1
      else if (filter === 4) {
        const p = a + b - c
        const pa = Math.abs(p - a)
        const pb = Math.abs(p - b)
        const pc = Math.abs(p - c)
        value += pa <= pb && pa <= pc ? a : pb <= pc ? b : c
      }
      out[y * stride + x] = value & 255
    }
  }
  return { width, height, pixels: out, channels }
}

export function pngProblems(buffer) {
  const problems = []
  const png = decodePng(buffer)
  if (!png) return ["not a PNG file"]
  if (png.width < 200 || png.height < 100) problems.push(`image is only ${png.width}x${png.height}`)
  if (!png.pixels) return problems
  const { width, height, pixels, channels } = png
  const white = (x, y) => {
    const o = (y * width + x) * channels
    if (channels === 4 && pixels[o + 3] < 250) return false
    if (channels === 2 && pixels[o + 1] < 250) return false
    return pixels[o] > 245 && (channels < 3 || (pixels[o + 1] > 245 && pixels[o + 2] > 245))
  }
  for (const [name, x, y] of [["top-left", 2, 2], ["top-right", width - 3, 2], ["bottom-left", 2, height - 3]]) {
    if (!white(x, y)) problems.push(`${name} corner is not opaque white (transparent or dark background)`)
  }
  let ink = 0
  for (let y = 0; y < height; y += 3) for (let x = 0; x < width; x += 3) if (!white(x, y)) ink++
  if (ink / ((width * height) / 9) < 0.003) problems.push("image is blank")
  return problems
}

function checkImages(specPath, spec, final, report) {
  const dir = dirname(specPath)
  const manifestPath = join(dir, "img", "manifest.json")
  if (!existsSync(manifestPath)) {
    report.error("images", `${manifestPath} missing: run uc-to-vpp.mjs on Windows with Visual Paradigm CE`)
    return
  }
  const manifest = JSON.parse(readFileSync(manifestPath, "utf8"))
  for (const diagram of spec.diagrams) {
    const entry = manifest.diagrams?.[diagram.id]
    const edition = entry?.edition ?? manifest.edition
    if (final && entry && edition !== "ce") report.error(`image "${diagram.id}"`, `rendered with edition "${edition}", not Community Edition: an evaluation copy stamps a watermark`)
    const png = join(dir, "img", `${diagram.id}.png`)
    if (!entry || !existsSync(png)) {
      report.error(`image "${diagram.id}"`, "no rendered PNG or no manifest entry")
      continue
    }
    if (entry.specSha256 !== diagramHash(diagram)) report.error(`image "${diagram.id}"`, "stale: the JSON changed after the PNG was drawn, render again")
    const data = readFileSync(png)
    if (entry.pngSha256 !== sha256(data)) report.error(`image "${diagram.id}"`, "PNG differs from the manifest (edited or replaced by hand)")
    for (const problem of pngProblems(data)) report.error(`image "${diagram.id}"`, problem)
  }
  report.note(`images: ${spec.diagrams.length} diagrams compared with ${manifestPath}`)
}

/**
 * After the human edited a diagram in Visual Paradigm and exported the PNG by hand, record that
 * PNG in the manifest as "manual". Allowed only while the JSON is unchanged since the render
 * (specSha256 matches); the PNG must still be a usable white-background image.
 */
function acceptManual(specPath, spec, report) {
  const manifestPath = join(dirname(specPath), "img", "manifest.json")
  if (!existsSync(manifestPath)) {
    report.error("images", `${manifestPath} missing: render once first`)
    return
  }
  const manifest = JSON.parse(readFileSync(manifestPath, "utf8"))
  for (const diagram of spec.diagrams) {
    const entry = manifest.diagrams?.[diagram.id]
    const png = join(dirname(specPath), "img", `${diagram.id}.png`)
    if (!entry || !existsSync(png)) {
      report.error(`image "${diagram.id}"`, "no rendered PNG or no manifest entry")
      continue
    }
    if (entry.specSha256 !== diagramHash(diagram)) {
      report.error(`image "${diagram.id}"`, "the JSON changed after this image was drawn: render again, then edit by hand")
      continue
    }
    const data = readFileSync(png)
    const problems = pngProblems(data)
    if (problems.length) {
      for (const problem of problems) report.error(`image "${diagram.id}"`, problem)
      continue
    }
    const hash = sha256(data)
    if (hash === entry.pngSha256) continue
    entry.pngSha256 = hash
    entry.manual = true
    entry.manualAt = new Date().toISOString()
    report.note(`image "${diagram.id}": hand-edited PNG accepted and marked manual`)
  }
  if (!report.errors.length) writeFileSync(manifestPath, `${JSON.stringify(manifest, null, 2)}\n`, "utf8")
}

function checkMarkdown(files, specPath, spec, report) {
  const labels = new Map()
  const manifestPath = join(dirname(specPath), "img", "manifest.json")
  const manifest = existsSync(manifestPath) ? JSON.parse(readFileSync(manifestPath, "utf8")) : null
  const specById = new Map(spec.diagrams.map((d) => [d.id, d]))
  for (const file of files) {
    const lines = readFileSync(file, "utf8").split(/\r?\n/)
    lines.forEach((line, i) => {
      for (const m of line.matchAll(/!\[([^\]]*)\]\(([^)]+\.png)\)/g)) {
        const at = `${file}:${i + 1}`
        const png = resolve(dirname(file), m[2])
        if (!existsSync(png)) report.error(at, `image ${m[2]} not found`)
        const id = png.split(/[\\/]/).pop().replace(/\.png$/, "")
        if (specById.has(id) && manifest?.diagrams?.[id]?.specSha256 !== diagramHash(specById.get(id))) report.error(at, `image ${id} is stale against its JSON`)
        const caption = lines.slice(i + 1, i + 4).find((l) => /^\*?Hình \d+\.\d+\.?\s/.test(l.trim()))
        const label = caption?.match(/Hình \d+\.\d+/)?.[0]
        if (!label) report.error(at, "no caption line 'Hình x.y. Tên' within 3 lines below the image")
        else if (labels.has(label)) report.error(at, `${label} already used at ${labels.get(label)}`)
        else labels.set(label, at)
      }
    })
  }
  report.note(`markdown: ${labels.size} figure labels in ${files.length} files`)
}

/** Plain reading guide from the JSON, so the text beside a figure lists exactly what the figure draws. */
function describe(spec) {
  const out = []
  for (const d of spec.diagrams) {
    out.push(`## ${d.id} (${d.type ?? "usecase"}): ${d.name}`)
    if ((d.type ?? "usecase") === "usecase") {
      const name = new Map([...(d.actors ?? []), ...(d.useCases ?? [])].map((x) => [x.id, x.name]))
      out.push(`Tác nhân: ${(d.actors ?? []).map((a) => a.name).join("; ")}`)
      for (const l of d.links ?? []) out.push(`- ${l.type}: ${name.get(l.from)} -> ${name.get(l.to)}${l.point ? ` (điểm mở rộng: ${l.point})` : ""}`)
    } else if (d.type === "sequence") {
      let n = 0
      const who = new Map((d.participants ?? []).map((x) => [x.id, x.name]))
      const walk = (steps, indent) => {
        for (const s of steps ?? []) {
          if (s.fragment) for (const op of s.operands ?? []) { out.push(`${indent}[${s.fragment}] ${op.guard}`); walk(op.steps, `${indent}  `) }
          else if (s.note) out.push(`${indent}Ghi chú: ${s.note}`)
          else out.push(`${indent}${++n}. ${who.get(s.from) ?? s.from} ${s.type === "return" ? "trả về" : "gọi"} ${who.get(s.to) ?? s.to}: ${s.text}`)
        }
      }
      walk(d.steps, "")
    } else if (d.type === "erd") {
      const t = new Map((d.tables ?? []).map((x) => [x.id, x.name]))
      for (const r of d.relations ?? []) out.push(`- Một bản ghi của ${t.get(r.parent)} có nhiều bản ghi của ${t.get(r.child)}; mỗi bản ghi của ${t.get(r.child)} thuộc một ${t.get(r.parent)}`)
    } else if (d.type === "class") {
      const c = new Map((d.classes ?? []).map((x) => [x.id, x.name]))
      for (const r of d.relations ?? []) out.push(`- ${r.type ?? "association"}: ${c.get(r.from)} (${r.fromMult ?? "-"}) -> ${c.get(r.to)} (${r.toMult ?? "-"})`)
    } else if (d.type === "component") {
      const flat = (t) => String(t).replace(/\n/g, " ")
      const n = new Map((d.frames ?? []).flatMap((f) => [[f.id, f.name], ...(f.items ?? []).map((it) => [it.id, it.name])]))
      for (const f of d.frames ?? []) out.push(`${flat(f.name)}: ${(f.items ?? []).map((it) => flat(it.name)).join("; ")}`)
      for (const l of d.links ?? []) out.push(`- ${flat(n.get(l.from))} phụ thuộc ${flat(n.get(l.to))}${l.label ? ` (${flat(l.label)})` : ""}`)
    }
    out.push("")
  }
  return out.join("\n")
}

/** ERD JSON written from the migrations, so the owner pastes it instead of typing columns by hand. */
function scaffoldErd(names, root) {
  const db = loadDatabase(root)
  const chosen = names.map((n) => db.tables.get(n.toLowerCase()) ?? null)
  const missing = names.filter((_, i) => !chosen[i])
  if (missing.length) {
    console.error(`Not in any migration: ${missing.join(", ")}`)
    process.exit(1)
  }
  const idOf = (t) => t.name.replace(/^tbl/, "").toLowerCase()
  const tables = chosen.map((t) => ({
    id: idOf(t),
    name: t.name,
    columns: [...t.columns.values()].map((c) => [c.name, c.type.replace(/\s+/g, "_"), c.pk && "PK", c.ref && "FK", !c.notNull && "NULL", t.uniqueColumns.has(c.name.toLowerCase()) && !c.pk && "U"].filter(Boolean).join(" ")),
  }))
  const relations = []
  for (const t of chosen) {
    const parents = new Set()
    for (const c of t.columns.values()) {
      const parent = c.ref && chosen.find((p) => p.name.toLowerCase() === c.ref)
      if (parent && parent !== t && !parents.has(parent.name)) {
        parents.add(parent.name)
        relations.push({ child: idOf(t), parent: idOf(parent) })
      }
    }
  }
  console.log(JSON.stringify({ id: "erd-NN-name", name: "ERD name", type: "erd", tables, relations }, null, 2))
}

function main() {
  const argv = process.argv.slice(2)
  if (argv.includes("--scaffold-erd")) {
    scaffoldErd(argv[argv.indexOf("--scaffold-erd") + 1].split(","), findRepoRoot(process.cwd()))
    return
  }
  const specArg = argv.find((a) => !a.startsWith("--") && a.endsWith(".json"))
  if (!specArg) {
    console.error("Usage: verify-diagrams.mjs <spec.json> [--describe] [--accept-manual] [--check-images [--final]] [--md a.md,b.md]")
    process.exit(2)
  }
  const specPath = resolve(specArg)
  const spec = JSON.parse(readFileSync(specPath, "utf8"))
  const root = findRepoRoot(dirname(specPath))
  if (argv.includes("--describe")) {
    console.log(describe(spec))
    return
  }
  const report = verifySource(spec, root)
  if (argv.includes("--accept-manual")) acceptManual(specPath, spec, report)
  if (argv.includes("--check-images")) checkImages(specPath, spec, argv.includes("--final"), report)
  const md = argv[argv.indexOf("--md") + 1]
  if (argv.includes("--md") && md) checkMarkdown(md.split(",").map((f) => resolve(f)), specPath, spec, report)
  for (const line of [...report.notes, ...report.warnings, ...report.errors]) console.log(line)
  console.log(`\n${report.errors.length} error(s), ${report.warnings.length} warning(s)`)
  process.exit(report.errors.length ? 1 : 0)
}

if (process.argv[1] && resolve(process.argv[1]) === resolve(fileURLToPath(import.meta.url))) main()
