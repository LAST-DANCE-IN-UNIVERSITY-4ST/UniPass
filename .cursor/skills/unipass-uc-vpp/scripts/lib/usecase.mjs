import { COLOR_FILL, COLOR_WHITE, DIAGRAM_BACKGROUND_WHITE, LABEL_H, center, connectorXml, escapeXml, fail, fillXml, namedModel, round, textWidth, uniqueIds } from "./xml.mjs"

const ACTOR_W = 30
const ACTOR_H = 60
const UC_H = 50
const UC_MIN_W = 150
const UC_MAX_W = 300
const ROW_GAP = 45
const COL_GAP = 170
const SYS_PAD_X = 40
const SYS_PAD_TOP = 50
const SYS_PAD_BOTTOM = 40
const ACTOR_GAP = 110
const ACTOR_MIN_SPACING = 100
const LABEL_W = 70

const CONNECTOR_PROPS =
  '<DiagramElementProperties><BooleanProperty name="requestRebuild" value="false"/><BooleanProperty name="requestResetCaption" value="true"/><BooleanProperty name="requestResetCaptionSize" value="true"/><BooleanProperty name="useFromShapeCenter" value="false"/><BooleanProperty name="useToShapeCenter" value="false"/><IntegerProperty name="showConnectorName" value="0"/><BooleanProperty name="showStereotypes" value="true"/></DiagramElementProperties><ElementFont color="Cr:0,0,0,255" name="Dialog" size="11" style="0"/>'

export const USE_CASE_STEREOTYPES =
  '\t\t<Model id="st_include" modelType="Stereotype" name="include"><ModelProperties><StringProperty name="name" value="include"/><StringProperty name="baseType" value="Include"/></ModelProperties></Model>\n' +
  '\t\t<Model id="st_extend" modelType="Stereotype" name="extend"><ModelProperties><StringProperty name="name" value="extend"/><StringProperty name="baseType" value="Extend"/></ModelProperties></Model>\n'

function validate(diagram, where) {
  if (!diagram.system) fail(`${where}: "system" (boundary name) is required`)
  uniqueIds(where, [...(diagram.actors ?? []), ...(diagram.useCases ?? [])])
  const actorIds = new Set((diagram.actors ?? []).map((a) => a.id))
  const ucIds = new Set((diagram.useCases ?? []).map((u) => u.id))
  for (const link of diagram.links ?? []) {
    const label = `${where}: link ${link.type} ${link.from} -> ${link.to}`
    if (link.type === "association") {
      if (!actorIds.has(link.from) || !ucIds.has(link.to)) fail(`${label}: association goes from an actor to a use case`)
    } else if (link.type === "include" || link.type === "extend") {
      if (!ucIds.has(link.from) || !ucIds.has(link.to)) fail(`${label}: ${link.type} joins two use cases`)
    } else {
      fail(`${label}: type must be association, include or extend`)
    }
  }
}

/**
 * Second column: a use case that is included, that extends another, or whose
 * actors all stand on the right. Keeps right-side lines off the first column.
 */
function columnOf(useCase, links, actorSide) {
  if (useCase.col === 0 || useCase.col === 1) return useCase.col
  const secondary = links.some(
    (l) => (l.type === "include" && l.to === useCase.id) || (l.type === "extend" && l.from === useCase.id),
  )
  const sides = links.filter((l) => l.type === "association" && l.to === useCase.id).map((l) => actorSide.get(l.from))
  const rightOnly = sides.length > 0 && sides.every((side) => side === "right")
  return secondary || rightOnly ? 1 : 0
}

function spreadVertically(items, minSpacing, minTop) {
  items.sort((a, b) => a.desiredY - b.desiredY)
  let cursor = minTop
  for (const item of items) {
    item.y = Math.max(item.desiredY, cursor)
    cursor = item.y + minSpacing
  }
}

