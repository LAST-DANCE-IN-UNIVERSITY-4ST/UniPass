#!/usr/bin/env node
/**
 * Turns Mermaid files (.mmd) into the diagram spec (.uc.json) that verify-diagrams.mjs
 * and uc-to-vpp.mjs read. The AI writes Mermaid, this script parses it with no library,
 * the existing tools check it against the repo and draw it in Visual Paradigm.
 *
 * Usage (from repo root):
 *   node .cursor/skills/unipass-graduation-report/scripts/mermaid-to-spec.mjs <dir|file.mmd ...> --project <name> [--out spec.uc.json]
 *   node .cursor/skills/unipass-graduation-report/scripts/mermaid-to-spec.mjs --scaffold-erd tblStop,tblRoute   (Mermaid ER from migrations)
 *
 * One diagram per file. Supported: sequenceDiagram, classDiagram, erDiagram, and
 * flowchart for use cases (Mermaid has no use case type; see references/mermaid-conventions.md).
 * Header comments carry what Mermaid cannot: `%% id: uc-01-x`, `%% name: UC chi tiet x`.
 * Anything it cannot read is an error with the file and line. It never guesses.
 */
import { existsSync, readFileSync, readdirSync, statSync, writeFileSync } from "node:fs"
import { basename, dirname, extname, join, resolve } from "node:path"
import { spawnSync } from "node:child_process"

class MermaidError extends Error {}
const fail = (file, line, msg) => {
  throw new MermaidError(`${file}${line ? `:${line}` : ""}: ${msg}`)
}

/** Strip front matter and code fences; return lines with their original numbers and the %% directives. */
function prepare(text, file) {
  let lines = text.replace(/\r/g, "").split("\n")
  let start = 0
  if (lines[0]?.trim() === "---") {
    const end = lines.indexOf("---", 1)
    if (end > 0) start = end + 1
  }
  const body = []
  const directives = { srs: {}, source: {}, entity: {}, side: {}, partial: new Set(), kind: {}, group: {} }
  const meta = {}
  for (let i = start; i < lines.length; i++) {
    const raw = lines[i]
    const t = raw.trim()
    if (!t || t.startsWith("```")) continue
    const d = /^%%\s*([a-zA-Z]+)\s*:\s*(.*)$/.exec(t)
    if (d) {
      const key = d[1]
      const val = d[2].trim()
      if (["srs", "source", "entity", "side", "kind", "group"].includes(key)) {
        for (const pair of val.split(",")) {
          const m = /^\s*([\w-]+)\s*=\s*(.+?)\s*$/.exec(pair)
          if (!m) fail(file, i + 1, `directive "${key}" needs id=value pairs, got "${val}"`)
          directives[key][m[1]] = m[2]
        }
      } else if (key === "partial") val.split(",").forEach((x) => directives.partial.add(x.trim()))
      else meta[key] = val
      continue
    }
    if (t.startsWith("%%")) continue
    body.push({ n: i + 1, t })
  }
  return { body, directives, meta }
}

const strip = (s) => s.trim().replace(/^"(.*)"$/, "$1").trim()

/* ---------- sequence ---------- */
const FRAGMENTS = new Set(["alt", "opt", "loop", "par", "break", "critical"])
const ROBUSTNESS = new Set(["boundary", "control", "entity"])

