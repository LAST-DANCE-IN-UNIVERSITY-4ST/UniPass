export const CHAR_W = 6.6
export const LABEL_H = 15
export const COLOR_FILL = "Cr:255,255,204,255"
export const COLOR_WHITE = "Cr:255,255,255,255"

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

export function fillXml(color = COLOR_FILL) {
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

export function connectorXml({ id, modelId, shapeType, from, to, points, caption = "", props = "" }) {
  const xs = points.map((p) => p.x)
  const ys = points.map((p) => p.y)
  const x = Math.min(...xs)
  const y = Math.min(...ys)
  const w = Math.max(1, Math.max(...xs) - x)
  const h = Math.max(1, Math.max(...ys) - y)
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

export function uniqueIds(where, items) {
  const ids = new Set()
  for (const item of items) {
    if (!item.id) fail(`${where}: every element needs an id`)
    if (ids.has(item.id)) fail(`${where}: duplicate id "${item.id}"`)
    ids.add(item.id)
  }
  return ids
}