function layout(diagram) {
  const links = diagram.links ?? []
  const useCases = (diagram.useCases ?? []).map((uc) => ({
    ...uc,
    w: round(Math.min(UC_MAX_W, Math.max(UC_MIN_W, textWidth(uc.name) * 1.25 + 30))),
    h: UC_H,
  }))
  const actors = (diagram.actors ?? []).map((a) => ({ ...a, w: ACTOR_W, h: ACTOR_H, side: a.side === "right" ? "right" : "left" }))
  const actorSide = new Map(actors.map((a) => [a.id, a.side]))
  const hasLeft = actors.some((a) => a.side === "left")
  const leftLabel = Math.max(0, ...actors.filter((a) => a.side === "left").map((a) => textWidth(a.name)))
  const sysX = hasLeft ? round(40 + Math.max(ACTOR_W, leftLabel) + ACTOR_GAP) : 40
  const sysY = 40

  const columns = [[], []]
  for (const uc of useCases) columns[columnOf(uc, links, actorSide)].push(uc)
  const col0W = Math.max(0, ...columns[0].map((u) => u.w))
  const col1W = Math.max(0, ...columns[1].map((u) => u.w))
  const col0X = sysX + SYS_PAD_X
  const col1X = col0X + (col0W ? col0W + COL_GAP : 0)
  const top = sysY + SYS_PAD_TOP

  columns[0].forEach((uc, i) => {
    uc.x = col0X + round((col0W - uc.w) / 2)
    uc.y = top + i * (UC_H + ROW_GAP)
  })
  const byId = new Map(useCases.map((u) => [u.id, u]))
  const col1Items = columns[1].map((uc, i) => {
    const partners = links
      .filter((l) => l.type !== "association" && (l.from === uc.id || l.to === uc.id))
      .map((l) => byId.get(l.from === uc.id ? l.to : l.from))
      .filter((p) => p && columns[0].includes(p))
    const desiredY = partners.length
      ? partners.reduce((sum, p) => sum + p.y, 0) / partners.length
      : top + i * (UC_H + ROW_GAP)
    return { uc, desiredY }
  })
  spreadVertically(col1Items, UC_H + ROW_GAP, top)
  for (const item of col1Items) {
    item.uc.x = col1X + round((col1W - item.uc.w) / 2)
    item.uc.y = round(item.y)
  }

  const ucBottom = Math.max(top, ...useCases.map((u) => u.y + u.h))
  const ucRight = Math.max(col0X + col0W, columns[1].length ? col1X + col1W : 0)
  const sysW = round(Math.max(ucRight + SYS_PAD_X - sysX, textWidth(diagram.system) + 2 * SYS_PAD_X))

  for (const side of ["left", "right"]) {
    const group = actors.filter((a) => a.side === side)
    const items = group.map((actor, i) => {
      const partners = links.filter((l) => l.type === "association" && l.from === actor.id).map((l) => byId.get(l.to))
      const desiredY = partners.length
        ? partners.reduce((sum, p) => sum + p.y + p.h / 2, 0) / partners.length - ACTOR_H / 2
        : top + i * ACTOR_MIN_SPACING
      return { actor, desiredY }
    })
    spreadVertically(items, ACTOR_MIN_SPACING, sysY + 10)
    for (const item of items) {
      item.actor.y = round(item.y)
      item.actor.x = side === "left" ? sysX - ACTOR_GAP - ACTOR_W : sysX + sysW + ACTOR_GAP
    }
  }

  // Community Edition stamps its watermark in the bottom-right corner, under the lowest actor label.
  const actorBottom = Math.max(0, ...actors.map((a) => a.y + a.h + LABEL_H + 40))
  const sysH = round(Math.max(ucBottom + SYS_PAD_BOTTOM, actorBottom) - sysY)
  return { system: { x: sysX, y: sysY, w: sysW, h: sysH }, actors, useCases }
}

/** Point on the use case ellipse in the direction of `toward`. */
function ellipseEdge(uc, toward) {
  const c = center(uc)
  const dx = toward.x - c.x
  const dy = toward.y - c.y
  if (dx === 0 && dy === 0) return c
  const t = 1 / Math.sqrt((dx / (uc.w / 2)) ** 2 + (dy / (uc.h / 2)) ** 2)
  return { x: round(c.x + dx * t), y: round(c.y + dy * t) }
}

function actorEdge(actor, toward) {
  const c = center(actor)
  return { x: round(toward.x >= c.x ? actor.x + actor.w : actor.x), y: round(c.y) }
}

