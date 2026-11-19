/**
 * Orthogonal layout and routing for UML use case diagrams (UNI-96).
 *
 * Goal: every line is made of horizontal and vertical pieces only, no line crosses another line or
 * runs through a shape, and the picture needs no hand editing. Method (the classic layered drawing):
 *   1. Layers. A line "flows" left to right: actor -> use case (association), base -> included
 *      (include), base -> extension (extend), parent actor -> child actor (generalization).
 *      A node's layer is the longest path to it, so every line goes to a higher layer.
 *   2. A line that jumps over a layer gets a dummy node in each layer it passes, so it travels in its
 *      own row and never through a use case.
 *   3. Order of the nodes in each layer: tried exhaustively (up to 6 nodes) or by hill climbing, and
 *      scored on the real routed lines: crossings, overlaps and hits on shapes weigh most, then bends.
 *   4. Rows. Nodes sit at the average height of their neighbours (isotonic regression, so order is
 *      kept and nothing overlaps). A node with one neighbour ends level with it: a straight line.
 *   5. Lines. A source leaves from the middle of its right side and shares one stem with its other
 *      lines, then a vertical "lane" in the gap, then a horizontal run into the target. Each line
 *      enters its target at its own height on the left side, ordered by source height.
 *      Lane order in a gap is the best of all orders (dynamic programming on pair costs).
 * Not handled here (the caller falls back to the old layout): actors on the right and notes.
 * A generalization flows parent -> child like an extend: the arrow end (triangle) is at the parent, on the left.
 */
import { fail } from "./xml.mjs"

const LANE_W = 14
// A triangle or arrowhead at the start of a line needs a straight run before the first bend, or it is drawn bent.
const STEM = 46
const FINAL_LABEL = 108
const FINAL_PLAIN = 50
const ROW_GAP = 34
const DUMMY_H = 12
const DUMMY_GAP = 12
const SLOT_MIN = 22
const OUT_SPLIT = 20
// A use case with extension points has a divider line a little below its middle: lines attach above it.
const EP_LIFT = 18
const NEAR = 9
const DUMMY_COL_W = 20
const LABEL_W = 90
const LABEL_H = 15
// Measured in Visual Paradigm 18.1: a caption's text is centred about 6px below the top of its box, so
// with this lift the text sits about 10px above its line.
const TEXT_LIFT = 1

const CROSS_COST = 100000

/** True when the diagram can use the orthogonal engine. */
export function canOrthogonal(diagram) {
  if ((diagram.notes ?? []).length) return false
  if ((diagram.actors ?? []).some((a) => a.side === "right")) return false
  return true
}

/** Least-squares positions in order, with minimum centre distances (pool adjacent violators). */
function spread(items, gapOf) {
  if (!items.length) return
  const off = [0]
  for (let i = 1; i < items.length; i++) off[i] = off[i - 1] + (items[i - 1].h + items[i].h) / 2 + gapOf(items[i - 1], items[i])
  const blocks = []
  items.forEach((item, i) => {
    blocks.push({ sum: item.desired - off[i], n: 1 })
    while (blocks.length > 1 && blocks[blocks.length - 2].sum / blocks[blocks.length - 2].n > blocks[blocks.length - 1].sum / blocks[blocks.length - 1].n) {
      const last = blocks.pop()
      blocks[blocks.length - 1].sum += last.sum
      blocks[blocks.length - 1].n += last.n
    }
  })
  let idx = 0
  for (const block of blocks) {
    const mean = block.sum / block.n
    for (let j = 0; j < block.n; j++, idx++) items[idx].node.cy = mean + off[idx]
  }
}

const nodeGap = (a, b) => (a.node.kind === "dummy" || b.node.kind === "dummy" ? DUMMY_GAP : ROW_GAP)

