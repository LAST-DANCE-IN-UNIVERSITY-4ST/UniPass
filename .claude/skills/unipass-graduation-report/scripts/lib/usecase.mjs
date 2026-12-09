import { COLOR_WHITE, DIAGRAM_BACKGROUND_WHITE, LABEL_H, STRAIGHT_CONNECTOR, center, connectorXml, escapeXml, fail, fillXml, namedModel, round, textWidth, uniqueIds } from "./xml.mjs"
import { canOrthogonal, orthoLayout, translate } from "./ucroute.mjs"

const ACTOR_W = 30
const ACTOR_H = 60
const UC_H = 50
const UC_MIN_W = 150
const UC_MAX_W = 300
const EP_TITLE_H = 28
const EP_LINE_H = 20
const ROW_GAP = 45
const COL_GAP = 170
const SYS_PAD_X = 40
const SYS_PAD_TOP = 50
const SYS_PAD_BOTTOM = 40
const ACTOR_GAP = 110
const PARENT_GAP = 120
const ACTOR_MIN_SPACING = 100
const LABEL_W = 90
const NOTE_MAX_W = 240
const NOTE_LINE_H = 16
const NOTE_GAP = 30

const CONNECTOR_PROPS =
  '<DiagramElementProperties><IntegerProperty name="connectorStyle" value="1"/><BooleanProperty name="requestRebuild" value="false"/><BooleanProperty name="requestResetCaption" value="true"/><BooleanProperty name="requestResetCaptionSize" value="true"/><BooleanProperty name="useFromShapeCenter" value="false"/><BooleanProperty name="useToShapeCenter" value="false"/><IntegerProperty name="showConnectorName" value="0"/><BooleanProperty name="showStereotypes" value="true"/></DiagramElementProperties><ElementFont color="Cr:0,0,0,255" name="Dialog" size="11" style="0"/>'

/** Same, but the label stays where the orthogonal router put it (ucroute.mjs) instead of being reset by Visual Paradigm. */
const ORTHO_CONNECTOR_PROPS = CONNECTOR_PROPS.replace('name="requestResetCaption" value="true"', 'name="requestResetCaption" value="false"')

export const USE_CASE_STEREOTYPES =
  '\t\t<Model id="st_include" modelType="Stereotype" name="include"><ModelProperties><StringProperty name="name" value="include"/><StringProperty name="baseType" value="Include"/></ModelProperties></Model>\n' +
  '\t\t<Model id="st_extend" modelType="Stereotype" name="extend"><ModelProperties><StringProperty name="name" value="extend"/><StringProperty name="baseType" value="Extend"/></ModelProperties></Model>\n'

function validate(diagram, where) {
  uniqueIds(where, [...(diagram.actors ?? []), ...(diagram.useCases ?? []), ...(diagram.notes ?? [])])
  const actorIds = new Set((diagram.actors ?? []).map((a) => a.id))
  const useCases = new Map((diagram.useCases ?? []).map((u) => [u.id, u]))
  if (useCases.size === 0) fail(`${where}: at least one use case is required`)
  for (const link of diagram.links ?? []) {
    const label = `${where}: link ${link.type} ${link.from} -> ${link.to}`
    if (link.type === "association") {
      if (!actorIds.has(link.from) || !useCases.has(link.to)) fail(`${label}: association goes from an actor to a use case`)
    } else if (link.type === "generalization") {
      const bothActors = actorIds.has(link.from) && actorIds.has(link.to)
      const bothUseCases = useCases.has(link.from) && useCases.has(link.to)
      if (!bothActors && !bothUseCases) fail(`${label}: generalization goes from a child actor to its parent actor, or from a child use case to its parent use case`)
    } else if (link.type === "include" || link.type === "extend") {
      if (!useCases.has(link.from) || !useCases.has(link.to)) fail(`${label}: ${link.type} joins two use cases`)
      if (link.point) {
        if (link.type !== "extend") fail(`${label}: only extend takes an extension point`)
        if (!(useCases.get(link.to).extensionPoints ?? []).includes(link.point)) fail(`${label}: base use case "${link.to}" has no extension point "${link.point}"`)
      }
    } else {
      fail(`${label}: type must be association, generalization, include or extend`)
    }
  }
  // Visual Paradigm lists only the extension points that an extend link names.
  for (const uc of useCases.values()) {
    for (const point of uc.extensionPoints ?? []) {
      const used = (diagram.links ?? []).some((l) => l.type === "extend" && l.to === uc.id && l.point === point)
      if (!used) fail(`${where}: extension point "${point}" of "${uc.id}" needs an extend link with "point": "${point}"`)
    }
  }
  for (const note of diagram.notes ?? []) if (!note.text) fail(`${where}: note "${note.id}" needs text`)
}

