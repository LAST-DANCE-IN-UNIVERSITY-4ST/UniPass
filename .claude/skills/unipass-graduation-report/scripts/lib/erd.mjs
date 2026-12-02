import { orthoLayoutBoxes } from "./ucroute.mjs"
import { DIAGRAM_BACKGROUND_WHITE, boxRoute, captionXml, connectorXml, escapeXml, fail, round, textWidth, uniqueIds, watermarkSpacer, whiteCanvas } from "./xml.mjs"

const HEADER_H = 26
const ROW_H = 18
const H_GAP = 120
const V_GAP = 80
const MAX_PER_ROW = 4

/**
 * Type names Visual Paradigm renders as written (checked in the exported PNG on 15/11/2026).
 * Any other name (text, boolean, datetime, uuid, ...) is drawn as "integer", so it is not native.
 */
const VP_TYPES = new Set([
  "integer", "bigint", "smallint", "tinyint", "varchar", "char", "numeric", "decimal", "float", "double",
  "date", "time", "timestamp", "bit", "binary",
])
const SAME_TYPE = { int: "integer", int4: "integer", int8: "bigint", int2: "smallint", nvarchar: "varchar", nchar: "char" }
const FLAGS = new Set(["PK", "FK", "NULL", "U"])

/** "RideId bigint PK", "email varchar(50) U" or { name, type, pk, nullable, unique } */
function parseColumn(column, where) {
  if (typeof column === "object") {
    if (!column.name || !column.type) fail(`${where}: column needs a name and a type`)
    return { name: column.name, type: column.type, pk: Boolean(column.pk), fk: Boolean(column.fk), nullable: Boolean(column.nullable), unique: Boolean(column.unique) }
  }
  const [name, type, ...flags] = String(column).trim().split(/\s+/)
  if (!name || !type) fail(`${where}: column "${column}" must be "Name type [PK] [FK] [U] [NULL]"`)
  for (const flag of flags) if (!FLAGS.has(flag.toUpperCase())) fail(`${where}: column "${column}" has unknown flag "${flag}"`)
  const upper = flags.map((f) => f.toUpperCase())
  return { name, type, pk: upper.includes("PK"), fk: upper.includes("FK"), nullable: upper.includes("NULL"), unique: upper.includes("U") }
}

/** Returns the Visual Paradigm type, length and scale, or null when Visual Paradigm cannot draw this type. */
function nativeType(type) {
  const match = type.toLowerCase().match(/^([a-z0-9]+)(?:\((\d+)(?:,(\d+))?\))?$/)
  if (!match) return null
  const base = SAME_TYPE[match[1]] ?? match[1]
  if (!VP_TYPES.has(base)) return null
  return { type: base, length: match[2] ? Number(match[2]) : null, scale: match[3] ? Number(match[3]) : null }
}

/**
 * PostgreSQL types that Visual Paradigm 18.1 does not know. VP keeps a fixed list of generic types in `type` (anything else
 * silently becomes "integer"), so each one gets the closest generic type to draw. The exact PostgreSQL name is always kept in
 * the `typeName` property and in the column description, so it survives every edit in VP and nothing is lost.
 */
const GENERIC_FOR = {
  uuid: { type: "char", length: 36 },
  text: { type: "clob" },
  boolean: { type: "bit" },
  bool: { type: "bit" },
  timestamptz: { type: "timestamp" },
  jsonb: { type: "clob" },
  json: { type: "clob" },
  bytea: { type: "blob" },
  inet: { type: "varchar", length: 45 },
}