function buildGraph(diagram, opts, minLayer = new Map()) {
  const nodes = new Map()
  const boxMode = Boolean(diagram.boxes)
  for (const b of diagram.boxes ?? []) nodes.set(b.id, { id: b.id, kind: "box", name: b.id, w: b.w, h: b.h, colW: b.w, cy: 0 })
  for (const a of diagram.actors ?? []) {
    nodes.set(a.id, { id: a.id, kind: "actor", name: a.name, w: opts.actorW, h: opts.actorH, colW: Math.max(opts.actorW, opts.actorLabelW(a)), cy: 0 })
  }
  for (const u of diagram.useCases ?? []) {
    const size = opts.ucSize(u)
    nodes.set(u.id, { id: u.id, kind: "uc", name: u.name, w: size.w, h: size.h, colW: size.w, cy: 0, ep: (u.extensionPoints ?? []).length })
  }
  const edges = []
  if (boxMode) {
    // Foreign keys: the parent table stands left of the child. A key that would close a cycle is turned around (a depth-first search
    // finds the back edges), so the layers stay a DAG; the caller reverses that route when it draws the line.
    const fks = diagram.fks ?? []
    const adj = new Map()
    fks.forEach((f, i) => {
      if (!nodes.has(f.parent) || !nodes.has(f.child)) fail(`foreign key ${f.parent} -> ${f.child} uses an unknown table`)
      if (!adj.has(f.parent)) adj.set(f.parent, [])
      adj.get(f.parent).push({ to: f.child, i })
    })
    const state = new Map()
    const back = new Set()
    const dfs = (u) => {
      state.set(u, 1)
      for (const { to, i } of adj.get(u) ?? []) {
        const st = state.get(to)
        if (st === 1) back.add(i)
        else if (!st) dfs(to)
      }
      state.set(u, 2)
    }
    for (const id of nodes.keys()) if (!state.get(id)) dfs(id)
    fks.forEach((f, i) => {
      const flipped = back.has(i)
      edges.push({ index: i, type: "fk", left: nodes.get(flipped ? f.child : f.parent), right: nodes.get(flipped ? f.parent : f.child), subs: [], flipped })
    })
  }
  ;(diagram.links ?? []).forEach((link, index) => {
    let left
    let right
    // Use cases: the parent stands left, its children right (triangle at the parent). Actors: the children stand left of the
    // parent actor, which stands next to the use cases (the child actors inherit the parent's use cases).
    const actorGeneralization = link.type === "generalization" && nodes.get(link.from)?.kind === "actor"
    if (link.type === "association" || link.type === "include" || actorGeneralization) [left, right] = [link.from, link.to]
    else if (link.type === "extend" || link.type === "generalization") [left, right] = [link.to, link.from]
    else fail(`link ${link.type} ${link.from} -> ${link.to}: unknown type`)
    edges.push({ index, type: link.type, left: nodes.get(left), right: nodes.get(right), subs: [], actorGeneralization })
  })

  // Longest-path layers.
  const layerOf = new Map()
  const visiting = new Set()
  const layerFor = (node) => {
    if (layerOf.has(node.id)) return layerOf.get(node.id)
    if (visiting.has(node.id)) fail(`the links of "${node.id}" form a cycle; a diagram must read left to right`)
    visiting.add(node.id)
    let layer = minLayer.get(node.id) ?? 0
    for (const e of edges) if (e.right === node) layer = Math.max(layer, layerFor(e.left) + 1)
    visiting.delete(node.id)
    layerOf.set(node.id, layer)
    return layer
  }
  for (const node of nodes.values()) node.layer = layerFor(node)

  // In a diagram with a system box every top-level use case (one an actor links to and nothing includes, extends or generalizes)
  // stands in one column, and the actors without a parent move right next to it.
  if (opts.boundary) {
    const hasIn = (n, types) => edges.some((e) => e.right === n && types.includes(e.type))
    const top = [...nodes.values()].filter((n) => n.kind === "uc" && hasIn(n, ["association"]) && !hasIn(n, ["include", "extend", "generalization"]))
    if (top.length) {
      // a use case that was pushed one column right on purpose (to untangle a ring) keeps its own column
      const free = top.filter((n) => !(minLayer.get(n.id) > 0))
      const U = free.length ? Math.max(...free.map((n) => n.layer)) : 0
      if (free.some((n) => n.layer !== U)) {
        minLayer = new Map(minLayer)
        for (const n of free) minLayer.set(n.id, U)
        layerOf.clear()
        visiting.clear()
        for (const node of nodes.values()) node.layer = layerFor(node)
      }
      for (let pass = 0; pass < 3; pass++) {
        for (const n of nodes.values()) {
          if (edges.some((e) => e.right === n)) continue
          const outs = edges.filter((e) => e.left === n)
          if (!outs.length) continue
          // never into the system box: actors stand left of the first use case column
          const target = Math.min(Math.min(...outs.map((e) => e.right.layer)) - 1, U - 1)
          if (target > n.layer) n.layer = target
        }
      }
    }
  }

  // Dummy nodes for lines that skip layers.
  const subs = []
  edges.forEach((e) => {
    let previous = e.left
    for (let layer = e.left.layer + 1; layer < e.right.layer; layer++) {
      const dummy = { id: `~${e.index}_${layer}`, kind: "dummy", w: 0, h: DUMMY_H, colW: DUMMY_COL_W, layer, cy: 0 }
      subs.push(makeSub(e, previous, dummy))
      previous = dummy
    }
    subs.push(makeSub(e, previous, e.right))
  })
  function makeSub(edge, from, to) {
    const sub = {
      edge, from, to, labeled: edge.type === "include" || edge.type === "extend",
      kind: edge.type === "extend" && from === edge.left ? "x" : edge.type === "generalization" && !edge.actorGeneralization && from === edge.left ? "g" : "n",
      // lines of child actors that end at the same parent actor merge into one bundle, so their shared end is not an overlap
      mergeKey: edge.actorGeneralization && to === edge.right ? `g|${edge.right.id}` : null,
    }
    edge.subs.push(sub)
    return sub
  }
  const all = [...nodes.values()]
  for (const sub of subs) {
    for (const n of [sub.from, sub.to]) if (n.kind === "dummy" && !all.includes(n)) all.push(n)
  }
  const depth = Math.max(0, ...all.map((n) => n.layer)) + 1
  const layers = Array.from({ length: depth }, () => [])
  for (const n of all) layers[n.layer].push(n)

  // Start order: declaration order, then by the average position of the left neighbours.
  const incoming = new Map(all.map((n) => [n, []]))
  const outgoing = new Map(all.map((n) => [n, []]))
  for (const sub of subs) {
    incoming.get(sub.to).push(sub)
    outgoing.get(sub.from).push(sub)
  }
  // Room for every incoming line at its own height (labels need SLOT_MIN between lines).
  for (const n of all) if (n.kind === "uc") n.h = Math.max(n.h, Math.ceil(((incoming.get(n).length - 1) * SLOT_MIN) / 0.8))
  layers.forEach((layer, k) => {
    if (k === 0) return
    const pos = new Map(layers[k - 1].map((n, i) => [n, i]))
    const keyed = layer.map((n, i) => {
      const ps = incoming.get(n).map((s) => pos.get(s.from)).filter((p) => p !== undefined)
      return { n, i, bary: ps.length ? ps.reduce((a, b) => a + b, 0) / ps.length : i }
    })
    keyed.sort((a, b) => a.bary - b.bary || a.i - b.i)
    layers[k] = keyed.map((x) => x.n)
  })
  return { nodes: all, edges, subs, layers, incoming, outgoing }
}