/**
 * First column: a use case a left actor uses, so its line does not cross another ellipse.
 * Second column: a use case that is included, that extends another, or whose actors all
 * stand on the right. Keeps right-side lines off the first column.
 */
function columnOf(useCase, links, actorSide) {
  if (useCase.col === 0 || useCase.col === 1) return useCase.col
  const sides = links.filter((l) => l.type === "association" && l.to === useCase.id).map((l) => actorSide.get(l.from))
  if (sides.includes("left")) return 0
  const secondary = links.some(
    (l) => (l.type === "include" && l.to === useCase.id) || (l.type === "extend" && l.from === useCase.id) || (l.type === "generalization" && l.from === useCase.id),
  )
  const rightOnly = sides.length > 0 && sides.every((side) => side === "right")
  return secondary || rightOnly ? 1 : 0
}

/** Moves items down so that none overlaps the one above it. */
function spreadVertically(items, gap, minTop) {
  items.sort((a, b) => a.desiredY - b.desiredY)
  let cursor = minTop
  for (const item of items) {
    item.y = Math.max(item.desiredY, cursor)
    cursor = item.y + item.h + gap
  }
}

function useCaseSize(uc) {
  const points = uc.extensionPoints ?? []
  const widest = Math.max(textWidth(uc.name) * 1.25 + 30, ...points.map((p) => textWidth(p) * 1.3 + 50), points.length ? textWidth("extension points") * 1.4 + 50 : 0)
  return {
    w: round(Math.min(UC_MAX_W, Math.max(UC_MIN_W, widest))),
    h: points.length ? UC_H + EP_TITLE_H + points.length * EP_LINE_H : UC_H,
  }
}

function noteSize(text) {
  const w = round(Math.min(NOTE_MAX_W, textWidth(text) + 24))
  const lines = Math.ceil((textWidth(text) + 24) / w)
  return { w, h: lines * NOTE_LINE_H + 16 }
}

/**
 * Orthogonal layout (lib/ucroute.mjs): square lines, no crossings, nothing to move by hand.
 * Same result shape as layout(), plus `routes` (link index -> points and label position).
 */
function layoutOrtho(diagram) {
  const boundary = Boolean(diagram.system)
  const laid = orthoLayout(diagram, {
    actorW: ACTOR_W,
    actorH: ACTOR_H,
    actorLabelW: (a) => Math.max(ACTOR_W, textWidth(a.name)),
    ucSize: useCaseSize,
    boundary,
    sysPadX: SYS_PAD_X,
  })
  const actors = (diagram.actors ?? []).map((a) => ({ ...a, ...laid.nodes.get(a.id), side: "left" }))
  const useCases = (diagram.useCases ?? []).map((u) => ({ ...u, ...laid.nodes.get(u.id) }))
  // Actors keep clear of the top edge of the system box, use cases sit under its title.
  const top = Math.min(...useCases.map((u) => u.y - (boundary ? SYS_PAD_TOP : 0)), ...actors.map((a) => a.y - 10))
  translate(laid, 40, 40 - top)
  for (const a of actors) Object.assign(a, laid.nodes.get(a.id))
  for (const u of useCases) Object.assign(u, laid.nodes.get(u.id))
  const sysY = 40
  const ucColumns = laid.columns.filter((c) => c.hasUseCase)
  // Whole numbers only: Visual Paradigm reads a fractional x as 0.
  const sysX = round(Math.min(...ucColumns.map((c) => c.left)) - SYS_PAD_X)
  const sysW = round(Math.max(Math.max(...ucColumns.map((c) => c.right)) + SYS_PAD_X - sysX, diagram.system ? textWidth(diagram.system) + 2 * SYS_PAD_X : 0))
  const ucBottom = Math.max(...useCases.map((u) => u.y + u.h))
  const actorBottom = Math.max(0, ...actors.map((a) => a.y + a.h + LABEL_H + 40))
  const sysH = round(Math.max(ucBottom + SYS_PAD_BOTTOM, actorBottom) - sysY)
  assertArrowEnds(diagram, useCases, laid.routes)
  return { system: { x: sysX, y: sysY, w: sysW, h: sysH }, actors, useCases, notes: [], routes: laid.routes, crossings: laid.crossings }
}