function linkCaption(start, end) {
  const mx = (start.x + end.x) / 2
  const my = (start.y + end.y) / 2
  const horizontal = Math.abs(end.x - start.x) >= Math.abs(end.y - start.y)
  const cx = horizontal ? round(mx - LABEL_W / 2) : round(mx + 6)
  const cy = horizontal ? round(my - LABEL_H - 4) : round(my - LABEL_H / 2)
  return `<Caption side="None" visible="true" x="${cx}" y="${cy}" width="${LABEL_W}" height="${LABEL_H}"/>`
}

function shapeXml(node, shapeType, inner, indent) {
  return `${indent}<Shape id="s_${node.key}" model="${node.modelId}" shapeType="${shapeType}" x="${node.x}" y="${node.y}" width="${node.w}" height="${node.h}">${inner}</Shape>\n`
}

export function buildUseCaseDiagram(diagram, prefix, shared) {
  const where = `use case diagram "${diagram.id}"`
  validate(diagram, where)
  const placed = layout(diagram)
  const key = (id) => `${prefix}${id}`
  for (const actor of placed.actors) {
    actor.key = key(actor.id)
    actor.modelId = `m_actor_${actor.id}`
    shared.add(actor.modelId, actor.name, () => namedModel(actor.modelId, "Actor", actor.name, "\t\t"))
  }
  for (const uc of placed.useCases) {
    uc.key = key(uc.id)
    uc.modelId = `m_${uc.key}`
  }
  const actorById = new Map(placed.actors.map((a) => [a.id, a]))
  const ucById = new Map(placed.useCases.map((u) => [u.id, u]))
  const sysKey = `${prefix}system`

  const ucModels = placed.useCases.map((u) => namedModel(u.modelId, "UseCase", u.name, "\t\t\t\t")).join("")
  let models = namedModel(`m_${sysKey}`, "System", diagram.system, "\t\t", ucModels)
  let connectors = ""
  ;(diagram.links ?? []).forEach((link, i) => {
    const relId = `${prefix}rel${i}`
    if (link.type === "association") {
      const actor = actorById.get(link.from)
      const uc = ucById.get(link.to)
      const start = actorEdge(actor, center(uc))
      const end = ellipseEdge(uc, start)
      models += `\t\t<Model id="m_${relId}" modelType="Association">
\t\t\t<ModelProperties>
\t\t\t\t<ModelRefProperty name="endRelationshipFromMetaModelElement"><ModelRef id="${actor.modelId}"/></ModelRefProperty>
\t\t\t\t<ModelRefProperty name="endRelationshipToMetaModelElement"><ModelRef id="${uc.modelId}"/></ModelRefProperty>
\t\t\t</ModelProperties>
\t\t\t<FromEnd><Model id="m_${relId}_a" modelType="AssociationEnd" composite="true"><ModelProperties><ModelRefProperty name="EndModelElement"><ModelRef id="${actor.modelId}"/></ModelRefProperty></ModelProperties></Model></FromEnd>
\t\t\t<ToEnd><Model id="m_${relId}_b" modelType="AssociationEnd" composite="true"><ModelProperties><ModelRefProperty name="EndModelElement"><ModelRef id="${uc.modelId}"/></ModelRefProperty></ModelProperties></Model></ToEnd>
\t\t</Model>\n`
      connectors += connectorXml({
        id: `c_${relId}`,
        modelId: `m_${relId}`,
        shapeType: "Association",
        from: `s_${actor.key}`,
        to: `s_${uc.key}`,
        points: [start, end],
        props: CONNECTOR_PROPS,
      })
      return
    }
    // UML: include base -> included, extend extension -> base. Visual Paradigm stores
    // Extend as base -> extension and draws the arrow head at the "from" end.
    const isInclude = link.type === "include"
    const from = ucById.get(isInclude ? link.from : link.to)
    const to = ucById.get(isInclude ? link.to : link.from)
    const start = ellipseEdge(from, center(to))
    const end = ellipseEdge(to, center(from))
    const modelType = isInclude ? "Include" : "Extend"
    models += `\t\t<Model id="m_${relId}" modelType="${modelType}">
\t\t\t<ModelProperties>
\t\t\t\t<ModelRefsProperty name="stereotypes"><ModelRef id="${isInclude ? "st_include" : "st_extend"}"/></ModelRefsProperty>
\t\t\t\t<ModelRefProperty name="from"><ModelRef id="${from.modelId}"/></ModelRefProperty>
\t\t\t\t<ModelRefProperty name="to"><ModelRef id="${to.modelId}"/></ModelRefProperty>
\t\t\t</ModelProperties>
\t\t</Model>\n`
    connectors += connectorXml({
      id: `c_${relId}`,
      modelId: `m_${relId}`,
      shapeType: modelType,
      from: `s_${from.key}`,
      to: `s_${to.key}`,
      points: [start, end],
      caption: linkCaption(start, end),
      props: CONNECTOR_PROPS,
    })
  })

  const sys = placed.system
  // Full-bleed white NOTE under actors + System so the outer margin matches the UC area
  // (UML keeps actors outside System; only the paint must be the same white).
  const canvasId = `${prefix}canvas`
  let canvasRight = sys.x + sys.w
  let canvasBottom = sys.y + sys.h
  let canvasLeft = 0
  for (const actor of placed.actors) {
    const labelW = round(Math.max(40, textWidth(actor.name) + 10))
    const labelLeft = round(actor.x + ACTOR_W / 2 - labelW / 2)
    canvasLeft = Math.min(canvasLeft, actor.x, labelLeft)
    canvasRight = Math.max(canvasRight, actor.x + actor.w, labelLeft + labelW)
    canvasBottom = Math.max(canvasBottom, actor.y + actor.h + LABEL_H + 8)
  }
  const canvasX = round(Math.min(0, canvasLeft) - 16)
  const canvasY = 0
  const canvasW = round(canvasRight - canvasX + 24)
  const canvasH = round(canvasBottom + 36)
  models += namedModel(canvasId, "NOTE", "", "\t\t")
  let shapes = `\t\t\t\t<Shape id="s_${canvasId}" model="${canvasId}" shapeType="NOTE" x="${canvasX}" y="${canvasY}" width="${canvasW}" height="${canvasH}"><Line cap="0" color="${COLOR_WHITE}" transparency="0" weight="1.0"><Stroke/></Line>${fillXml(COLOR_WHITE)}</Shape>\n`
  for (const actor of placed.actors) {
    const labelW = round(Math.max(40, textWidth(actor.name) + 10))
    const caption = `<Caption side="South" visible="true" x="${round(actor.x + ACTOR_W / 2 - labelW / 2)}" y="${actor.y + ACTOR_H + 2}" width="${labelW}" height="${LABEL_H}"/>`
    shapes += shapeXml(actor, "Actor", caption, "\t\t\t\t")
  }
  const ucShapes = placed.useCases
    .map((u) =>
      shapeXml(u, "UseCase", `<Caption side="Center" visible="true" x="0" y="0" width="${u.w}" height="${u.h}"/>${fillXml(COLOR_FILL)}`, "\t\t\t\t\t\t"),
    )
    .join("")
  // System fill matches the canvas white so the boundary is a border, not a separate “card”.
  shapes += `\t\t\t\t<Shape id="s_${sysKey}" model="m_${sysKey}" shapeType="System" x="${sys.x}" y="${sys.y}" width="${sys.w}" height="${sys.h}">
\t\t\t\t\t<DiagramElementProperties><IntegerProperty name="modelElementNameAlignment" value="1"/></DiagramElementProperties>
\t\t\t\t\t<Caption side="Center" visible="true" x="0" y="0" width="${sys.w}" height="${sys.h}"/>${fillXml(COLOR_WHITE)}
\t\t\t\t\t<ChildShapes>\n${ucShapes}\t\t\t\t\t</ChildShapes>
\t\t\t\t</Shape>\n`

  // Actors sit outside the System rectangle. diagramBackground + canvas NOTE keep that
  // outer margin the same opaque white as the System interior.
  const diagramXml = `\t\t<Diagram diagramType="UseCaseDiagram" id="${prefix}diagram" name="${escapeXml(diagram.name)}">
\t\t\t<DiagramProperties>${DIAGRAM_BACKGROUND_WHITE}<BooleanProperty name="showStereotypes" value="true"/><IntegerProperty name="showConnectorName" value="0"/><BooleanProperty name="showDiagramFrame" value="false"/></DiagramProperties>
\t\t\t<Shapes>\n${shapes}\t\t\t</Shapes>
\t\t\t<Connectors>\n${connectors}\t\t\t</Connectors>
\t\t</Diagram>\n`
  return { models, diagramXml }
}
