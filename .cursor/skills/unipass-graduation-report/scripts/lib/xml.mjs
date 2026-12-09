export const CHAR_W = 6.6
export const LABEL_H = 15
export const COLOR_WHITE = "Cr:255,255,255,255"

/**
 * Straight connector that Visual Paradigm rebuilds on import. Without the rebuild the
 * export draws composition / aggregation diamonds bent and drops generalization triangles.
 */
export const STRAIGHT_CONNECTOR =
  '<DiagramElementProperties><IntegerProperty name="connectorStyle" value="1"/><BooleanProperty name="requestRebuild" value="true"/></DiagramElementProperties>'

/** Forces the diagram canvas (including actor margins) to opaque white in VP and in PNG export. */
export const DIAGRAM_BACKGROUND_WHITE =
  `<ColorProperty name="diagramBackground" value="${COLOR_WHITE}"/>`

export class SpecError extends Error {}

export function fail(message) {
  throw new SpecError(message)
}

export function escapeXml(text) {
  return String(text)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
}

export function round(value) {
  return Math.round(value)
}

export function textWidth(text) {
  return String(text).length * CHAR_W
}

/**
 * Shapes keep Visual Paradigm's default fill (light blue UML shapes, orange ER tables), the
 * look of the thesis template. Only the white canvas and spacer notes set a color.
 */
export function fillXml(color) {
  return `<FillColor color="${color}" style="1" transparency="0" type="1"/>`
}

export function namedModel(id, modelType, name, indent, children = "", extraProps = "") {
  const childXml = children ? `${indent}\t<ChildModels>\n${children}${indent}\t</ChildModels>\n` : ""
  return `${indent}<Model id="${id}" modelType="${modelType}" name="${escapeXml(name)}">\n${indent}\t<ModelProperties><StringProperty name="name" value="${escapeXml(name)}"/>${extraProps}</ModelProperties>\n${childXml}${indent}</Model>\n`
}

export function center(node) {
  return { x: node.x + node.w / 2, y: node.y + node.h / 2 }
}

/** Point on the border of a rectangle in the direction of `toward`. */
export function rectEdge(node, toward) {
  const c = center(node)
  const dx = toward.x - c.x
  const dy = toward.y - c.y
  if (dx === 0 && dy === 0) return { x: round(c.x), y: round(c.y) }
  const scale = 1 / Math.max(Math.abs(dx) / (node.w / 2), Math.abs(dy) / (node.h / 2))
  return { x: round(c.x + dx * scale), y: round(c.y + dy * scale) }
}

/**
 * Points for a line between two boxes of a grid layout. Boxes in the same row with another box
 * between them get a detour under the row, so the line never runs through the box in the middle.
 * `lanes` counts detours per row so that two detours under one row do not overlap.
 */
export function boxRoute(a, b, boxes, lanes) {
  const between = a.y === b.y && boxes.some((o) => o !== a && o !== b && o.y === a.y && o.x > Math.min(a.x, b.x) && o.x < Math.max(a.x, b.x))
  if (!between) return [rectEdge(a, center(b)), rectEdge(b, center(a))]
  const lane = lanes.get(a.y) ?? 0
  lanes.set(a.y, lane + 1)
  const rowBottom = Math.max(...boxes.filter((o) => o.y === a.y).map((o) => o.y + o.h))
  const laneY = round(rowBottom + 22 + lane * 14)
  const offset = (lane % 3) * 14 - 14
  const ax = round(center(a).x + offset)
  const bx = round(center(b).x - offset)
  return [
    { x: ax, y: round(a.y + a.h) },
    { x: ax, y: laneY },
    { x: bx, y: laneY },
    { x: bx, y: round(b.y + b.h) },
  ]
}