/** Heights: stack, then pull each node toward the average height of its neighbours. */
function placeRows(graph) {
  const { layers, incoming, outgoing } = graph
  for (const layer of layers) {
    let y = 0
    for (const n of layer) {
      n.cy = y + n.h / 2
      y += n.h + (n.kind === "dummy" ? DUMMY_GAP : ROW_GAP)
    }
    const mid = (y - ROW_GAP) / 2
    for (const n of layer) n.cy -= mid
  }
  const relax = (k, usePreds, useSuccs) => {
    const items = layers[k].map((n) => {
      const ys = []
      if (usePreds) for (const s of incoming.get(n)) ys.push(s.from.cy)
      if (useSuccs) for (const s of outgoing.get(n)) ys.push(s.to.cy)
      return { node: n, h: n.h, desired: ys.length ? ys.reduce((a, b) => a + b, 0) / ys.length : n.cy }
    })
    spread(items, nodeGap)
  }
  const K = layers.length
  for (let it = 0; it < 6; it++) {
    for (let k = 1; k < K; k++) relax(k, true, true)
    for (let k = K - 2; k >= 0; k--) relax(k, true, true)
  }
  for (let k = 1; k < K; k++) relax(k, true, false)
  if (K > 1) relax(0, false, true)
}

/** Incoming lines enter a use case on its left side, evenly spread around the middle, ordered by source height. */
function assignSlots(graph) {
  for (const n of graph.nodes) {
    const ins = graph.incoming.get(n).slice().sort((a, b) => a.from.cy - b.from.cy)
    if (n.kind !== "uc" && n.kind !== "box") {
      for (const s of ins) s.dy = 0
      continue
    }
    const base = n.ep ? -14 : 0
    if (ins.length < 2) {
      for (const s of ins) s.dy = base
      continue
    }
    const lim = 0.8 * (n.h / 2)
    const gap = Math.min(n.ep ? 16 : SLOT_MIN, (2 * lim) / (ins.length - 1))
    ins.forEach((s, i) => {
      s.dy = base + (i - (ins.length - 1) / 2) * gap
    })
  }
}

/** An actor with one line stands level with where that line enters, so the line is straight. */
function refineSources(graph) {
  const layer = graph.layers[0]
  const items = layer.map((n) => {
    const outs = graph.outgoing.get(n)
    const single = graph.incoming.get(n).length === 0 && outs.length === 1
    return { node: n, h: n.h, desired: single ? outs[0].to.cy + (outs[0].dy ?? 0) : n.cy }
  })
  spread(items, nodeGap)
}

