import { DIAGRAM_BACKGROUND_WHITE, LABEL_H, captionXml, connectorXml, cornerSpacers, escapeXml, fail, fillXml, COLOR_WHITE, round, textWidth, watermarkSpacer } from "./xml.mjs"

/**
 * Layered component diagram (UML component diagram drawn as a layer view): every frame is a
 * Package, frames stack in rows from top to bottom, items inside a frame sit in one row.
 * Items: component (default), node, artifact, actor, note. Links are Dependencies (dashed, open
 * arrow at "to", the supplier). Recipe verified on Visual Paradigm CE 18.1 (20/11/2026), see reference.md.
 */
/** Kept as drawn: a rebuild snaps the ends to the actor figure and runs the line through its name. */
const DEPENDENCY_CONNECTOR = `<DiagramElementProperties><IntegerProperty name="connectorStyle" value="1"/></DiagramElementProperties>`
/** modelElementNameAlignment 0 puts the frame name top left (2 = top right; the default centres it). */
const TITLE_ALIGN = 0
/** Right end of a frame name drawn top left, so a line entering an item from above can pass beside it. */
const titleEnd = (frame) => frame.x + 10 + round(textWidth(frame.name) * 1.2)

export const ITEM_KINDS = new Set(["component", "node", "artifact", "actor", "note"])

const ITEM_GAP = 46
const FRAME_PAD_X = 26
const FRAME_TITLE_H = 40
const FRAME_PAD_B = 22
const FRAME_GAP = 44
const ROW_GAP = 86
const LINE_H = 15
const MIN_ITEM_W = 130
const ACTOR_W = 30
const ACTOR_H = 60
const NOTE_LINE_H = 16

const lines = (text) => String(text).split("\n")
const widest = (text) => Math.max(...lines(text).map((l) => textWidth(l)))
/** Visual Paradigm keeps the line breaks of a name; XML needs them as character references. */
const xmlName = (text) => escapeXml(text).replace(/\n/g, "&#10;")

function itemSize(item) {
  const n = lines(item.name).length
  if (item.kind === "actor") return { w: round(Math.max(70, widest(item.name) + 16)), h: ACTOR_H + LABEL_H + 6 }
  if (item.kind === "note") return { w: round(Math.min(260, widest(item.name) + 28)), h: n * NOTE_LINE_H + 18 }
  const w = round(Math.max(MIN_ITEM_W, widest(item.name) * 1.12 + 48))
  // Component and artifact print a <<component>> / <<artifact>> line above the name; a node draws a 3D top.
  if (item.kind === "node") return { w: w + 12, h: 30 + n * LINE_H + 16 }
  return { w, h: 30 + n * LINE_H + 8 }
}

function layout(frames) {
  const rows = new Map()
  for (const f of frames) {
    f.items.forEach((it) => Object.assign(it, itemSize(it)))
    const inner = f.items.reduce((sum, it) => sum + it.w, 0) + ITEM_GAP * Math.max(0, f.items.length - 1)
    f.w = round(Math.max(inner + FRAME_PAD_X * 2, textWidth(f.name) * 1.15 + 70))
    f.h = FRAME_TITLE_H + Math.max(...f.items.map((it) => it.h)) + FRAME_PAD_B
    if (!rows.has(f.row)) rows.set(f.row, [])
    rows.get(f.row).push(f)
  }
  const order = [...rows.keys()].sort((a, b) => a - b)
  const rowW = (fs) => fs.reduce((s, f) => s + f.w, 0) + FRAME_GAP * (fs.length - 1)
  const maxW = Math.max(...order.map((r) => rowW(rows.get(r))))
  const bands = []
  let y = 40
  for (const r of order) {
    const fs = rows.get(r)
    const h = Math.max(...fs.map((f) => f.h))
    let x = 40 + round((maxW - rowW(fs)) / 2)
    for (const f of fs) {
      f.x = x
      f.y = y
      f.band = bands.length
      const inner = f.items.reduce((s, it) => s + it.w, 0) + ITEM_GAP * Math.max(0, f.items.length - 1)
      let ix = f.x + round((f.w - inner) / 2)
      const bodyH = f.h - FRAME_TITLE_H - FRAME_PAD_B
      for (const it of f.items) {
        it.x = ix
        it.y = f.y + FRAME_TITLE_H + round((bodyH - it.h) / 2)
        it.band = f.band
        it.frame = f
        ix += it.w + ITEM_GAP
      }
      x += f.w + FRAME_GAP
    }
    bands.push({ top: y, bottom: y + h })
    y += h + ROW_GAP
  }
  return { bands, right: 40 + maxW }
}