export function connectorXml({ id, modelId, shapeType, from, to, points, caption = "", props = "", pad = 0 }) {
  const xs = points.map((p) => p.x)
  const ys = points.map((p) => p.y)
  // pad: Visual Paradigm builds a generalization triangle from the connector's bounding box; a box that hugs the first point
  // gives a bent triangle (measured in 18.1), a box with room around the line gives the right one.
  const x = Math.min(...xs) - pad
  const y = Math.min(...ys) - pad
  const w = Math.max(1, Math.max(...xs) - Math.min(...xs)) + 2 * pad
  const h = Math.max(1, Math.max(...ys) - Math.min(...ys)) + 2 * pad
  const pointXml = points.map((p) => `<Point x="${p.x}" y="${p.y}"/>`).join("")
  return `\t\t\t\t<Connector id="${id}" model="${modelId}" shapeType="${shapeType}" from="${from}" to="${to}" x="${x}" y="${y}" width="${w}" height="${h}">${props}${caption}<Points>${pointXml}</Points></Connector>\n`
}

export function captionXml(x, y, w, h, side = "None") {
  return `<Caption side="${side}" visible="true" x="${round(x)}" y="${round(y)}" width="${round(w)}" height="${round(h)}"/>`
}

/**
 * Models that several diagrams draw (actors, classes, tables) exist once in the
 * project: Visual Paradigm renames a second root model with the same name.
 */
export class SharedModels {
  constructor() {
    this.entries = new Map()
  }

  add(id, signature, buildXml) {
    const known = this.entries.get(id)
    if (known) {
      if (known.signature !== signature) fail(`"${id}" is defined twice with different content; keep one definition`)
      return
    }
    this.entries.set(id, { signature, xml: buildXml() })
  }

  xml() {
    return [...this.entries.values()].map((e) => e.xml).join("")
  }
}

/**
 * Community Edition stamps "Powered By Visual Paradigm" in the bottom-right corner of every image.
 * A borderless blank note under the content gives that stamp an empty band instead of a shape.
 */
export function watermarkSpacer(prefix, right, bottom) {
  const id = `${prefix}spacer`
  const w = 260
  return {
    model: `\t\t<Model id="${id}" modelType="NOTE" name=""><ModelProperties><StringProperty name="name" value=""/></ModelProperties></Model>\n`,
    shape: `\t\t\t\t<Shape id="s_${id}" model="${id}" shapeType="NOTE" x="${round(Math.max(0, right - w))}" y="${round(bottom + 10)}" width="${w}" height="22"><Line cap="0" color="${COLOR_WHITE}" transparency="0" weight="1.0"><Stroke/></Line>${fillXml(COLOR_WHITE)}</Shape>\n`,
  }
}

/** Two white notes in the top corners, so a box in the first row never touches a corner of the tight-cropped image. */
export function cornerSpacers(prefix, right) {
  const spots = [["tl", 0], ["tr", right]]
  const size = 20
  return {
    model: spots.map(([k]) => `		<Model id="${prefix}corner${k}" modelType="NOTE" name=""><ModelProperties><StringProperty name="name" value=""/></ModelProperties></Model>
`).join(""),
    shape: spots.map(([k, x]) => `				<Shape id="s_${prefix}corner${k}" model="${prefix}corner${k}" shapeType="NOTE" x="${round(x)}" y="0" width="${size}" height="${size}"><Line cap="0" color="${COLOR_WHITE}" transparency="0" weight="1.0"><Stroke/></Line>${fillXml(COLOR_WHITE)}</Shape>
`).join(""),
  }
}

export function uniqueIds(where, items) {
  const ids = new Set()
  for (const item of items) {
    if (!item.id) fail(`${where}: every element needs an id`)
    if (ids.has(item.id)) fail(`${where}: duplicate id "${item.id}"`)
    ids.add(item.id)
  }
  return ids
}

/** A borderless white note under everything, from (0,0): the picture keeps a white margin around the boxes (the exported image is cropped to the shapes). */
export function whiteCanvas(prefix, right, bottom) {
  const id = `${prefix}canvas`
  return {
    model: `\t\t<Model id="${id}" modelType="NOTE" name=""><ModelProperties><StringProperty name="name" value=""/></ModelProperties></Model>\n`,
    shape: `\t\t\t\t<Shape id="s_${id}" model="${id}" shapeType="NOTE" x="0" y="0" width="${round(right + 40)}" height="${round(bottom + 40)}"><Line cap="0" color="${COLOR_WHITE}" transparency="0" weight="1.0"><Stroke/></Line>${fillXml(COLOR_WHITE)}</Shape>\n`,
  }
}