function parseSequence(body, file, directives) {
  let numbered = false
  const participants = []
  const ids = new Set()
  const root = []
  const stack = [{ steps: root }]
  const cur = () => stack[stack.length - 1]
  for (const { n, t } of body.slice(1)) {
    if (/^autonumber\b/.test(t)) {
      numbered = true
      continue
    }
    let m = /^(actor|participant)\s+(\w+)(?:@\{\s*"type"\s*:\s*"(\w+)"\s*\})?(?:\s+as\s+(.+))?$/.exec(t)
    if (m) {
      const [, word, id, type, as] = m
      let kind = word === "actor" ? "actor" : "lifeline"
      if (type) {
        if (!ROBUSTNESS.has(type)) fail(file, n, `participant type "${type}" is not supported; use boundary, control or entity`)
        kind = type
      }
      if (directives.kind[id]) kind = directives.kind[id]
      if (ids.has(id)) fail(file, n, `participant "${id}" declared twice`)
      ids.add(id)
      participants.push({ id, name: as ? strip(as) : id, kind })
      continue
    }
    m = /^(alt|opt|loop|par|break|critical)\b\s*(.*)$/.exec(t)
    if (m && FRAGMENTS.has(m[1])) {
      const frag = { fragment: m[1], operands: [{ guard: strip(m[2]) || m[1], steps: [] }] }
      cur().steps.push(frag)
      stack.push({ frag, steps: frag.operands[0].steps })
      continue
    }
    m = /^(else|and|option)\b\s*(.*)$/.exec(t)
    if (m) {
      const top = cur()
      if (!top.frag) fail(file, n, `"${m[1]}" outside a fragment`)
      const operand = { guard: strip(m[2]) || "else", steps: [] }
      top.frag.operands.push(operand)
      top.steps = operand.steps
      continue
    }
    if (t === "end") {
      if (stack.length === 1) fail(file, n, `"end" with no open fragment`)
      stack.pop()
      continue
    }
    m = /^Note\s+(?:over|left of|right of)\s+(\w+)(?:\s*,\s*\w+)?\s*:\s*(.+)$/i.exec(t)
    if (m) {
      cur().steps.push({ note: strip(m[2]), over: m[1] })
      continue
    }
    m = /^(\w+)\s*(-->>|->>|-->|->)\s*[+-]?(\w+)\s*:\s*(.*)$/.exec(t)
    if (m) {
      const [, from, arrow, to, text] = m
      for (const id of [from, to]) if (!ids.has(id)) fail(file, n, `participant "${id}" is used but not declared (add "participant ${id} as ...")`)
      const step = { from, to, text: strip(text) }
      if (arrow.startsWith("--")) step.type = "return"
      cur().steps.push(step)
      continue
    }
    if (/^(activate|deactivate|rect|box|create|destroy|critical)\b/.test(t)) fail(file, n, `"${t.split(/\s/)[0]}" is not supported by the drawing tool`)
    fail(file, n, `cannot read sequence line: ${t}`)
  }
  if (stack.length !== 1) fail(file, null, "a fragment is not closed with end")
  if (participants.length < 2) fail(file, null, "a sequence needs at least two participants")
  if (!numbered) fail(file, null, 'a sequence diagram needs the line "autonumber" under sequenceDiagram: every message carries its step number 1..n, the same number as the step of the text')
  return { type: "sequence", participants, steps: root }
}

/* ---------- class ---------- */
const CLASS_REL = [
  [/^<\|--$/, (a, b) => ({ type: "generalization", from: b, to: a, swap: true })],
  [/^--\|>$/, (a, b) => ({ type: "generalization", from: a, to: b })],
  [/^\*--$/, (a, b) => ({ type: "composition", from: a, to: b })],
  [/^--\*$/, (a, b) => ({ type: "composition", from: b, to: a, swap: true })],
  [/^o--$/, (a, b) => ({ type: "aggregation", from: a, to: b })],
  [/^--o$/, (a, b) => ({ type: "aggregation", from: b, to: a, swap: true })],
  [/^(-->|--)$/, (a, b) => ({ type: "association", from: a, to: b })],
]

