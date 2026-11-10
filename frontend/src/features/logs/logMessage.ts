/** Turns one system-log message into a short list line and field tables. */

export interface LogField {
  name: string
  value: string
}

export interface LogBlock {
  kind: "fields" | "grid"
  title: string
  columns: string[]
  rows: string[][]
}

export interface ParsedLog {
  summary: string
  hint: string
  actor: LogField[]
  headline: string
  blocks: LogBlock[]
}

const ACTOR_PREFIX = "Người thực hiện:"
const LEAD_COLUMNS = [
  "fullName",
  "passengerName",
  "email",
  "login",
  "routeName",
  "routeCode",
  "stopName",
  "ticketNo",
  "status",
  "id",
]

interface Section {
  groupKey: string
  fields: LogField[]
  records: { typeName: string; rows: LogField[][]; note: string } | null
}

export function parseLogMessage(message: string): ParsedLog {
  const lines = message.split(/\r?\n/).map((line) => line.trim()).filter((line) => line.length > 0)
  const actorLine = lines.find((line) => line.startsWith(ACTOR_PREFIX))
  const actor = actorLine ? parseActor(actorLine) : []
  const body = lines.filter((line) => !line.startsWith(ACTOR_PREFIX))
  const headline = body.find((line) => !isDump(line)) ?? ""
  const dumps = body.filter((line) => isDump(line))
  const notes = body.filter((line) => line !== headline && !isDump(line))
  const blocks = groupSections(dumps.map(parseDump))
  for (const note of notes) {
    blocks.push({
      kind: "fields",
      title: "Nội dung",
      columns: ["Nội dung"],
      rows: [[note]],
    })
  }
  const summarySource = headline || blocks[0]?.title || lines[0] || ""
  return {
    summary: clip(summarySource, 160),
    hint: hintFor(blocks, headline),
    actor,
    headline,
    blocks,
  }
}

function parseActor(line: string): LogField[] {
  const parts = line.split(" | ")
  const name = parts[0].slice(ACTOR_PREFIX.length).trim()
  const fields: LogField[] = [{ name: "Người thực hiện", value: name }]
  for (const part of parts.slice(1)) {
    const field = splitField(part)
    if (field) fields.push(field)
  }
  return fields
}

function isDump(line: string): boolean {
  return line.includes(" | ") && line.includes("=")
}

function parseDump(line: string): Section {
  const parts = line.split(" | ")
  const head = parts[0]
  const idMatch = head.match(/^(.*?)\s+id=(.*)$/)
  const groupKey = (idMatch ? idMatch[1] : head).trim()
  const fields: LogField[] = []
  if (idMatch) fields.push({ name: "id", value: idMatch[2].trim() })
  let records: Section["records"] = null
  for (const part of parts.slice(1)) {
    const field = splitField(part)
    if (!field) continue
    if (field.name === "kết quả") {
      records = explodeResult(field.value)
      if (records) continue
    }
    fields.push(field)
  }
  return { groupKey, fields, records }
}

function splitField(part: string): LogField | null {
  const at = part.indexOf("=")
  if (at <= 0) return null
  const name = part.slice(0, at).trim()
  if (!name) return null
  return { name, value: part.slice(at + 1).trim() }
}

function explodeResult(value: string): Section["records"] {
  const pieces = value.split(" ;; ").map((piece) => piece.trim()).filter((piece) => piece.length > 0)
  const notes = pieces.filter((piece) => piece.startsWith("…"))
  const data = pieces.filter((piece) => !piece.startsWith("…"))
  const parsed = data.map(parseRecord)
  if (parsed.length === 0 || parsed.some((row) => row == null)) return null
  const rows = parsed.filter((row): row is { typeName: string; fields: LogField[] } => row != null)
  return {
    typeName: rows[0].typeName,
    rows: rows.map((row) => row.fields),
    note: notes.join(" "),
  }
}

