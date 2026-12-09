import { orthoLayoutBoxes } from "./ucroute.mjs"
import { DIAGRAM_BACKGROUND_WHITE, STRAIGHT_CONNECTOR, boxRoute, captionXml, connectorXml, escapeXml, fail, round, textWidth, uniqueIds, watermarkSpacer, cornerSpacers, rectEdge, whiteCanvas } from "./xml.mjs"

/** Diamond at the whole ("from") end. Values from com.vp.plugin.model.IAssociationEnd. */
const AGGREGATION_KIND = { association: null, aggregation: "Aggregation", composition: "Composited" }
const RELATION_TYPES = new Set([...Object.keys(AGGREGATION_KIND), "generalization"])

/** Same connector, but Visual Paradigm keeps the route given (no rebuild). */
const ORTHO_ASSOCIATION_PROPS =
  '<DiagramElementProperties><IntegerProperty name="connectorStyle" value="1"/><BooleanProperty name="requestRebuild" value="false"/><BooleanProperty name="requestResetCaption" value="false"/><BooleanProperty name="requestResetCaptionSize" value="true"/><BooleanProperty name="showStereotypes" value="true"/></DiagramElementProperties>'

const ROW_H = 18
const NAME_H = 26
const COMPARTMENT_PAD = 8
const MIN_W = 120
const H_GAP = 110
const V_GAP = 90
const PER_ROW = 4
const VISIBILITY = { "+": "public", "-": "private", "#": "protected", "~": "package" }

function splitVisibility(text, fallback) {
  const mark = text.trim()[0]
  return VISIBILITY[mark] ? { visibility: VISIBILITY[mark], mark, rest: text.trim().slice(1).trim() } : { visibility: fallback, mark: fallback === "public" ? "+" : "-", rest: text.trim() }
}

/** "-rideId: UUID" */
export function parseAttribute(text) {
  const { visibility, mark, rest } = splitVisibility(text, "private")
  const [name, type = ""] = rest.split(":").map((s) => s.trim())
  if (!name) fail(`attribute "${text}" needs a name`)
  return { visibility, name, type, display: `${mark}${name}${type ? ` : ${type}` : ""}` }
}

/** "+holdFare(amount: long, rideId: UUID): void" */
export function parseOperation(text) {
  const { visibility, mark, rest } = splitVisibility(text, "public")
  const match = rest.match(/^([^(]+)\(([^)]*)\)\s*(?::\s*(.+))?$/)
  if (!match) fail(`operation "${text}" must look like name(param: Type): Return`)
  const params = match[2]
    .split(",")
    .map((p) => p.trim())
    .filter(Boolean)
    .map((p) => {
      const [name, type = ""] = p.split(":").map((s) => s.trim())
      return { name, type }
    })
  const returnType = (match[3] ?? "").trim()
  const paramText = params.map((p) => (p.type ? `${p.name} : ${p.type}` : p.name)).join(", ")
  return { visibility, name: match[1].trim(), params, returnType, display: `${mark}${match[1].trim()}(${paramText})${returnType ? ` : ${returnType}` : ""}` }
}

function typeXml(name, type) {
  return type ? `<TextModelProperty name="${name}"><StringValue value="${escapeXml(type)}"/></TextModelProperty>` : ""
}