/**
 * Self-check against UML before anything is drawn: the end of a line that carries an arrow must lie on the border of the
 * right use case. include: arrowhead at the included use case (the "to" end of the route); extend: arrowhead at the base;
 * generalization: triangle at the parent. The orthogonal router always runs a route from the left shape to the right shape, so a
 * wrong end here means the model and the picture disagree and the figure must not be drawn.
 */
function assertArrowEnds(diagram, useCases, routes) {
  const byId = new Map(useCases.map((u) => [u.id, u]))
  const onBorder = (u, p) => {
    const v = ((p.x - (u.x + u.w / 2)) / (u.w / 2)) ** 2 + ((p.y - (u.y + u.h / 2)) / (u.h / 2)) ** 2
    return v > 0.7 && v < 1.35
  }
  ;(diagram.links ?? []).forEach((link, i) => {
    const route = routes.get(i)
    if (!route || !["include", "extend", "generalization"].includes(link.type)) return
    const target = byId.get(link.to)
    const source = byId.get(link.from)
    if (!target || !source) return
    // arrow end: include at the included use case (last point); extend and generalization at the base / parent (first point)
    const end = link.type === "include" ? route.points.at(-1) : route.points[0]
    const start = link.type === "include" ? route.points[0] : route.points.at(-1)
    const arrowOwner = link.type === "include" ? target : target
    const tailOwner = source
    if (!onBorder(arrowOwner, end)) fail(`${link.type} ${link.from} -> ${link.to}: the arrow end is not on "${arrowOwner.name}"; the drawing would show the wrong direction`)
    if (!onBorder(tailOwner, start)) fail(`${link.type} ${link.from} -> ${link.to}: the line does not start on "${tailOwner.name}"`)
  })
}

/**
 * Tree layout for a detail use case diagram (`%% layout: tree`), the way it is drawn by hand: the actor on the left, the main
 * use case next to it, and every include or extend child one column to the right of its parent, each relationship a straight
 * line of its own with its own arrow head. A child's column is its depth from the use case the actor touches; siblings are
 * stacked and the parent sits level with the middle of its children.
 */