function parseRecord(value: string): { typeName: string; fields: LogField[] } | null {
  const open = value.indexOf("{")
  const close = value.lastIndexOf("}")
  if (open <= 0 || close <= open) return null
  const typeName = value.slice(0, open).trim()
  if (!/^[A-Za-z_][A-Za-z0-9_]*$/.test(typeName)) return null
  return { typeName, fields: splitRecordBody(value.slice(open + 1, close)) }
}

function splitRecordBody(body: string): LogField[] {
  const fields: LogField[] = []
  let current = ""
  let depth = 0
  const push = () => {
    const field = splitField(current.trim())
    if (field) fields.push(field)
    current = ""
  }
  for (let i = 0; i < body.length; i += 1) {
    const ch = body[i]
    if (ch === "{") depth += 1
    if (ch === "}") depth = Math.max(0, depth - 1)
    if (ch === "," && depth === 0 && body[i + 1] === " ") {
      push()
      i += 1
      continue
    }
    current += ch
  }
  push()
  return fields
}

function groupSections(sections: Section[]): LogBlock[] {
  const blocks: LogBlock[] = []
  let bucket: Section[] = []
  const flush = () => {
    if (bucket.length === 0) return
    blocks.push(bucket.length === 1 ? fieldsBlock(bucket[0]) : gridBlock(bucket))
    bucket = []
  }
  for (const section of sections) {
    if (section.records) {
      flush()
      if (section.fields.length > 0) blocks.push(fieldsBlock(section))
      blocks.push(recordGrid(section))
      if (section.records.note) {
        blocks.push({
          kind: "fields",
          title: section.records.typeName,
          columns: ["Nội dung"],
          rows: [[section.records.note]],
        })
      }
      continue
    }
    if (bucket.length > 0 && bucket[0].groupKey !== section.groupKey) flush()
    bucket.push(section)
  }
  flush()
  return blocks
}

function fieldsBlock(section: Section): LogBlock {
  return {
    kind: "fields",
    title: section.groupKey,
    columns: ["field", "value"],
    rows: section.fields.map((field) => [field.name, field.value]),
  }
}

function gridBlock(sections: Section[]): LogBlock {
  const columns: string[] = []
  for (const section of sections) {
    for (const field of section.fields) {
      if (!columns.includes(field.name)) columns.push(field.name)
    }
  }
  const ordered = orderColumns(columns)
  return {
    kind: "grid",
    title: sections[0].groupKey,
    columns: ordered,
    rows: sections.map((section) => ordered.map((column) => section.fields.find((field) => field.name === column)?.value ?? "")),
  }
}

function recordGrid(section: Section): LogBlock {
  const records = section.records
  if (!records) {
    return fieldsBlock(section)
  }
  const columns: string[] = []
  for (const row of records.rows) {
    for (const field of row) {
      if (!columns.includes(field.name)) columns.push(field.name)
    }
  }
  const ordered = orderColumns(columns)
  return {
    kind: "grid",
    title: records.typeName,
    columns: ordered,
    rows: records.rows.map((row) => ordered.map((column) => row.find((field) => field.name === column)?.value ?? "")),
  }
}

function orderColumns(columns: string[]): string[] {
  const lead = LEAD_COLUMNS.filter((name) => columns.includes(name))
  const rest = columns.filter((name) => !lead.includes(name))
  return [...lead, ...rest]
}

function hintFor(blocks: LogBlock[], headline: string): string {
  const parts = blocks
    .filter((block) => block.title !== "Nội dung")
    .map((block) => (block.kind === "grid" ? `${block.rows.length} ${block.title}` : block.title))
  if (parts.length === 0) return ""
  if (!headline && parts.length === 1 && blocks.every((block) => block.kind === "fields")) return ""
  if (parts.length <= 2) return parts.join(" · ")
  return `${parts.slice(0, 2).join(" · ")} · +${parts.length - 2}`
}

function clip(text: string, max: number): string {
  const flat = text.replace(/\s+/g, " ").trim()
  if (flat.length <= max) return flat
  return `${flat.slice(0, max - 1)}…`
}