/** Dynamic programming over subsets: the order of lanes with the fewest crossings. */
function bestLaneOrder(groups, cost) {
  const n = groups.length
  if (n <= 1) return groups.map((_, i) => i)
  if (n > 12) return groups.map((_, i) => i)
  const full = (1 << n) - 1
  const dp = new Array(1 << n).fill(Infinity)
  const parent = new Array(1 << n).fill(-1)
  dp[0] = 0
  for (let mask = 0; mask < full; mask++) {
    if (dp[mask] === Infinity) continue
    for (let j = 0; j < n; j++) {
      if (mask & (1 << j)) continue
      let add = 0
      for (let i = 0; i < n; i++) if (mask & (1 << i)) add += cost[i][j]
      const next = mask | (1 << j)
      if (dp[mask] + add < dp[next] - 1e-9) {
        dp[next] = dp[mask] + add
        parent[next] = j
      }
    }
  }
  const order = []
  for (let mask = full; mask; ) {
    const j = parent[mask]
    order.push(j)
    mask &= ~(1 << j)
  }
  return order.reverse()
}

const within = (y, lo, hi) => y >= lo - 1 && y <= hi + 1

function geometry(graph, opts) {
  const { layers, subs } = graph
  const K = layers.length
  assignSlots(graph)
  refineSources(graph)
  assignSlots(graph)
  // One exit point per kind of line at a use case: the generalization bundle (triangle at the parent), the extend lines (arrowhead at
  // the base) and the include lines each leave from their own point, so an extend never merges into the generalization bundle.
  // The kinds are ordered by the height of their targets, which keeps them from crossing.
  const kindsOf = new Map()
  for (const s of subs) {
    if (!kindsOf.has(s.from)) kindsOf.set(s.from, new Map())
    const m = kindsOf.get(s.from)
    const y = s.to.cy + (s.dy ?? 0)
    m.set(s.kind, [...(m.get(s.kind) ?? []), y])
  }
  const offsetOf = new Map()
  for (const [node, m] of kindsOf) {
    const order = [...m.entries()].map(([kind, ys]) => ({ kind, mean: ys.reduce((a, b) => a + b, 0) / ys.length })).sort((a, b) => a.mean - b.mean)
    const key = (kind) => `${node.id}|${kind}`
    if (node.kind !== "uc" || order.length === 1 && !node.ep) {
      for (const o of order) offsetOf.set(key(o.kind), 0)
    } else if (m.has("g")) {
      // Measured in Visual Paradigm 18.1: the generalization triangle is drawn right only when the line meets the middle of the
      // right side, so the bundle stays there and the other kinds go above (the higher targets) and below it.
      offsetOf.set(key("g"), 0)
      const others = order.filter((o) => o.kind !== "g")
      const gMean = order.find((o) => o.kind === "g").mean
      others.forEach((o, i) => offsetOf.set(key(o.kind), others.length === 1 ? (o.mean < gMean ? -OUT_SPLIT : OUT_SPLIT) : (i === 0 ? -OUT_SPLIT : OUT_SPLIT)))
    } else {
      order.forEach((o, i) => offsetOf.set(key(o.kind), (node.ep ? -EP_LIFT : 0) + (order.length > 1 ? (i - (order.length - 1) / 2) * OUT_SPLIT : 0)))
    }
  }
  for (const s of subs) {
    s.outDy = offsetOf.get(`${s.from.id}|${s.kind}`) ?? 0
    s.groupKey = `${s.from.id}|${s.kind}`
    s.yOut = s.from.cy + s.outDy
    s.yIn = s.to.cy + (s.dy ?? 0)
    s.jog = Math.abs(s.yIn - s.yOut) > 0.5
  }
  // Groups per gap: one trunk per source.
  const gaps = Array.from({ length: Math.max(0, K - 1) }, () => ({ groups: [], labeled: false }))
  const bySource = new Map()
  for (const s of subs) {
    const gap = gaps[s.from.layer]
    if (s.labeled) gap.labeled = true
    if (!s.jog) continue
    let g = bySource.get(s.groupKey)
    if (!g) {
      g = { source: s.from, yOut: s.yOut, subs: [], lo: s.yOut, hi: s.yOut }
      bySource.set(s.groupKey, g)
      gap.groups.push(g)
    }
    g.subs.push(s)
    g.lo = Math.min(g.lo, s.yIn)
    g.hi = Math.max(g.hi, s.yIn)
  }
  for (const gap of gaps) {
    const gs = gap.groups
    const cost = gs.map(() => gs.map(() => 0))
    for (let p = 0; p < gs.length; p++) {
      for (let q = 0; q < gs.length; q++) {
        if (p === q) continue
        // p left of q: p's runs cross q's trunk, q's stem crosses p's trunk
        let c = 0
        for (const f of gs[p].subs) if (within(f.yIn, gs[q].lo, gs[q].hi)) c++
        if (within(gs[q].yOut, gs[p].lo, gs[p].hi)) c++
        cost[p][q] = c
      }
    }
    const order = bestLaneOrder(gs, cost)
    order.forEach((gi, lane) => {
      gs[gi].lane = lane
    })
    gap.width = STEM + (gs.length ? (gs.length - 1) * LANE_W + 12 : 0) + (gap.labeled ? FINAL_LABEL : FINAL_PLAIN)
  }
  // The system box edge sits inside the gap before the first use case column.
  const firstUc = Math.min(...graph.nodes.filter((n) => n.kind === "uc").map((n) => n.layer))
  if (opts.boundary && firstUc > 0) gaps[firstUc - 1].width += opts.sysPadX + 14

  // Columns.
  const colW = layers.map((layer) => Math.max(0, ...layer.map((n) => (n.kind === "dummy" ? 0 : n.colW))) || DUMMY_COL_W)
  const colLeft = []
  let x = 0
  for (let k = 0; k < K; k++) {
    colLeft[k] = x
    x += colW[k] + (gaps[k]?.width ?? 0)
  }
  for (let k = 0; k < K; k++) {
    for (const n of layers[k]) {
      n.x = Math.round(colLeft[k] + (colW[k] - n.w) / 2)
      n.y = Math.round(n.cy - n.h / 2)
    }
  }
  const inPoint = (n, dy) => {
    if (n.kind === "dummy") return { x: colLeft[n.layer], y: Math.round(n.cy) }
    if (n.kind === "actor") return { x: n.x, y: Math.round(n.cy) }
    if (n.kind === "box") return { x: n.x, y: Math.round(n.cy + dy) }
    const a = n.w / 2
    const b = n.h / 2
    const t = Math.min(0.999, Math.abs(dy) / b)
    return { x: Math.round(n.x + a - a * Math.sqrt(1 - t * t)), y: Math.round(n.cy + dy) }
  }
  const outPoint = (n, dy) => {
    if (n.kind === "dummy") return { x: colLeft[n.layer] + colW[n.layer], y: Math.round(n.cy) }
    if (n.kind === "actor" || n.kind === "box" || !dy) return { x: n.x + n.w, y: Math.round(n.cy) }
    const a = n.w / 2
    const b = n.h / 2
    const t = Math.min(0.999, Math.abs(dy) / b)
    return { x: Math.round(n.x + a + a * Math.sqrt(1 - t * t)), y: Math.round(n.cy + dy) }
  }

  const segments = []
  for (const s of subs) {
    const o = outPoint(s.from, s.outDy)
    const i = inPoint(s.to, s.dy ?? 0)
    let pts
    if (!s.jog) {
      const y = Math.round((o.y + i.y) / 2)
      pts = [{ x: o.x, y }, { x: i.x, y }]
    } else {
      const g = bySource.get(s.groupKey)
      const lx = Math.round(colLeft[s.from.layer] + colW[s.from.layer] + STEM + g.lane * LANE_W)
      pts = [o, { x: lx, y: o.y }, { x: lx, y: i.y }, i]
    }
    s.points = pts
    for (let j = 0; j + 1 < pts.length; j++) segments.push({ a: pts[j], b: pts[j + 1], group: s.groupKey, sub: s })
  }
  // Route per link: join the pieces, drop duplicate and collinear points.
  const routes = new Map()
  for (const e of graph.edges) {
    let pts = []
    for (const s of e.subs) pts.push(...s.points)
    pts = pts.filter((p, i) => i === 0 || p.x !== pts[i - 1].x || p.y !== pts[i - 1].y)
    pts = pts.filter((p, i) => {
      if (i === 0 || i === pts.length - 1) return true
      const a = pts[i - 1]
      const b = pts[i + 1]
      return !((a.x === p.x && p.x === b.x) || (a.y === p.y && p.y === b.y))
    })
    // Visual Paradigm re-routes a line that has only two points (and bends its triangle or arrowhead). A third point on the same
    // line makes it keep the route as given.
    if (pts.length === 2 && pts[0].y === pts[1].y) pts.splice(1, 0, { x: Math.round((pts[0].x + pts[1].x) / 2), y: pts[0].y })
    routes.set(e.index, { points: pts, caption: e.subs.some((s) => s.labeled) ? captionFor(pts) : null })
  }
  return { segments, routes, colLeft, colW }
}