function layoutTree(diagram) {
  const links = diagram.links ?? []
  const useCases = (diagram.useCases ?? []).map((uc) => ({ ...uc, ...useCaseSize(uc) }))
  const byId = new Map(useCases.map((u) => [u.id, u]))
  const actors = (diagram.actors ?? []).map((a) => ({ ...a, w: ACTOR_W, h: ACTOR_H, side: "left" }))
  // include: base -> included is a child; extend: the extension (from) is a child of its base (to).
  const children = new Map(useCases.map((u) => [u.id, []]))
  for (const l of links) {
    if (l.type === "include" && byId.has(l.from) && byId.has(l.to)) children.get(l.from).push(l.to)
    if (l.type === "extend" && byId.has(l.from) && byId.has(l.to)) children.get(l.to).push(l.from)
  }
  const roots = [...new Set(links.filter((l) => l.type === "association" && byId.has(l.to)).map((l) => l.to))]
  for (const u of useCases) if (!roots.includes(u.id) && ![...children.values()].some((c) => c.includes(u.id))) roots.push(u.id)
  const depth = new Map()
  const order = []
  const visit = (id, d) => {
    if (depth.has(id)) return
    depth.set(id, d)
    order.push(id)
    for (const c of children.get(id)) visit(c, d + 1)
  }
  for (const r of roots) visit(r, 0)
  const maxDepth = Math.max(0, ...depth.values())
  const colW = Array.from({ length: maxDepth + 1 }, (_, d) => Math.max(0, ...useCases.filter((u) => depth.get(u.id) === d).map((u) => u.w)))
  const leftReach = actors.length ? Math.max(ACTOR_W, ...actors.map((a) => textWidth(a.name))) / 2 : 0
  const col0X = round(40 + (actors.length ? ACTOR_W + leftReach + ACTOR_GAP : 0))
  const colX = [col0X]
  for (let d = 1; d <= maxDepth; d++) colX.push(colX[d - 1] + colW[d - 1] + 110)
  const top = 60
  let nextY = top
  // Post-order: a leaf takes the next free row, a parent sits at the middle of its children.
  const place = (id) => {
    const u = byId.get(id)
    const kids = children.get(id).filter((c) => depth.get(c) === depth.get(id) + 1)
    let cy
    if (!kids.length) {
      cy = nextY + u.h / 2
      nextY += u.h + ROW_GAP
    } else {
      const centers = kids.map(place)
      cy = (Math.min(...centers) + Math.max(...centers)) / 2
      if (cy - u.h / 2 < top) cy = top + u.h / 2
    }
    const d = depth.get(id)
    u.x = round(colX[d] + (colW[d] - u.w) / 2)
    u.y = round(cy - u.h / 2)
    return cy
  }
  for (const r of roots) place(r)
  // Actors stand one above the other, ACTOR_STEP apart, centred on the use cases they touch, so two names never overlap.
  const ACTOR_STEP = ACTOR_H + LABEL_H + 50
  const partnerMid = actors.map((actor) => {
    const partners = links.filter((l) => l.type === "association" && l.from === actor.id).map((l) => byId.get(l.to)).filter(Boolean)
    return partners.length ? partners.reduce((sum, p) => sum + p.y + p.h / 2, 0) / partners.length : top
  })
  const mid = partnerMid.length ? partnerMid.reduce((a, b) => a + b, 0) / partnerMid.length : top
  for (const [i, actor] of actors.entries()) {
    actor.x = round(col0X - ACTOR_GAP - ACTOR_W)
    actor.y = round(Math.max(top - 10, mid - ((actors.length - 1) * ACTOR_STEP) / 2 + i * ACTOR_STEP - ACTOR_H / 2))
  }
  const ucBottom = Math.max(...useCases.map((u) => u.y + u.h))
  const ucRight = Math.max(...useCases.map((u) => u.x + u.w))
  const actorBottom = Math.max(0, ...actors.map((a) => a.y + a.h + LABEL_H + 40))
  const sysX = col0X - SYS_PAD_X
  return { system: { x: sysX, y: 40, w: round(ucRight + SYS_PAD_X - sysX), h: round(Math.max(ucBottom + SYS_PAD_BOTTOM, actorBottom) - 40) }, actors, useCases, notes: [] }
}