function parseClass(body, file, directives) {
  const classes = new Map()
  const relations = []
  const get = (id, n) => {
    if (!/^\w+$/.test(id)) fail(file, n, `class name "${id}" must be letters, digits, underscore`)
    if (!classes.has(id)) classes.set(id, { id: id.toLowerCase(), name: id, attributes: [], operations: [] })
    return classes.get(id)
  }
  const addMember = (c, text, n) => {
    const member = strip(text)
    if (!/^[-+#~]/.test(member)) fail(file, n, `member "${member}" needs UML visibility (- + # ~) and the form "-name: Type" or "+name(p: T): R"`)
    ;(member.includes("(") ? c.operations : c.attributes).push(member)
  }
  let open = null
  for (const { n, t } of body.slice(1)) {
    if (open) {
      if (t === "}") open = null
      else addMember(open, t, n)
      continue
    }
    let m = /^class\s+(\w+)\s*\{$/.exec(t)
    if (m) {
      open = get(m[1], n)
      continue
    }
    m = /^class\s+(\w+)$/.exec(t)
    if (m) {
      get(m[1], n)
      continue
    }
    m = /^(\w+)\s*:\s*([-+#~].+)$/.exec(t)
    if (m) {
      addMember(get(m[1], n), m[2], n)
      continue
    }
    m = /^(\w+)\s*(?:"([^"]*)")?\s*(<\|--|--\|>|\*--|--\*|o--|--o|-->|--)\s*(?:"([^"]*)")?\s*(\w+)\s*(?::\s*(.*))?$/.exec(t)
    if (m) {
      const [, a, leftMult, op, rightMult, b, label] = m
      get(a, n)
      get(b, n)
      const rule = CLASS_REL.find(([re]) => re.test(op))
      const r = rule[1](a.toLowerCase(), b.toLowerCase())
      const rel = { type: r.type, from: r.from, to: r.to }
      const fromIsLeft = r.from === a.toLowerCase()
      const fromMult = fromIsLeft ? leftMult : rightMult
      const toMult = fromIsLeft ? rightMult : leftMult
      if (fromMult) rel.fromMult = fromMult
      if (toMult) rel.toMult = toMult
      if (label) rel.name = strip(label)
      relations.push(rel)
      continue
    }
    fail(file, n, `cannot read class line: ${t}`)
  }
  if (open) fail(file, null, "a class block is not closed with }")
  const list = [...classes.values()].map((c) => {
    const out = { id: c.id, name: c.name }
    if (c.attributes.length) out.attributes = c.attributes
    if (c.operations.length) out.operations = c.operations
    if (directives.entity[c.name]) out.entity = directives.entity[c.name]
    return out
  })
  if (!list.length) fail(file, null, "no class found")
  return { type: "class", classes: list, ...(relations.length ? { relations } : {}) }
}

/* ---------- ER ---------- */
const ER_ONE = new Set(["||"])
const ER_OPT_ONE = new Set(["|o", "o|"])
const ER_MANY = new Set(["}o", "o{", "}|", "|{"])
const erMult = (tok) => (ER_ONE.has(tok) ? "1" : ER_OPT_ONE.has(tok) ? "0..1" : tok.includes("|") ? "1..*" : "0..*")

function parseEr(body, file, directives) {
  const tables = new Map()
  const relations = []
  let open = null
  for (const { n, t } of body.slice(1)) {
    if (open) {
      if (t === "}") {
        open = null
        continue
      }
      const m = /^(\S+)\s+(\w+)((?:\s+(?:PK|FK|UK|U)\s*,?)*)\s*(?:"([^"]*)")?$/.exec(t)
      if (!m) fail(file, n, `cannot read column "${t}". Form: type name [PK|FK|UK] ["NULL"]`)
      const [, type, name, keys, comment] = m
      const flags = (keys.match(/PK|FK|UK|U/g) ?? []).map((k) => (k === "UK" ? "U" : k))
      if (comment && /\bNULL\b/i.test(comment)) flags.push("NULL")
      open.columns.push([name, type, ...flags].join(" "))
      continue
    }
    let m = /^(\w+)\s*\{$/.exec(t)
    if (m) {
      if (tables.has(m[1])) fail(file, n, `table "${m[1]}" declared twice`)
      open = { id: m[1].toLowerCase(), name: m[1], columns: [] }
      tables.set(m[1], open)
      continue
    }
    m = /^(\w+)\s+(\|\||\|o|o\||\}o|\}\|)(?:--|\.\.)(\|\||o\||\|o|o\{|\|\{)\s+(\w+)\s*(?::\s*(.*))?$/.exec(t)
    if (m) {
      const [, left, lTok, rTok, right, label] = m
      if (ER_MANY.has(lTok) && ER_MANY.has(rTok)) fail(file, n, `${left} and ${right}: many-to-many has no foreign key; add the junction table`)
      const leftIsParent = !ER_MANY.has(lTok)
      const parent = leftIsParent ? left : right
      const child = leftIsParent ? right : left
      const parentTok = leftIsParent ? lTok : rTok
      const childTok = leftIsParent ? rTok : lTok
      relations.push({ child: child.toLowerCase(), parent: parent.toLowerCase(), parentMult: erMult(parentTok), childMult: erMult(childTok), ...(label && /^\w+$/.test(label.trim()) ? { column: label.trim() } : {}) })
      continue
    }
    fail(file, n, `cannot read ER line: ${t}`)
  }
  if (open) fail(file, null, "a table block is not closed with }")
  const list = [...tables.values()].map((tb) => ({ ...tb, ...(directives.partial.has(tb.name) ? { partial: true } : {}) }))
  if (!list.length) fail(file, null, "no table found")
  for (const r of relations) {
    for (const side of [r.child, r.parent]) if (!list.some((tb) => tb.id === side)) fail(file, null, `relation names table "${side}" that is not declared`)
  }
  // %% group: tblX=m1, tblY=m2 puts each table in a cluster (layout "clusters").
  const groups = Object.fromEntries(Object.entries(directives.group).map(([k, v]) => [k.toLowerCase(), v]))
  return { type: "erd", tables: list, ...(relations.length ? { relations } : {}), ...(Object.keys(groups).length ? { groups } : {}) }
}

/* ---------- use case (flowchart convention) ---------- */
const NODE = /(\w+)(?:\(\(\((.+?)\)\)\)|\(\((.+?)\)\)|\(\[(.+?)\]\))?/
function parseNodeRef(text, file, n, nodes) {
  const m = new RegExp(`^${NODE.source}$`).exec(text.trim())
  if (!m) fail(file, n, `cannot read node "${text.trim()}"`)
  const [, id, , actor, uc] = m
  if (actor !== undefined) nodes.set(id, { kind: "actor", name: strip(actor) })
  else if (uc !== undefined) nodes.set(id, { kind: "uc", name: strip(uc) })
  else if (!nodes.has(id)) fail(file, n, `node "${id}" is used before it is defined; write id((Actor)) or id([Use case]) the first time`)
  return id
}

function parseUseCase(body, file, directives, meta) {
  const nodes = new Map()
  const links = []
  let system = meta.system ?? null
  let inSystem = false
  for (const { n, t } of body.slice(1)) {
    let m = /^subgraph\s+\w+\s*\[\s*"?(.+?)"?\s*\]$/.exec(t) ?? /^subgraph\s+(.+)$/.exec(t)
    if (m) {
      system = strip(m[1])
      inSystem = true
      continue
    }
    if (t === "end") {
      inSystem = false
      continue
    }
    m = /^(.+?)\s*(-\.->|-->|---|==>)\s*(?:\|([^|]*)\|)?\s*(.+)$/.exec(t)
    if (m) {
      const [, l, , label, r] = m
      const from = parseNodeRef(l, file, n, nodes)
      const to = parseNodeRef(r, file, n, nodes)
      const lab = label ? label.trim() : ""
      const link = { from, to }
      if (/^include$/i.test(lab)) link.type = "include"
      else if (/^extend\b/i.test(lab)) {
        link.type = "extend"
        const p = /^extend\s*:\s*(.+)$/i.exec(lab)
        if (p) link.point = p[1].trim()
      } else if (/^generalization$/i.test(lab)) link.type = "generalization"
      else if (!lab) link.type = "association"
      else fail(file, n, `link label "${lab}" is not include, extend[: point] or generalization`)
      links.push(link)
      continue
    }
    m = /^(\w+)(?:\(\(\((.+?)\)\)\)|\(\((.+?)\)\)|\(\[(.+?)\]\))$/.exec(t)
    if (m) {
      parseNodeRef(t, file, n, nodes)
      continue
    }
    fail(file, n, `cannot read use case line: ${t}`)
  }
  void inSystem
  const actors = []
  const useCases = []
  for (const [id, node] of nodes) {
    if (node.kind === "actor") actors.push({ id, name: node.name, ...(directives.side[id] ? { side: directives.side[id] } : {}) })
    else useCases.push({ id, name: node.name, ...(directives.srs[id] ? { srs: directives.srs[id] } : {}), ...(directives.source[id] ? { source: directives.source[id] } : {}) })
  }
  const kindOf = (id) => nodes.get(id)?.kind
  for (const l of links) {
    if (l.type === "association" && kindOf(l.from) === "uc" && kindOf(l.to) === "actor") [l.from, l.to] = [l.to, l.from]
    if (l.type === "association" && !(kindOf(l.from) === "actor" && kindOf(l.to) === "uc")) fail(file, null, `plain link ${l.from} to ${l.to} must join an actor and a use case`)
    if (l.type === "generalization" && kindOf(l.from) !== kindOf(l.to)) fail(file, null, `generalization ${l.from} to ${l.to}: join two actors or two use cases, never one of each`)
    if ((l.type === "include" || l.type === "extend") && !(kindOf(l.from) === "uc" && kindOf(l.to) === "uc")) fail(file, null, `${l.type} ${l.from} to ${l.to} must join two use cases`)
  }
  for (const uc of useCases) {
    const points = [...new Set(links.filter((l) => l.type === "extend" && l.to === uc.id && l.point).map((l) => l.point))]
    if (points.length) uc.extensionPoints = points
  }
  if (!actors.length || !useCases.length) fail(file, null, "a use case diagram needs at least one actor and one use case")
  return { type: "usecase", ...(system ? { system } : {}), actors, useCases, links }
}

/* ---------- driver ---------- */
export function convertMermaid(text, file) {
  const { body, directives, meta } = prepare(text, file)
  if (!body.length) fail(file, null, "empty diagram")
  const head = body[0].t.split(/\s+/)[0]
  let diagram
  if (head === "sequenceDiagram") diagram = parseSequence(body, file, directives)
  else if (head === "classDiagram") diagram = parseClass(body, file, directives)
  else if (head === "erDiagram") diagram = parseEr(body, file, directives)
  else if (head === "flowchart" || head === "graph") diagram = parseUseCase(body, file, directives, meta)
  else fail(file, body[0].n, `diagram kind "${head}" is not supported (sequenceDiagram, classDiagram, erDiagram, flowchart for use cases)`)
  const id = meta.id ?? basename(file, extname(file))
  if (!/^[a-z0-9-]+$/.test(id)) fail(file, null, `id "${id}" must be lowercase ascii, digits, dashes; add "%% id: ..." at the top`)
  const name = meta.name ?? id
  if (/[\\/:*?"<>|]/.test(name)) fail(file, null, `name "${name}" is not a valid file name`)
  return { id, name, ...(meta.layout ? { layout: meta.layout } : {}), ...(meta.level ? { level: meta.level } : {}), ...diagram }
}

function collect(inputs) {
  const files = []
  for (const input of inputs) {
    const p = resolve(input)
    if (!existsSync(p)) throw new MermaidError(`not found: ${input}`)
    if (statSync(p).isDirectory()) {
      for (const f of readdirSync(p).sort()) if (f.endsWith(".mmd")) files.push(join(p, f))
    } else files.push(p)
  }
  if (!files.length) throw new MermaidError("no .mmd file found")
  return files
}

/** Mermaid ER text written from the Flyway migrations, so columns are never typed by hand. */
function scaffoldMermaidEr(names) {
  const here = dirname(new URL(import.meta.url).pathname)
  const r = spawnSync("node", [join(here, "verify-diagrams.mjs"), "--scaffold-erd", names], { encoding: "utf8" })
  if (r.status !== 0) throw new MermaidError(`scaffold failed: ${r.stderr || r.stdout}`)
  const d = JSON.parse(r.stdout)
  const idToName = new Map(d.tables.map((t) => [t.id, t.name]))
  const out = ["%% id: erd-NN-name", "%% name: ERD name", "erDiagram"]
  for (const t of d.tables) {
    out.push(`  ${t.name} {`)
    for (const c of t.columns) {
      const [name, type, ...flags] = c.split(" ")
      const keys = flags.filter((f) => ["PK", "FK", "U"].includes(f)).map((f) => (f === "U" ? "UK" : f))
      out.push(`    ${type} ${name}${keys.length ? ` ${keys.join(", ")}` : ""}${flags.includes("NULL") ? ' "NULL"' : ""}`)
    }
    out.push("  }")
  }
  for (const r2 of d.relations ?? []) out.push(`  ${idToName.get(r2.parent)} ||--o{ ${idToName.get(r2.child)} : has`)
  console.log(out.join("\n"))
}

function main(argv) {
  if (argv[0] === "--scaffold-erd") return scaffoldMermaidEr(argv[1])
  const inputs = []
  let project = null
  let out = null
  for (let i = 0; i < argv.length; i++) {
    if (argv[i] === "--project") project = argv[++i]
    else if (argv[i] === "--out") out = argv[++i]
    else inputs.push(argv[i])
  }
  if (!inputs.length || !project) throw new MermaidError("Usage: mermaid-to-spec.mjs <dir|file.mmd ...> --project <name> [--out spec.uc.json]")
  const files = collect(inputs)
  const diagrams = files.map((f) => convertMermaid(readFileSync(f, "utf8"), f))
  const count = (steps) => steps.reduce((n, st) => n + (st.fragment ? st.operands.reduce((m, o) => m + count(o.steps), 0) : st.note !== undefined ? 0 : 1), 0)
  for (const d of diagrams) if (d.type === "sequence") console.log(`${d.id}: ${count(d.steps)} numbered messages (the text must have steps 1..${count(d.steps)})`)
  const spec = { project, generatedFrom: "mermaid: edit the .mmd files, not this file", diagrams }
  const target = out ? resolve(out) : join(dirname(files[0]), "..", `${project}.uc.json`)
  writeFileSync(target, JSON.stringify(spec, null, 2) + "\n")
  console.log(`${diagrams.length} diagram(s) -> ${target}`)
}

if (process.argv[1] && resolve(process.argv[1]) === resolve(new URL(import.meta.url).pathname)) {
  try {
    main(process.argv.slice(2))
  } catch (e) {
    if (e instanceof MermaidError) {
      console.error(`ERROR ${e.message}`)
      process.exit(1)
    }
    throw e
  }
}