/** Label sits above the last horizontal run when it is long enough, else above the longest one. */
function captionFor(points) {
  let best = null
  for (let i = 0; i + 1 < points.length; i++) {
    const a = points[i]
    const b = points[i + 1]
    if (a.y !== b.y) continue
    const len = Math.abs(b.x - a.x)
    const isLast = i + 2 === points.length
    if (!best || (isLast && len >= 100) || (!best.isLast && len > best.len) || (best.isLast && best.len < 100 && len > best.len)) best = { a, b, len, isLast }
  }
  if (!best) {
    const a = points[0]
    const b = points[points.length - 1]
    return { x: Math.round((a.x + b.x) / 2 - LABEL_W / 2) + 8, y: Math.round((a.y + b.y) / 2 - LABEL_H / 2), w: LABEL_W, h: LABEL_H }
  }
  const mid = (best.a.x + best.b.x) / 2
  return { x: Math.round(mid - LABEL_W / 2), y: best.a.y - LABEL_H - TEXT_LIFT, w: LABEL_W, h: LABEL_H }
}

/** True when any of the sample points lies inside the shape (use cases are ellipses, actors boxes). */
function insideNode(n, points) {
  if (n.kind === "actor") return points.some((p) => p.x > n.x + 3 && p.x < n.x + n.w - 3 && p.y > n.y + 3 && p.y < n.y + n.h - 3)
  const cx = n.x + n.w / 2
  const cy = n.y + n.h / 2
  const rx = n.w / 2 - 3
  const ry = n.h / 2 - 3
  return points.some((p) => ((p.x - cx) / rx) ** 2 + ((p.y - cy) / ry) ** 2 < 1)
}