function layout(diagram) {
  if (diagram.layout === "tree") return layoutTree(diagram)
  if (diagram.layout !== "legacy" && canOrthogonal(diagram)) return layoutOrtho(diagram)
  const links = diagram.links ?? []
  const useCases = (diagram.useCases ?? []).map((uc) => ({ ...uc, ...useCaseSize(uc) }))
  const actors = (diagram.actors ?? []).map((a) => ({ ...a, w: ACTOR_W, h: ACTOR_H, side: a.side === "right" ? "right" : "left" }))
  const actorSide = new Map(actors.map((a) => [a.id, a.side]))
  // A parent actor (target of a generalization) stands one column further out than its children.
  const parentIds = new Set(links.filter((l) => l.type === "generalization").map((l) => l.to))
  for (const actor of actors) actor.outer = parentIds.has(actor.id)
  const labelOf = (actor) => Math.max(ACTOR_W, textWidth(actor.name))
  const leftInner = actors.filter((a) => a.side === "left" && !a.outer)
  const leftOuter = actors.filter((a) => a.side === "left" && a.outer)
  const hasLeft = leftInner.length + leftOuter.length > 0
  const leftReach = hasLeft ? Math.max(0, ...leftInner.map(labelOf)) / 2 + ACTOR_GAP + (leftOuter.length ? PARENT_GAP + Math.max(0, ...leftOuter.map(labelOf)) / 2 : 0) : 0
  const sysX = hasLeft ? round(40 + ACTOR_W + leftReach) : 40

  const notes = (diagram.notes ?? []).map((n) => ({ ...n, ...noteSize(n.text) }))
  const noteBand = notes.length ? Math.max(...notes.map((n) => n.h)) + NOTE_GAP : 0
  const sysY = 40 + noteBand

  const columns = [[], []]
  for (const uc of useCases) columns[columnOf(uc, links, actorSide)].push(uc)
  const col0W = Math.max(0, ...columns[0].map((u) => u.w))
  const col1W = Math.max(0, ...columns[1].map((u) => u.w))
  const col0X = sysX + SYS_PAD_X
  const col1X = col0X + (col0W ? col0W + COL_GAP : 0)
  const top = sysY + SYS_PAD_TOP

  let rowY = top
  for (const uc of columns[0]) {
    uc.x = col0X + round((col0W - uc.w) / 2)
    uc.y = rowY
    rowY += uc.h + ROW_GAP
  }
  const byId = new Map(useCases.map((u) => [u.id, u]))
  let fallbackY = top
  const col1Items = columns[1].map((uc) => {
    const partners = links
      .filter((l) => l.type !== "association" && (l.from === uc.id || l.to === uc.id))
      .map((l) => byId.get(l.from === uc.id ? l.to : l.from))
      .filter((p) => p && columns[0].includes(p))
    let desiredY = partners.length ? partners.reduce((sum, p) => sum + p.y + p.h / 2, 0) / partners.length - uc.h / 2 : fallbackY
    // A use case exactly level with its parent makes Visual Paradigm draw the generalization line in the wrong place, so a child starts a little lower.
    const childOfUseCase = links.some((l) => l.type === "generalization" && l.from === uc.id)
    if (childOfUseCase && partners.length) desiredY += 40
    fallbackY += uc.h + ROW_GAP
    return { uc, desiredY, h: uc.h }
  })
  spreadVertically(col1Items, ROW_GAP, top)
  for (const item of col1Items) {
    item.uc.x = col1X + round((col1W - item.uc.w) / 2)
    item.uc.y = round(item.y)
  }

  const ucBottom = Math.max(top, ...useCases.map((u) => u.y + u.h))
  const ucRight = Math.max(col0X + col0W, columns[1].length ? col1X + col1W : 0)
  const sysW = round(Math.max(ucRight + SYS_PAD_X - sysX, diagram.system ? textWidth(diagram.system) + 2 * SYS_PAD_X : 0))

  for (const side of ["left", "right"]) {
    const inner = actors.filter((a) => a.side === side && !a.outer)
    const items = inner.map((actor, i) => {
      const partners = links.filter((l) => l.type === "association" && l.from === actor.id).map((l) => byId.get(l.to))
      const desiredY = partners.length
        ? partners.reduce((sum, p) => sum + p.y + p.h / 2, 0) / partners.length - ACTOR_H / 2
        : top + i * ACTOR_MIN_SPACING
      return { actor, desiredY, h: ACTOR_MIN_SPACING - ACTOR_GAP / 2 }
    })
    spreadVertically(items, ACTOR_GAP / 2, sysY + 10)
    for (const item of items) {
      item.actor.y = round(item.y)
      item.actor.x = side === "left" ? sysX - ACTOR_GAP - ACTOR_W : sysX + sysW + ACTOR_GAP
    }
    const outer = actors.filter((a) => a.side === side && a.outer)
    const outerItems = outer.map((actor, i) => {
      const children = links.filter((l) => l.type === "generalization" && l.to === actor.id).map((l) => actors.find((a) => a.id === l.from))
      const placed = children.filter((c) => c.y !== undefined)
      const desiredY = placed.length ? placed.reduce((sum, c) => sum + c.y, 0) / placed.length : top + i * ACTOR_MIN_SPACING
      return { actor, desiredY, h: ACTOR_MIN_SPACING - ACTOR_GAP / 2 }
    })
    spreadVertically(outerItems, ACTOR_GAP / 2, sysY + 10)
    for (const item of outerItems) {
      item.actor.y = round(item.y)
      item.actor.x = side === "left" ? sysX - ACTOR_GAP - ACTOR_W - PARENT_GAP - ACTOR_W : sysX + sysW + ACTOR_GAP + ACTOR_W + PARENT_GAP
    }
  }

  let noteX = sysX
  for (const note of notes) {
    note.x = noteX
    note.y = 40
    noteX += note.w + NOTE_GAP
  }

  // Community Edition stamps its watermark in the bottom-right corner, under the lowest actor label.
  const actorBottom = Math.max(0, ...actors.map((a) => a.y + a.h + LABEL_H + 40))
  const sysH = round(Math.max(ucBottom + SYS_PAD_BOTTOM, actorBottom) - sysY)
  return { system: { x: sysX, y: sysY, w: sysW, h: sysH }, actors, useCases, notes }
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

function routeCaption(c) {
  return `<Caption side="None" visible="true" x="${c.x}" y="${c.y}" width="${c.w}" height="${c.h}"/>`
}

function shapeXml(node, shapeType, inner, indent) {
  return `${indent}<Shape id="s_${node.key}" model="${node.modelId}" shapeType="${shapeType}" x="${node.x}" y="${node.y}" width="${node.w}" height="${node.h}">${inner}</Shape>\n`
}

function useCaseModelXml(uc, indent) {
  const points = (uc.extensionPoints ?? []).map((p, i) => namedModel(`${uc.modelId}_ep${i}`, "ExtensionPoint", p, `${indent}\t\t`)).join("")
  return namedModel(uc.modelId, "UseCase", uc.name, indent, points)
}

function useCaseShapeXml(uc, indent) {
  const showPoints = uc.extensionPoints?.length
    ? '<DiagramElementProperties><BooleanProperty name="showExtensionPoint" value="true"/></DiagramElementProperties>'
    : ""
  return shapeXml(uc, "UseCase", `${showPoints}<Caption side="Center" visible="true" x="0" y="0" width="${uc.w}" height="${uc.h}"/>`, indent)
}

export function buildUseCaseDiagram(diagram, prefix, shared) {
  const where = `use case diagram "${diagram.id}"`
  validate(diagram, where)
  const boundary = Boolean(diagram.system)
  const placed = layout(diagram)
  const key = (id) => `${prefix}${id}`
  for (const actor of placed.actors) {
    actor.key = key(actor.id)
    actor.modelId = `m_actor_${actor.id}`
    shared.add(actor.modelId, actor.name, () => namedModel(actor.modelId, "Actor", actor.name, "\t\t"))
  }
  for (const uc of placed.useCases) {
    uc.key = key(uc.id)
    // Every use case of a detail diagram lives in a package of its own diagram, so the same name in two diagrams never becomes "Name2".
    uc.shared = false
    uc.modelId = `m_${uc.key}`
  }
  const actorById = new Map(placed.actors.map((a) => [a.id, a]))
  const ucById = new Map(placed.useCases.map((u) => [u.id, u]))
  const sysKey = `${prefix}system`

  let models = boundary
    ? namedModel(`m_${sysKey}`, "System", diagram.system, "\t\t", placed.useCases.map((u) => useCaseModelXml(u, "\t\t\t\t")).join(""))
    : namedModel(`m_${prefix}package`, "Package", diagram.name, "\t\t", placed.useCases.map((u) => useCaseModelXml(u, "\t\t\t\t")).join(""))
  let connectors = ""
  ;(diagram.links ?? []).forEach((link, i) => {
    const relId = `${prefix}rel${i}`
    if (link.type === "association") {
      const actor = actorById.get(link.from)
      const uc = ucById.get(link.to)
      const start = actorEdge(actor, center(uc))
      const end = ellipseEdge(uc, start)
      const route = placed.routes?.get(i)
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
        points: route ? route.points : [start, end],
        props: route ? ORTHO_CONNECTOR_PROPS : CONNECTOR_PROPS,
      })
      return
    }
    if (link.type === "generalization") {
      // Visual Paradigm stores a generalization from the parent to the child and draws the triangle at "from".
      const useCaseLink = ucById.has(link.from)
      const child = useCaseLink ? ucById.get(link.from) : actorById.get(link.from)
      const parent = useCaseLink ? ucById.get(link.to) : actorById.get(link.to)
      const edge = useCaseLink ? ellipseEdge : actorEdge
      models += `\t\t<Model id="m_${relId}" modelType="Generalization"><ModelProperties><ModelRefProperty name="from"><ModelRef id="${parent.modelId}"/></ModelRefProperty><ModelRefProperty name="to"><ModelRef id="${child.modelId}"/></ModelRefProperty></ModelProperties></Model>\n`
      connectors += connectorXml({
        id: `c_${relId}`,
        modelId: `m_${relId}`,
        shapeType: "Generalization",
        from: `s_${parent.key}`,
        to: `s_${child.key}`,
        points: placed.routes?.get(i) ? (useCaseLink ? placed.routes.get(i).points : [...placed.routes.get(i).points].reverse()) : [edge(parent, center(child)), edge(child, center(parent))],
        props: placed.routes?.get(i) ? ORTHO_CONNECTOR_PROPS : STRAIGHT_CONNECTOR,
        pad: placed.routes?.get(i) ? 10 : 0,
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
    const pointRef = link.point
      ? `<ModelRefProperty name="extensionPoint"><ModelRef id="${from.modelId}_ep${from.extensionPoints.indexOf(link.point)}"/></ModelRefProperty>`
      : ""
    models += `\t\t<Model id="m_${relId}" modelType="${modelType}">
\t\t\t<ModelProperties>
\t\t\t\t<ModelRefsProperty name="stereotypes"><ModelRef id="${isInclude ? "st_include" : "st_extend"}"/></ModelRefsProperty>
\t\t\t\t<ModelRefProperty name="from"><ModelRef id="${from.modelId}"/></ModelRefProperty>
\t\t\t\t<ModelRefProperty name="to"><ModelRef id="${to.modelId}"/></ModelRefProperty>${pointRef}
\t\t\t</ModelProperties>
\t\t</Model>\n`
    connectors += connectorXml({
      id: `c_${relId}`,
      modelId: `m_${relId}`,
      shapeType: modelType,
      from: `s_${from.key}`,
      to: `s_${to.key}`,
      points: placed.routes?.get(i) ? placed.routes.get(i).points : [start, end],
      caption: placed.routes?.get(i) ? routeCaption(placed.routes.get(i).caption) : linkCaption(start, end),
      props: placed.routes?.get(i) ? ORTHO_CONNECTOR_PROPS : CONNECTOR_PROPS,
      // Room around the line so the open arrow head is not clipped to a thin bounding box.
      pad: 10,
    })
  })

  const sys = placed.system
  // Full-bleed white NOTE under everything so the margin around actors is the same white
  // as the rest of the image (UML keeps actors outside the System box).
  const canvasId = `${prefix}canvas`
  let canvasRight = boundary ? sys.x + sys.w : Math.max(...placed.useCases.map((u) => u.x + u.w))
  let canvasBottom = boundary ? sys.y + sys.h : Math.max(...placed.useCases.map((u) => u.y + u.h)) + 40
  let canvasLeft = 0
  for (const actor of placed.actors) {
    const labelW = round(Math.max(40, textWidth(actor.name) + 10))
    const labelLeft = round(actor.x + ACTOR_W / 2 - labelW / 2)
    canvasLeft = Math.min(canvasLeft, actor.x, labelLeft)
    canvasRight = Math.max(canvasRight, actor.x + actor.w, labelLeft + labelW)
    canvasBottom = Math.max(canvasBottom, actor.y + actor.h + LABEL_H + 8)
  }
  for (const note of placed.notes) canvasRight = Math.max(canvasRight, note.x + note.w)
  const canvasX = round(Math.min(0, canvasLeft) - 16)
  const canvasW = round(canvasRight - canvasX + 24)
  const canvasH = round(canvasBottom + 36)
  models += namedModel(canvasId, "NOTE", "", "\t\t")
  let shapes = `\t\t\t\t<Shape id="s_${canvasId}" model="${canvasId}" shapeType="NOTE" x="${canvasX}" y="0" width="${canvasW}" height="${canvasH}"><Line cap="0" color="${COLOR_WHITE}" transparency="0" weight="1.0"><Stroke/></Line>${fillXml(COLOR_WHITE)}</Shape>\n`
  for (const note of placed.notes) {
    const noteId = `${prefix}note_${note.id}`
    models += `\t\t<Model id="${noteId}" modelType="NOTE" name="${escapeXml(note.text)}"><ModelProperties><StringProperty name="name" value="${escapeXml(note.text)}"/><HTMLProperty name="documentation" plainTextValue="${escapeXml(note.text)}" value="${escapeXml(note.text)}"/></ModelProperties></Model>\n`
    shapes += `\t\t\t\t<Shape id="s_${noteId}" model="${noteId}" shapeType="NOTE" x="${note.x}" y="${note.y}" width="${note.w}" height="${note.h}"><Caption side="Center" visible="true" x="0" y="0" width="${note.w}" height="${note.h}"/></Shape>\n`
  }
  for (const actor of placed.actors) {
    const labelW = round(Math.max(40, textWidth(actor.name) + 10))
    const caption = `<Caption side="South" visible="true" x="${round(actor.x + ACTOR_W / 2 - labelW / 2)}" y="${actor.y + ACTOR_H + 2}" width="${labelW}" height="${LABEL_H}"/>`
    shapes += shapeXml(actor, "Actor", caption, "\t\t\t\t")
  }
  if (boundary) {
    const ucShapes = placed.useCases.map((u) => useCaseShapeXml(u, "\t\t\t\t\t\t")).join("")
    shapes += `\t\t\t\t<Shape id="s_${sysKey}" model="m_${sysKey}" shapeType="System" x="${sys.x}" y="${sys.y}" width="${sys.w}" height="${sys.h}">
\t\t\t\t\t<DiagramElementProperties><IntegerProperty name="modelElementNameAlignment" value="1"/></DiagramElementProperties>
\t\t\t\t\t<Caption side="Center" visible="true" x="0" y="0" width="${sys.w}" height="${sys.h}"/>
\t\t\t\t\t<ChildShapes>\n${ucShapes}\t\t\t\t\t</ChildShapes>
\t\t\t\t</Shape>\n`
  } else {
    shapes += placed.useCases.map((u) => useCaseShapeXml(u, "\t\t\t\t")).join("")
  }

  const diagramXml = `\t\t<Diagram diagramType="UseCaseDiagram" id="${prefix}diagram" name="${escapeXml(diagram.name)}">
\t\t\t<DiagramProperties>${DIAGRAM_BACKGROUND_WHITE}<BooleanProperty name="showStereotypes" value="true"/><IntegerProperty name="showConnectorName" value="0"/><BooleanProperty name="showDiagramFrame" value="false"/></DiagramProperties>
\t\t\t<Shapes>\n${shapes}\t\t\t</Shapes>
\t\t\t<Connectors>\n${connectors}\t\t\t</Connectors>
\t\t</Diagram>\n`
  return { models, diagramXml }
}