/** Spreads the ends that leave one side of a box so that two lines never share a point. */
function spreadPorts(ends) {
  const groups = new Map()
  for (const e of ends) {
    const key = `${e.box.id}:${e.side}`
    if (!groups.has(key)) groups.set(key, [])
    groups.get(key).push(e)
  }
  for (const group of groups.values()) {
    group.sort((a, b) => a.toward - b.toward)
    group.forEach((e, k) => {
      const box = e.box
      if (e.side === "bottom" || e.side === "top") {
        e.x = round(box.x + (box.w * (k + 1)) / (group.length + 1))
        e.y = e.side === "bottom" ? box.y + box.h : box.y
        // A line into the top of an item crosses the title band of its frame: keep it right of the name.
        if (e.side === "top" && box.frame && e.x <= titleEnd(box.frame) + 8) {
          // The component icon sits in the top right corner (about 30 px): stop short of it.
          e.x = Math.min(box.x + box.w - 44 - (group.length - 1 - k) * 14, titleEnd(box.frame) + 16 + k * 14)
        }
      } else {
        e.y = round(box.y + (box.h * (k + 1)) / (group.length + 1))
        e.x = e.side === "right" ? box.x + box.w : box.x
      }
    })
  }
}

export function buildComponentDiagram(diagram, prefix) {
  const where = `component diagram "${diagram.id}"`
  const frames = (diagram.frames ?? []).map((f, i) => ({
    id: f.id,
    name: f.name,
    row: Number.isInteger(f.row) ? f.row : i,
    kind: "frame",
    items: (f.items ?? []).map((it) => ({ id: it.id, name: it.name, kind: it.kind ?? "component" })),
  }))
  if (frames.length === 0) fail(`${where}: frames are required`)
  const byId = new Map()
  for (const f of frames) {
    if (!f.id || !f.name) fail(`${where}: every frame needs an id and a name`)
    if (f.items.length === 0) fail(`${where}: frame "${f.id}" has no items`)
    if (byId.has(f.id)) fail(`${where}: duplicate id "${f.id}"`)
    byId.set(f.id, f)
    for (const it of f.items) {
      if (!it.id || !it.name) fail(`${where}: every item needs an id and a name`)
      if (!ITEM_KINDS.has(it.kind)) fail(`${where}: item "${it.id}" kind must be one of ${[...ITEM_KINDS].join(", ")}`)
      if (byId.has(it.id)) fail(`${where}: duplicate id "${it.id}"`)
      byId.set(it.id, it)
    }
  }
  const links = diagram.links ?? []
  for (const l of links) {
    if (!byId.has(l.from) || !byId.has(l.to)) fail(`${where}: link ${l.from} -> ${l.to} uses an unknown id`)
    if (l.from === l.to) fail(`${where}: link ${l.from} -> ${l.to} joins an element to itself`)
    if (byId.get(l.from).kind === "note" || byId.get(l.to).kind === "note") fail(`${where}: link ${l.from} -> ${l.to}: a note carries no dependency`)
  }

  const { bands, right } = layout(frames)
  const modelId = (id) => `m_${prefix}${id}`
  const shapeId = (id) => `s_${prefix}${id}`

  // Ends first, so the ports of one side are spread before any line is drawn.
  const plans = links.map((l) => {
    const a = byId.get(l.from)
    const b = byId.get(l.to)
    const ca = a.x + a.w / 2
    const cb = b.x + b.w / 2
    if (a.band === b.band) {
      const leftToRight = ca < cb
      return { l, a, b, flat: true, from: { box: a, side: leftToRight ? "right" : "left", toward: b.y }, to: { box: b, side: leftToRight ? "left" : "right", toward: a.y } }
    }
    const down = a.band < b.band
    return { l, a, b, flat: false, down, from: { box: a, side: down ? "bottom" : "top", toward: cb }, to: { box: b, side: down ? "top" : "bottom", toward: ca } }
  })
  spreadPorts(plans.flatMap((p) => [p.from, p.to]))

  const lanes = new Map()
  let models = ""
  let connectors = ""
  let bottom = Math.max(...frames.map((f) => f.y + f.h))
  plans.forEach((p, i) => {
    const relId = `${prefix}dep${i}`
    const s = { x: p.from.x, y: p.from.y }
    const e = { x: p.to.x, y: p.to.y }
    let points
    let labelAt
    if (p.flat) {
      points = Math.abs(s.y - e.y) < 3 ? [s, { x: e.x, y: s.y }] : [s, { x: round((s.x + e.x) / 2), y: s.y }, { x: round((s.x + e.x) / 2), y: e.y }, e]
      labelAt = { x: round((s.x + e.x) / 2), y: s.y - 18, center: true }
    } else {
      // The horizontal run sits in the gap just above (or below) the target row, one lane per line.
      const gapTop = p.down ? bands[p.b.band - 1].bottom : bands[p.b.band].bottom
      const gapBottom = p.down ? bands[p.b.band].top : bands[p.b.band + 1].top
      const key = `${p.down ? p.b.band - 1 : p.b.band}`
      const lane = lanes.get(key) ?? 0
      lanes.set(key, lane + 1)
      const midY = round(Math.min(gapBottom - 10, gapTop + 22 + lane * 14))
      points = Math.abs(s.x - e.x) < 3 ? [s, { x: s.x, y: e.y }] : [s, { x: s.x, y: midY }, { x: e.x, y: midY }, e]
      labelAt = { x: e.x + 6, y: round((midY + e.y) / 2) - 8, center: false }
      if (Math.abs(s.x - e.x) < 3) labelAt = { x: s.x + 6, y: round((s.y + e.y) / 2) - 8, center: false }
    }
    bottom = Math.max(bottom, ...points.map((pt) => pt.y))
    const label = p.l.label ?? ""
    const name = label ? `<StringProperty name="name" value="${xmlName(label)}"/>` : ""
    models += `\t\t<Model id="m_${relId}" modelType="Dependency"${label ? ` name="${xmlName(label)}"` : ""}><ModelProperties>${name}<ModelRefProperty name="from"><ModelRef id="${modelId(p.a.id)}"/></ModelRefProperty><ModelRefProperty name="to"><ModelRef id="${modelId(p.b.id)}"/></ModelRefProperty></ModelProperties></Model>\n`
    const lw = round(widest(label) * 1.25 + 24)
    const lh = lines(label).length * LABEL_H
    connectors += connectorXml({
      id: `c_${relId}`,
      modelId: `m_${relId}`,
      shapeType: "Dependency",
      from: shapeId(p.a.id),
      to: shapeId(p.b.id),
      points,
      caption: label ? captionXml(labelAt.center ? labelAt.x - lw / 2 : labelAt.x, labelAt.y, lw, lh) : "",
      props: DEPENDENCY_CONNECTOR,
    })
  })

  const itemModel = (it) => {
    if (it.kind === "note") return ""
    const type = { component: "Component", node: "Node", artifact: "Artifact", actor: "Actor" }[it.kind]
    return `\t\t\t\t<Model id="${modelId(it.id)}" modelType="${type}" name="${xmlName(it.name)}"><ModelProperties><StringProperty name="name" value="${xmlName(it.name)}"/></ModelProperties></Model>\n`
  }
  const itemShape = (it) => {
    if (it.kind === "note") return ""
    if (it.kind === "actor") {
      const ax = round(it.x + it.w / 2 - ACTOR_W / 2)
      return `\t\t\t\t\t\t<Shape id="${shapeId(it.id)}" model="${modelId(it.id)}" shapeType="Actor" x="${ax}" y="${it.y}" width="${ACTOR_W}" height="${ACTOR_H}"><Caption side="South" visible="true" x="${it.x}" y="${it.y + ACTOR_H + 2}" width="${it.w}" height="${LABEL_H}"/></Shape>\n`
    }
    const type = { component: "Component", node: "Node", artifact: "Artifact" }[it.kind]
    return `\t\t\t\t\t\t<Shape id="${shapeId(it.id)}" model="${modelId(it.id)}" shapeType="${type}" x="${it.x}" y="${it.y}" width="${it.w}" height="${it.h}">${captionXml(0, 0, it.w, it.h, "Center")}</Shape>\n`
  }
  let shapes = ""
  let noteShapes = ""
  for (const f of frames) {
    models += `\t\t<Model id="${modelId(f.id)}" modelType="Package" name="${xmlName(f.name)}"><ModelProperties><StringProperty name="name" value="${xmlName(f.name)}"/></ModelProperties>\n\t\t\t<ChildModels>\n${f.items.map(itemModel).join("")}\t\t\t</ChildModels>\n\t\t</Model>\n`
    // A white frame keeps the light blue shapes readable; the template's blue fill stays on the shapes.
    shapes += `\t\t\t\t<Shape id="${shapeId(f.id)}" model="${modelId(f.id)}" shapeType="Package" x="${f.x}" y="${f.y}" width="${f.w}" height="${f.h}">\n\t\t\t\t\t<DiagramElementProperties><IntegerProperty name="modelElementNameAlignment" value="${TITLE_ALIGN}"/></DiagramElementProperties>\n\t\t\t\t\t<ChildShapes>\n${f.items.map(itemShape).join("")}\t\t\t\t\t</ChildShapes>\n\t\t\t\t\t${fillXml(COLOR_WHITE)}\n\t\t\t\t</Shape>\n`
    for (const it of f.items.filter((x) => x.kind === "note")) {
      const text = it.name
      models += `\t\t<Model id="${modelId(it.id)}" modelType="NOTE" name="${xmlName(text)}"><ModelProperties><StringProperty name="name" value="${xmlName(text)}"/><HTMLProperty name="documentation" plainTextValue="${xmlName(text)}" value="${xmlName(text)}"/></ModelProperties></Model>\n`
      noteShapes += `\t\t\t\t<Shape id="${shapeId(it.id)}" model="${modelId(it.id)}" shapeType="NOTE" x="${it.x}" y="${it.y}" width="${it.w}" height="${it.h}">${captionXml(0, 0, it.w, it.h, "Center")}</Shape>\n`
    }
  }
  const spacer = watermarkSpacer(prefix, right, bottom)
  const corners = cornerSpacers(prefix, right)
  models += spacer.model + corners.model
  const diagramXml = `\t\t<Diagram diagramType="ComponentDiagram" id="${prefix}diagram" name="${escapeXml(diagram.name)}">
\t\t\t<DiagramProperties>${DIAGRAM_BACKGROUND_WHITE}<BooleanProperty name="showDiagramFrame" value="false"/></DiagramProperties>
\t\t\t<Shapes>\n${shapes}${noteShapes}${spacer.shape}${corners.shape}\t\t\t</Shapes>
\t\t\t<Connectors>\n${connectors}\t\t\t</Connectors>
\t\t</Diagram>\n`
  return { models, diagramXml }
}