function samples(x1, y1, x2, y2, step = 5) {
  const out = []
  const n = Math.max(1, Math.ceil(Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)) / step))
  for (let i = 0; i <= n; i++) out.push({ x: x1 + ((x2 - x1) * i) / n, y: y1 + ((y2 - y1) * i) / n })
  return out
}

/** Counts crossings, overlaps and hits on shapes among the routed pieces. */
function measure(graph, geo) {
  let bad = 0
  const why = { cross: 0, overlap: 0, hit: 0, label: 0 }
  const segs = geo.segments
  const horizontal = (s) => s.a.y === s.b.y
  const lo = (u, v) => Math.min(u, v)
  const hi = (u, v) => Math.max(u, v)
  for (let i = 0; i < segs.length; i++) {
    for (let j = i + 1; j < segs.length; j++) {
      const p = segs[i]
      const q = segs[j]
      if (p.group === q.group) continue
      if (p.sub.mergeKey && p.sub.mergeKey === q.sub.mergeKey) continue
      const ph = horizontal(p)
      const qh = horizontal(q)
      if (ph && qh) {
        if (Math.abs(p.a.y - q.a.y) < NEAR && Math.min(hi(p.a.x, p.b.x), hi(q.a.x, q.b.x)) - Math.max(lo(p.a.x, p.b.x), lo(q.a.x, q.b.x)) > 2) (bad++, why.overlap++)
      } else if (!ph && !qh) {
        if (Math.abs(p.a.x - q.a.x) < NEAR && Math.min(hi(p.a.y, p.b.y), hi(q.a.y, q.b.y)) - Math.max(lo(p.a.y, p.b.y), lo(q.a.y, q.b.y)) > 2) (bad++, why.overlap++)
      } else {
        const h = ph ? p : q
        const v = ph ? q : p
        if (v.a.x >= lo(h.a.x, h.b.x) - 0.5 && v.a.x <= hi(h.a.x, h.b.x) + 0.5 && h.a.y >= lo(v.a.y, v.b.y) - 0.5 && h.a.y <= hi(v.a.y, v.b.y) + 0.5) (bad++, why.cross++)
      }
    }
  }
  for (const s of segs) {
    const own = new Set([s.sub.edge.left, s.sub.edge.right])
    let pts = null
    for (const n of graph.nodes) {
      if (n.kind === "dummy" || own.has(n)) continue
      if (n.kind === "box") {
        if (Math.max(s.a.x, s.b.x) >= n.x + 2 && Math.min(s.a.x, s.b.x) <= n.x + n.w - 2 && Math.max(s.a.y, s.b.y) >= n.y + 2 && Math.min(s.a.y, s.b.y) <= n.y + n.h - 2) (bad++, why.hit++)
        continue
      }
      pts ??= samples(s.a.x, s.a.y, s.b.x, s.b.y)
      if (insideNode(n, pts)) (bad++, why.hit++)
    }
  }
  // A label must not sit on another line, on a shape or on another label.
  const labels = []
  for (const [index, r] of geo.routes) if (r.caption) labels.push({ index, x1: r.caption.x + r.caption.w / 2 - 36, x2: r.caption.x + r.caption.w / 2 + 36, y1: r.caption.y - 1, y2: r.caption.y + 13 })
  for (const [li, label] of labels.entries()) {
    for (const s of segs) {
      if (s.sub.edge.index === label.index) continue
      const sx1 = lo(s.a.x, s.b.x)
      const sx2 = hi(s.a.x, s.b.x)
      const sy1 = lo(s.a.y, s.b.y)
      const sy2 = hi(s.a.y, s.b.y)
      if (sx2 >= label.x1 && sx1 <= label.x2 && sy2 >= label.y1 && sy1 <= label.y2) (bad++, why.label++)
    }
    const cells = []
    for (let y = label.y1; y <= label.y2; y += 7) cells.push(...samples(label.x1, y, label.x2, y, 8))
    for (const n of graph.nodes) {
      if (n.kind === "dummy") continue
      if (insideNode(n, cells)) (bad++, why.label++)
    }
    for (const other of labels.slice(li + 1)) if (other.x2 >= label.x1 && other.x1 <= label.x2 && other.y2 >= label.y1 && other.y1 <= label.y2) (bad++, why.label++)
  }
  let bends = 0
  for (const r of geo.routes.values()) bends += Math.max(0, r.points.length - 2)
  const jog = graph.subs.reduce((t, s) => t + Math.abs(s.yIn - s.yOut), 0)
  const ys = graph.nodes.map((n) => n.cy)
  const height = Math.max(...ys) - Math.min(...ys)
  geo.why = why
  return bad * CROSS_COST + bends * 60 + jog / 10 + height / 20
}