/** The generic type to store for a column: its own when native, else the closest one from GENERIC_FOR (or varchar). */
function storedType(column) {
  const native = nativeType(column.type)
  if (native) return native
  const base = column.type.toLowerCase().replace(/\(.*$/, "")
  const g = GENERIC_FOR[base] ?? { type: "varchar" }
  return { type: g.type, length: g.length ?? null, scale: null }
}

function columnXml(id, column) {
  const t = storedType(column)
  const exact = nativeType(column.type) ? "" : `<StringProperty name="typeName" value="${escapeXml(column.type)}"/>`
  const note = `PostgreSQL: ${column.type}`
  const doc = `<HTMLProperty name="documentation" plainTextValue="${escapeXml(note)}" value="${escapeXml(note)}"/>`
  const typeXml = `<StringProperty name="type" value="${t.type}"/>${t.length ? `<IntegerProperty name="length" value="${t.length}"/>` : ""}${t.scale !== null ? `<IntegerProperty name="scale" value="${t.scale}"/>` : ""}${exact}`
  return `\t\t\t\t<Model id="${id}" modelType="DBColumn" name="${escapeXml(column.name)}"><ModelProperties><StringProperty name="name" value="${escapeXml(column.name)}"/>${typeXml}${doc}<BooleanProperty name="primaryKey" value="${column.pk}"/><BooleanProperty name="foreignKey" value="${Boolean(column.fk)}"/><BooleanProperty name="nullable" value="${column.nullable}"/><BooleanProperty name="unique" value="${column.unique}"/></ModelProperties></Model>\n`
}

function layout(tables) {
  const perRow = Math.min(MAX_PER_ROW, Math.ceil(Math.sqrt(tables.length)))
  let y = 40
  for (let i = 0; i < tables.length; i += perRow) {
    const row = tables.slice(i, i + perRow)
    let x = 40
    for (const table of row) {
      table.x = x
      table.y = y
      x += table.w + H_GAP
    }
    y += Math.max(...row.map((t) => t.h)) + V_GAP
  }
}

export function buildErDiagram(diagram, prefix, shared) {
  const where = `ER diagram "${diagram.id}"`
  const specTables = diagram.tables ?? []
  if (specTables.length === 0) fail(`${where}: tables are required`)
  const ids = uniqueIds(where, specTables)
  const tables = specTables.map((t) => ({
    id: t.id,
    name: t.name ?? fail(`${where}: table "${t.id}" needs a name`),
    columns: (t.columns ?? []).map((c) => parseColumn(c, `${where} table "${t.id}"`)),
  }))
  // One type Visual Paradigm cannot draw switches the whole diagram to "Name : type" labels, so no column shows a wrong type.
  const typesInName = false
  for (const table of tables) {
    for (const column of table.columns) column.label = column.name
    const nameW = Math.max(textWidth(table.name) + 20, ...table.columns.map((c) => textWidth(c.label)))
    const typeW = typesInName ? 0 : Math.max(0, ...table.columns.map((c) => textWidth(c.type))) + 20
    table.w = round(nameW + typeW + 80)
    table.h = HEADER_H + table.columns.length * ROW_H + 12
  }
  const relations = diagram.relations ?? []
  for (const r of relations) {
    if (!ids.has(r.child) || !ids.has(r.parent)) fail(`${where}: relation needs a known child and parent table`)
  }
  // layout "ortho": square lines from the layered router (ucroute.mjs); the old grid stays for the diagrams that do not ask for it
  const ortho = diagram.layout === "ortho" ? orthoLayoutBoxes(tables.map((t) => ({ id: t.id, w: t.w, h: t.h })), relations.map((r) => ({ parent: r.parent, child: r.child }))) : null
  if (ortho) for (const t of tables) Object.assign(t, ortho.nodes.get(t.id))
  else layout(tables)

  const modelId = (id) => `m_table_${id}`
  const shapeId = (id) => `s_${prefix}${id}`
  for (const table of tables) {
    const signature = JSON.stringify({ table: specTables.find((t) => t.id === table.id), typesInName })
    shared.add(modelId(table.id), signature, () => {
      const columns = table.columns.map((c, i) => columnXml(`${modelId(table.id)}_c${i}`, c)).join("")
      return `\t\t<Model id="${modelId(table.id)}" modelType="DBTable" name="${escapeXml(table.name)}">\n\t\t\t<ModelProperties><StringProperty name="name" value="${escapeXml(table.name)}"/></ModelProperties>\n${columns ? `\t\t\t<ChildModels>\n${columns}\t\t\t</ChildModels>\n` : ""}\t\t</Model>\n`
    })
  }

  const byId = new Map(tables.map((t) => [t.id, t]))
  let models = ""
  let connectors = ""
  let bottom = Math.max(...tables.map((t) => t.y + t.h))
  const lanes = new Map()
  relations.forEach((r, i) => {
    const relId = `${prefix}fk${i}`
    // Visual Paradigm stores a foreign key from the referenced (parent) table to the referencing (child) table.
    const parent = byId.get(r.parent)
    const child = byId.get(r.child)
    models += `\t\t<Model id="m_${relId}" modelType="DBForeignKey"><ModelProperties><ModelRefProperty name="from"><ModelRef id="${modelId(parent.id)}"/></ModelRefProperty><ModelRefProperty name="to"><ModelRef id="${modelId(child.id)}"/></ModelRefProperty><StringProperty name="fromMultiplicity" value="${escapeXml(r.parentMult ?? "1")}"/><StringProperty name="toMultiplicity" value="${escapeXml(r.childMult ?? "0..*")}"/></ModelProperties></Model>\n`
    const routed = ortho?.routes.get(i)
    const points = routed ? (routed.flipped ? [...routed.points].reverse() : routed.points) : boxRoute(parent, child, tables, lanes)
    bottom = Math.max(bottom, ...points.map((p) => p.y))
    connectors += connectorXml({
      id: `c_${relId}`,
      modelId: `m_${relId}`,
      shapeType: "DBForeignKey",
      from: shapeId(parent.id),
      to: shapeId(child.id),
      points,
    })
  })

  const spacer = watermarkSpacer(prefix, Math.max(...tables.map((t) => t.x + t.w)), bottom)
  models += spacer.model
  const canvas = ortho ? whiteCanvas(prefix, Math.max(...tables.map((t) => t.x + t.w), ...[...(ortho.routes.values())].flatMap((r) => r.points.map((q) => q.x))), bottom) : null
  if (canvas) models += canvas.model
  const shapes =
    (canvas ? canvas.shape : "") +
    tables
      .map(
        (t) =>
          `\t\t\t\t<Shape id="${shapeId(t.id)}" model="${modelId(t.id)}" shapeType="DBTable" x="${t.x}" y="${t.y}" width="${t.w}" height="${t.h}">${captionXml(0, 0, t.w, 15, "FreeMove")}</Shape>\n`,
      )
      .join("") + spacer.shape
  const diagramXml = `\t\t<Diagram diagramType="ERDiagram" id="${prefix}diagram" name="${escapeXml(diagram.name)}">
\t\t\t<DiagramProperties>${DIAGRAM_BACKGROUND_WHITE}<IntegerProperty name="_showDBTableColumnsMode" value="1"/><BooleanProperty name="_showColumnTypes" value="${!typesInName}"/><BooleanProperty name="_showColumnUserType" value="false"/><BooleanProperty name="showDiagramFrame" value="false"/></DiagramProperties>
\t\t\t<Shapes>\n${shapes}\t\t\t</Shapes>
\t\t\t<Connectors>\n${connectors}\t\t\t</Connectors>
\t\t</Diagram>\n`
  return { models, diagramXml }
}