function classModelXml(cls) {
  const id = `m_class_${cls.id}`
  const attrs = cls.attributes.map(
    (a, i) =>
      `\t\t\t\t<Model id="${id}_a${i}" modelType="Attribute" name="${escapeXml(a.name)}"><ModelProperties><StringProperty name="name" value="${escapeXml(a.name)}"/>${typeXml("type", a.type)}<StringProperty name="visibility" value="${a.visibility}"/></ModelProperties></Model>\n`,
  )
  const ops = cls.operations.map((o, i) => {
    const params = o.params
      .map(
        (p, j) =>
          `\t\t\t\t\t\t<Model id="${id}_o${i}_p${j}" modelType="Parameter" name="${escapeXml(p.name)}"><ModelProperties><StringProperty name="name" value="${escapeXml(p.name)}"/>${typeXml("type", p.type)}</ModelProperties></Model>\n`,
      )
      .join("")
    const children = params ? `\n\t\t\t\t\t<ChildModels>\n${params}\t\t\t\t\t</ChildModels>\n\t\t\t\t` : ""
    return `\t\t\t\t<Model id="${id}_o${i}" modelType="Operation" name="${escapeXml(o.name)}"><ModelProperties><StringProperty name="name" value="${escapeXml(o.name)}"/>${typeXml("returnType", o.returnType)}<StringProperty name="visibility" value="${o.visibility}"/></ModelProperties>${children}</Model>\n`
  })
  const stereotype = cls.stereotype ? `<StringProperty name="stereotype" value="${escapeXml(cls.stereotype)}"/>` : ""
  const children = [...attrs, ...ops].join("")
  return `\t\t<Model id="${id}" modelType="Class" name="${escapeXml(cls.name)}">\n\t\t\t<ModelProperties><StringProperty name="name" value="${escapeXml(cls.name)}"/>${stereotype}</ModelProperties>\n${children ? `\t\t\t<ChildModels>\n${children}\t\t\t</ChildModels>\n` : ""}\t\t</Model>\n`
}

function size(cls) {
  const lines = [...cls.attributes, ...cls.operations].map((m) => textWidth(m.display) + 30)
  const w = round(Math.max(MIN_W, textWidth(cls.name) * 1.15 + 30, ...lines))
  const attrH = cls.attributes.length ? cls.attributes.length * ROW_H + COMPARTMENT_PAD : COMPARTMENT_PAD * 2
  const opH = cls.operations.length ? cls.operations.length * ROW_H + COMPARTMENT_PAD : COMPARTMENT_PAD * 2
  return { w, h: NAME_H + attrH + opH }
}

/** Explicit placement: every class carries "row" and "col" (0-based); columns and rows are sized by their widest and tallest box. */
function gridLayout(classes) {
  const colW = new Map()
  const rowH = new Map()
  for (const c of classes) {
    colW.set(c.col, Math.max(colW.get(c.col) ?? 0, c.w))
    rowH.set(c.row, Math.max(rowH.get(c.row) ?? 0, c.h))
  }
  const offset = (sizes, gap, index) => {
    let at = 40
    for (const k of [...sizes.keys()].sort((a, b) => a - b)) {
      if (k >= index) break
      at += sizes.get(k) + gap
    }
    return at
  }
  for (const c of classes) {
    c.x = offset(colW, H_GAP, c.col) + round((colW.get(c.col) - c.w) / 2)
    c.y = offset(rowH, V_GAP, c.row)
  }
}

/** Parents sit one row above their children; each row wraps after PER_ROW boxes. */
function layout(classes, relations) {
  if (classes.every((c) => Number.isInteger(c.row) && Number.isInteger(c.col))) return gridLayout(classes)
  const parentsOf = new Map(classes.map((c) => [c.id, []]))
  for (const r of relations) if (r.type === "generalization") parentsOf.get(r.from).push(r.to)
  const level = new Map()
  const levelOf = (id, seen = new Set()) => {
    if (level.has(id)) return level.get(id)
    if (seen.has(id)) fail(`generalization cycle at "${id}"`)
    seen.add(id)
    const value = Math.max(-1, ...parentsOf.get(id).map((p) => levelOf(p, seen))) + 1
    level.set(id, value)
    return value
  }
  const rows = []
  for (const cls of classes) {
    const lvl = levelOf(cls.id)
    while (rows.length <= lvl) rows.push([])
    rows[lvl].push(cls)
  }
  const wrapped = rows.flatMap((row) => {
    const chunks = []
    for (let i = 0; i < row.length; i += PER_ROW) chunks.push(row.slice(i, i + PER_ROW))
    return chunks
  })
  const rowWidths = wrapped.map((row) => row.reduce((sum, c) => sum + c.w, 0) + H_GAP * (row.length - 1))
  const maxW = Math.max(...rowWidths)
  let y = 40
  wrapped.forEach((row, r) => {
    let x = 40 + round((maxW - rowWidths[r]) / 2)
    for (const cls of row) {
      cls.x = x
      cls.y = y
      x += cls.w + H_GAP
    }
    y += Math.max(...row.map((c) => c.h)) + V_GAP
  })
}