function evaluate(graph, opts) {
  placeRows(graph)
  const geo = geometry(graph, opts)
  return { geo, score: measure(graph, geo), bad: 0 }
}

function* permutations(arr) {
  const a = arr.slice()
  const c = new Array(a.length).fill(0)
  yield a.slice()
  let i = 0
  while (i < a.length) {
    if (c[i] < i) {
      const j = i % 2 === 0 ? 0 : c[i]
      ;[a[j], a[i]] = [a[i], a[j]]
      yield a.slice()
      c[i]++
      i = 0
    } else {
      c[i] = 0
      i++
    }
  }
}

function seeded(seed) {
  let s = seed >>> 0
  return () => {
    s = (Math.imul(s, 1664525) + 1013904223) >>> 0
    return s / 4294967296
  }
}

/** Tries orders of the nodes in every layer; keeps the best routed result in graph.layers. */
function searchOrder(graph, opts) {
  let best = evaluate(graph, opts)
  const rand = seeded(20261119)
  const fact = (n) => (n <= 1 ? 1 : n * fact(n - 1))
  const combos = graph.layers.reduce((p, l) => p * fact(l.length), 1)
  if (combos <= 40000) {
    // Small enough to try every combination of orders in all layers at once.
    const bases = graph.layers.map((l) => l.slice())
    let bestScore = best.score
    let bestLayers = bases
    const walk = (k) => {
      if (k === bases.length) {
        const r = evaluate(graph, opts)
        if (r.score < bestScore - 1e-6) {
          bestScore = r.score
          bestLayers = graph.layers.map((l) => l.slice())
        }
        return
      }
      if (bases[k].length < 2) {
        graph.layers[k] = bases[k]
        walk(k + 1)
        return
      }
      for (const order of permutations(bases[k])) {
        graph.layers[k] = order
        walk(k + 1)
      }
    }
    walk(0)
    graph.layers = bestLayers
  } else {
    for (let sweep = 0; sweep < 4; sweep++) {
      const sweepStart = best.score
      for (let k = 0; k < graph.layers.length; k++) {
        const base = graph.layers[k].slice()
        if (base.length < 2) continue
        let bestOrder = base
        let bestScore = best.score
        const tryOrder = (order) => {
          graph.layers[k] = order
          const r = evaluate(graph, opts)
          if (r.score < bestScore - 1e-6) {
            bestScore = r.score
            bestOrder = order.slice()
          }
        }
        if (base.length <= 6) {
          for (const order of permutations(base)) tryOrder(order)
        } else {
          // Large layer: move one node at a time to the best position, round after round, until nothing improves.
          for (let round = 0; round < (opts.climbRounds ?? 8); round++) {
            let moved = false
            for (let i = 0; i < bestOrder.length; i++) {
              let bestJ = -1
              let bestHere = bestScore
              for (let j = 0; j < bestOrder.length; j++) {
                if (j === i || (opts.moveWindow && Math.abs(j - i) > opts.moveWindow)) continue
                const order = bestOrder.slice()
                const [n] = order.splice(i, 1)
                order.splice(j, 0, n)
                graph.layers[k] = order
                const r = evaluate(graph, opts)
                if (r.score < bestHere - 1e-6) { bestHere = r.score; bestJ = j }
              }
              if (bestJ >= 0) {
                const order = bestOrder.slice()
                const [n] = order.splice(i, 1)
                order.splice(bestJ, 0, n)
                bestOrder = order
                bestScore = bestHere
                moved = true
              }
            }
            if (!moved) break
          }
        }
        graph.layers[k] = bestOrder
        best = evaluate(graph, opts)
      }
      if (best.score >= sweepStart - 1e-6) break
    }
  }
  return evaluate(graph, opts)
}

