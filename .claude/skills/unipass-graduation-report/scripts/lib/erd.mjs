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


/**
 * Layout "clusters" for a large ERD: the tables of each group (a module) are laid out on their own with the square router, so a
 * module reads as one block; blocks stand side by side in rows. A key inside a block keeps its square route; a key between two
 * blocks has no route here and is drawn by boxRoute. Returns the same shape as orthoLayoutBoxes.
 */
function clusterLayout(tables, relations, groups) {
  const order = [...new Set(tables.map((t) => groups[t.id] ?? "zz"))]
  const nodes = new Map()
  const routes = new Map()
  const GAP = 160
  const ROW_W = 4200
  let x0 = 40
  let y0 = 40
  let rowH = 0
  for (const g of order) {
    const members = tables.filter((t) => (groups[t.id] ?? "zz") === g)
    const ids = new Set(members.map((t) => t.id))
    const inside = relations.map((r, i) => ({ r, i })).filter(({ r }) => ids.has(r.parent) && ids.has(r.child))
    const laid = orthoLayoutBoxes(members.map((t) => ({ id: t.id, w: t.w, h: t.h })), inside.map(({ r }) => ({ parent: r.parent, child: r.child })), { margin: 0 })
    let w = 0
    let h = 0
    for (const n of laid.nodes.values()) { w = Math.max(w, n.x + n.w); h = Math.max(h, n.y + n.h) }
    for (const r of laid.routes.values()) for (const q of r.points) { w = Math.max(w, q.x); h = Math.max(h, q.y) }
    if (x0 > 40 && x0 + w > ROW_W) { x0 = 40; y0 += rowH + GAP; rowH = 0 }
    for (const [id, n] of laid.nodes) nodes.set(id, { ...n, x: Math.round(n.x + x0), y: Math.round(n.y + y0) })
    inside.forEach(({ i }, k) => {
      const r = laid.routes.get(k)
      if (r) routes.set(i, { points: r.points.map((q) => ({ x: Math.round(q.x + x0), y: Math.round(q.y + y0) })), flipped: r.flipped })
    })
    x0 += w + GAP
    rowH = Math.max(rowH, h)
  }
  return { nodes, routes, crossCluster: true }
}

/** A square line between two clusters: out of the parent's side at its key row, along a vertical lane, into the child's side at
 *  the foreign key row. Lanes are spread so two lines never share the same vertical segment. */
function elbowRoute(parent, child, relation, lane) {
  const py = rowY(parent, parent.columns.findIndex((c) => c.pk)) ?? parent.y + parent.h / 2
  const cy = rowY(child, child.columns.findIndex((c) => relation.column && c.name.toLowerCase() === relation.column.toLowerCase())) ?? child.y + child.h / 2
  const rightward = parent.x + parent.w / 2 <= child.x + child.w / 2
  const sx = rightward ? parent.x + parent.w : parent.x
  const ex = rightward ? child.x : child.x + child.w
  const offset = ((lane % 24) - 12) * 6
  let midX = Math.round((sx + ex) / 2 + offset)
  if (rightward && (midX <= sx + 12 || midX >= ex - 12)) midX = Math.round(Math.max(sx, ex) + 30 + (lane % 24) * 6)
  if (!rightward && (midX >= sx - 12 || midX <= ex + 12)) midX = Math.round(Math.min(sx, ex) - 30 - (lane % 24) * 6)
  // Never left of the picture: a lane that would leave the left edge goes round on the right of both tables instead.
  if (midX < 16) midX = Math.round(Math.max(parent.x + parent.w, child.x + child.w) + 30 + (lane % 24) * 6)
  const sxFix = midX > Math.max(parent.x + parent.w, child.x + child.w) ? parent.x + parent.w : sx
  const exFix = midX > Math.max(parent.x + parent.w, child.x + child.w) ? child.x + child.w : ex
  return [{ x: Math.round(sxFix), y: Math.round(py) }, { x: midX, y: Math.round(py) }, { x: midX, y: Math.round(cy) }, { x: Math.round(exFix), y: Math.round(cy) }]
}

/** Middle of a column row in a drawn table, or null when the column is not shown. */
function rowY(table, index) {
  return index < 0 ? null : table.y + HEADER_H + index * ROW_H + ROW_H / 2
}

/** Moves the end segments of a square route to the given rows (start = parent PK, end = child FK); keeps every segment square. */
function attachToRows(points, startY, endY) {
  const n = points.length
  if (n === 2 && points[0].y === points[1].y) {
    const midX = Math.round((points[0].x + points[1].x) / 2)
    const a = { ...points[0], y: startY ?? points[0].y }
    const b = { ...points[1], y: endY ?? points[1].y }
    return a.y === b.y ? [a, b] : [a, { x: midX, y: a.y }, { x: midX, y: b.y }, b]
  }
  if (n >= 3) {
    if (startY != null && points[0].y === points[1].y && points[1].x === points[2].x) { points[0].y = startY; points[1].y = startY }
    if (endY != null && points[n - 1].y === points[n - 2].y && points[n - 2].x === points[n - 3].x) { points[n - 1].y = endY; points[n - 2].y = endY }
  }
  return points.map((q) => ({ x: Math.round(q.x), y: Math.round(q.y) }))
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
  const ortho = diagram.layout === "clusters" && diagram.groups ? clusterLayout(tables, relations, diagram.groups) : diagram.layout === "ortho" ? orthoLayoutBoxes(tables.map((t) => ({ id: t.id, w: t.w, h: t.h })), relations.map((r) => ({ parent: r.parent, child: r.child }))) : null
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
  let crossLane = 0
  relations.forEach((r, i) => {
    const relId = `${prefix}fk${i}`
    // Visual Paradigm stores a foreign key from the referenced (parent) table to the referencing (child) table.
    const parent = byId.get(r.parent)
    const child = byId.get(r.child)
    models += `\t\t<Model id="m_${relId}" modelType="DBForeignKey"><ModelProperties><ModelRefProperty name="from"><ModelRef id="${modelId(parent.id)}"/></ModelRefProperty><ModelRefProperty name="to"><ModelRef id="${modelId(child.id)}"/></ModelRefProperty><StringProperty name="fromMultiplicity" value="${escapeXml(r.parentMult ?? "1")}"/><StringProperty name="toMultiplicity" value="${escapeXml(r.childMult ?? "0..*")}"/></ModelProperties></Model>\n`
    const routed = ortho?.routes.get(i)
    let points = routed ? (routed.flipped ? [...routed.points].reverse() : routed.points) : ortho?.crossCluster ? elbowRoute(parent, child, r, crossLane++) : boxRoute(parent, child, tables, lanes)
    // A foreign key line leaves the parent at its primary key row and enters the child at the foreign key column's row, as a
    // hand-drawn ERD does. Only the first and the last horizontal segment move; the route stays square.
    if (routed) points = attachToRows(points.map((q) => ({ ...q })), rowY(parent, parent.columns.findIndex((c) => c.pk)), rowY(child, child.columns.findIndex((c) => r.column && c.name.toLowerCase() === r.column.toLowerCase())))
    bottom = Math.max(bottom, ...points.map((p) => p.y))
    connectors += connectorXml({
      id: `c_${relId}`,
      modelId: `m_${relId}`,
      shapeType: "DBForeignKey",
      from: shapeId(parent.id),
      to: shapeId(child.id),
      points,
      // Crow's foot and bar are cut to the connector's bounding box; a horizontal line has a 1-pixel box (see SKILL.md "Arrow format").
      pad: 10,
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