export function buildClassDiagram(diagram, prefix, shared) {
  const where = `class diagram "${diagram.id}"`
  const classes = (diagram.classes ?? []).map((c) => {
    if (!c.name) fail(`${where}: class "${c.id}" needs a name`)
    const parsed = {
      id: c.id,
      name: c.name,
      stereotype: c.stereotype,
      row: c.row,
      col: c.col,
      attributes: (c.attributes ?? []).map(parseAttribute),
      operations: (c.operations ?? []).map(parseOperation),
    }
    return { ...parsed, ...size(parsed) }
  })
  if (classes.length === 0) fail(`${where}: classes are required`)
  const ids = uniqueIds(where, classes)
  const relations = diagram.relations ?? []
  for (const r of relations) {
    if (!ids.has(r.from) || !ids.has(r.to)) fail(`${where}: relation ${r.from} -> ${r.to} uses an unknown class`)
    if (r.via && (!ids.has(r.via) || (r.type ?? "association") !== "association")) fail(`${where}: relation ${r.from} -> ${r.to}: "via" must name a class and the relation must be an association`)
    if (!RELATION_TYPES.has(r.type ?? "association")) fail(`${where}: relation type must be one of ${[...RELATION_TYPES].join(", ")}`)
  }
  for (const cls of classes) {
    shared.add(`m_class_${cls.id}`, JSON.stringify(diagram.classes.find((c) => c.id === cls.id)), () => classModelXml(cls))
  }
  // layout "ortho": the layered router (ucroute.mjs) puts the referenced class left of the referencing one and draws square lines
  const ortho = diagram.layout === "ortho" ? orthoLayoutBoxes(classes.map((c) => ({ id: c.id, w: c.w, h: c.h })), relations.map((r) => ({ parent: r.to, child: r.from }))) : null
  if (ortho) for (const c of classes) Object.assign(c, ortho.nodes.get(c.id))
  else layout(classes, relations)
  const byId = new Map(classes.map((c) => [c.id, c]))
  const modelId = (id) => `m_class_${id}`
  const shapeId = (id) => `s_${prefix}${id}`

  let models = ""
  let connectors = ""
  let bottom = Math.max(...classes.map((c) => c.y + c.h))
  const lanes = new Map()
  let relIndex = 0
  const route = (a, b) => {
    const routed = ortho?.routes.get(relIndex)
    // a route runs parent -> child (flipped: child -> parent); the association is drawn from the child (a) to the parent (b)
    const points = routed ? (routed.flipped ? routed.points : [...routed.points].reverse()) : boxRoute(a, b, classes, lanes)
    bottom = Math.max(bottom, ...points.map((p) => p.y))
    return points
  }
  relations.forEach((r, i) => {
    relIndex = i
    const relId = `${prefix}rel${i}`
    if (r.type === "generalization") {
      // Visual Paradigm stores a generalization from the superclass to the subclass and draws the triangle at "from".
      const parent = byId.get(r.to)
      const child = byId.get(r.from)
      models += `\t\t<Model id="m_${relId}" modelType="Generalization"><ModelProperties><ModelRefProperty name="from"><ModelRef id="${modelId(parent.id)}"/></ModelRefProperty><ModelRefProperty name="to"><ModelRef id="${modelId(child.id)}"/></ModelRefProperty></ModelProperties></Model>\n`
      connectors += connectorXml({
        id: `c_${relId}`,
        modelId: `m_${relId}`,
        shapeType: "Generalization",
        from: shapeId(parent.id),
        to: shapeId(child.id),
        points: route(parent, child),
        props: STRAIGHT_CONNECTOR,
      })
      return
    }
    const from = byId.get(r.from)
    const to = byId.get(r.to)
    const kind = AGGREGATION_KIND[r.type ?? "association"]
    const end = (suffix, cls, multiplicity, aggregation) =>
      `<Model id="m_${relId}_${suffix}" modelType="AssociationEnd" composite="true"><ModelProperties><ModelRefProperty name="EndModelElement"><ModelRef id="${modelId(cls.id)}"/></ModelRefProperty>${multiplicity ? `<StringProperty name="multiplicity" value="${escapeXml(multiplicity)}"/>` : ""}${aggregation ? `<StringProperty name="aggregationKind" value="${aggregation}"/>` : ""}</ModelProperties></Model>`
    const relName = ortho ? "" : r.name // ortho diagrams carry no association names: the key column is an attribute and is listed in the relation table
    const name = relName ? `<StringProperty name="name" value="${escapeXml(relName)}"/>` : ""
    models += `\t\t<Model id="m_${relId}" modelType="Association"${relName ? ` name="${escapeXml(relName)}"` : ""}><ModelProperties>${name}<ModelRefProperty name="endRelationshipFromMetaModelElement"><ModelRef id="${modelId(from.id)}"/></ModelRefProperty><ModelRefProperty name="endRelationshipToMetaModelElement"><ModelRef id="${modelId(to.id)}"/></ModelRefProperty></ModelProperties><FromEnd>${end("a", from, r.fromMult, kind)}</FromEnd><ToEnd>${end("b", to, r.toMult, null)}</ToEnd></Model>\n`
    const points = route(from, to)
    const start = points[0]
    const stop = points[points.length - 1]
    connectors += connectorXml({
      id: `c_${relId}`,
      modelId: `m_${relId}`,
      shapeType: "Association",
      from: shapeId(from.id),
      to: shapeId(to.id),
      points,
      caption: relName ? captionXml((start.x + stop.x) / 2 - textWidth(relName) / 2, (start.y + stop.y) / 2 - 20, textWidth(relName) + 10, 15) : "",
      props: ortho ? ORTHO_ASSOCIATION_PROPS : STRAIGHT_CONNECTOR,
    })
    if (r.via) {
      // Association class: the class hangs on the middle of the association by a dashed line (UML 2.5.1 §11.5.4).
      const holder = byId.get(r.via)
      const mid = { x: round((start.x + stop.x) / 2), y: round((start.y + stop.y) / 2) }
      models += `\t\t<Model id="m_${relId}_ac" modelType="AssociationClass"><ModelProperties><ModelRefProperty name="from"><ModelRef id="${modelId(holder.id)}"/></ModelRefProperty><ModelRefProperty name="to"><ModelRef id="m_${relId}"/></ModelRefProperty></ModelProperties></Model>\n`
      connectors += connectorXml({
        id: `c_${relId}_ac`,
        modelId: `m_${relId}_ac`,
        shapeType: "AssociationClass",
        from: shapeId(holder.id),
        to: `c_${relId}`,
        points: [rectEdge(holder, mid), mid],
        props: `<DiagramElementProperties><IntegerProperty name="connectorStyle" value="1"/></DiagramElementProperties>`,
      })
    }
  })

  const spacer = watermarkSpacer(prefix, Math.max(...classes.map((c) => c.x + c.w)), bottom)
  models += spacer.model
  const corners = ortho ? { model: "", shape: "" } : cornerSpacers(prefix, Math.max(...classes.map((c) => c.x + c.w)))
  models += corners.model
  const canvas = ortho ? whiteCanvas(prefix, Math.max(...classes.map((c) => c.x + c.w), ...[...(ortho.routes.values())].flatMap((r) => r.points.map((q) => q.x))), bottom) : null
  if (canvas) models += canvas.model
  const shapes =
    (canvas ? canvas.shape : "") +
    classes
      .map(
        (c) =>
          `\t\t\t\t<Shape id="${shapeId(c.id)}" model="${modelId(c.id)}" shapeType="Class" x="${c.x}" y="${c.y}" width="${c.w}" height="${c.h}">${captionXml(0, 0, c.w, 15, "FreeMove")}</Shape>\n`,
      )
      .join("") + spacer.shape + corners.shape
  const diagramXml = `\t\t<Diagram diagramType="ClassDiagram" id="${prefix}diagram" name="${escapeXml(diagram.name)}">
\t\t\t<DiagramProperties>${DIAGRAM_BACKGROUND_WHITE}<IntegerProperty name="showAttributesType" value="1"/><IntegerProperty name="showOperationsReturnType" value="1"/><IntegerProperty name="showOperationsParameters" value="1"/><BooleanProperty name="showDiagramFrame" value="false"/></DiagramProperties>
\t\t\t<Shapes>\n${shapes}\t\t\t</Shapes>
\t\t\t<Connectors>\n${connectors}\t\t\t</Connectors>
\t\t</Diagram>\n`
  return { models, diagramXml }
}