function solve(diagram, opts, minLayer) {
  const graph = buildGraph(diagram, opts, minLayer)
  const final = searchOrder(graph, opts)
  return { graph, final, minLayer }
}

/**
 * Orthogonal layout. Returns { nodes: Map id -> {x,y,w,h}, routes: Map linkIndex -> {points, caption},
 * columns: [{left,right,layer,hasUseCase}], crossings, why } in local coordinates (x from 0; y centred on 0).
 * When the best order still leaves a crossing, it also tries pushing one use case one column to the right
 * (a ring around a shared step needs this: two functions that both include the same two steps).
 */
export function orthoLayout(diagram, opts) {
  let best = solve(diagram, opts, new Map())
  for (let round = 0; round < 3 && best.final.score >= CROSS_COST; round++) {
    let improved = null
    for (const node of best.graph.nodes) {
      if (node.kind !== "uc") continue
      const trial = new Map(best.minLayer).set(node.id, node.layer + 1)
      const r = solve(diagram, opts, trial)
      if (r.final.score < (improved ?? best).final.score - 1e-6) improved = r
    }
    if (!improved) break
    best = improved
  }
  const { graph, final } = best
  const nodes = new Map()
  for (const n of graph.nodes) if (n.kind !== "dummy") nodes.set(n.id, { x: n.x, y: n.y, w: n.w, h: n.h })
  const columns = final.geo.colLeft.map((left, layer) => ({
    layer,
    left,
    right: left + final.geo.colW[layer],
    hasUseCase: graph.layers[layer].some((n) => n.kind === "uc"),
  }))
  const crossings = Math.floor(final.score / CROSS_COST)
  return { nodes, routes: final.geo.routes, columns, crossings, why: final.geo.why, flipped: new Set(graph.edges.filter((e) => e.flipped).map((e) => e.index)) }
}

/** Moves a layout by (dx, dy), routes and captions included. */
export function translate(layout, dx, dy) {
  for (const n of layout.nodes.values()) {
    n.x += dx
    n.y += dy
  }
  for (const r of layout.routes.values()) {
    for (const p of r.points) {
      p.x += dx
      p.y += dy
    }
    if (r.caption) {
      r.caption.x += dx
      r.caption.y += dy
    }
  }
  for (const c of layout.columns) {
    c.left += dx
    c.right += dx
  }
}

/**
 * Layout for boxes joined by foreign keys (ER and class diagrams). boxes: [{id, w, h}], fks: [{parent, child}].
 * Returns { nodes: Map id -> {x,y,w,h}, routes: Map fkIndex -> {points, flipped}, crossings }. A route runs from the parent to the
 * child unless `flipped` (the key closes a cycle), then it runs from the child to the parent. A key from a table to itself is drawn
 * as a small loop on the right side. Coordinates start at (margin, margin).
 */
export function orthoLayoutBoxes(boxes, fks, opts = {}) {
  const margin = opts.margin ?? 40
  const selfLoops = new Map()
  const graphFks = []
  const origin = []
  fks.forEach((f, i) => {
    if (f.parent === f.child) selfLoops.set(f.parent, [...(selfLoops.get(f.parent) ?? []), i])
    else {
      origin.push(i)
      graphFks.push({ parent: f.parent, child: f.child })
    }
  })
  const laid = orthoLayout({ boxes, fks: graphFks }, { actorW: 0, actorH: 0, actorLabelW: () => 0, ucSize: () => ({ w: 0, h: 0 }), boundary: false, sysPadX: 0, climbRounds: 3, moveWindow: 6, ...opts })
  let minX = Infinity
  let minY = Infinity
  for (const n of laid.nodes.values()) {
    minX = Math.min(minX, n.x)
    minY = Math.min(minY, n.y)
  }
  for (const r of laid.routes.values()) for (const p of r.points) {
    minX = Math.min(minX, p.x)
    minY = Math.min(minY, p.y)
  }
  translate(laid, margin - minX, margin - minY)
  const routes = new Map()
  for (const [gi, r] of laid.routes) routes.set(origin[gi], { points: r.points, flipped: laid.flipped.has(gi) })
  for (const [id, list] of selfLoops) {
    const n = laid.nodes.get(id)
    list.forEach((fi, k) => {
      const y0 = Math.round(n.y + 20 + k * 26)
      routes.set(fi, { points: [{ x: n.x + n.w, y: y0 }, { x: n.x + n.w + 26, y: y0 }, { x: n.x + n.w + 26, y: y0 + 16 }, { x: n.x + n.w, y: y0 + 16 }], flipped: false })
    })
  }
  return { nodes: laid.nodes, routes, crossings: laid.crossings }
}
