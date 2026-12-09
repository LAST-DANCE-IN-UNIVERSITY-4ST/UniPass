/**
 * Standards lint for a diagram spec. Runs before Visual Paradigm is called and never
 * touches the export flow. Rules come from UML 2.5.1 and the PTIT thesis template
 * (template.md). `error` stops the run, `warn` is printed and stops only with --strict.
 */

const MAX_USE_CASES = 12
const MAX_NAME_WORDS = 7
const MAX_SEQ_STEPS = 15
const MAX_SEQ_PARTICIPANTS = 8
const MAX_FRAGMENT_DEPTH = 2
const KIND_RANK = { actor: 0, lifeline: 1, boundary: 1, control: 2, entity: 3 }
const WHOLE_MULTS = new Set(["1", "0..1"])
const CODE_LIKE = /^[A-Z][A-Z0-9_]{2,}$/
const UC_CODE = /\bUC[-_ ]?\d+/i

function words(text) {
  return String(text).trim().split(/\s+/).filter(Boolean).length
}

function lintUseCase(d, add) {
  const actors = d.actors ?? []
  const useCases = d.useCases ?? []
  const links = d.links ?? []
  const overview = Boolean(d.system)
  const actorIds = new Set(actors.map((a) => a.id))
  const ucIds = new Set(useCases.map((u) => u.id))
  const byId = new Map([...actors, ...useCases].map((x) => [x.id, x]))

  for (const link of links) {
    for (const end of [link.from, link.to]) {
      if (!byId.has(end)) add("error", `link ${link.type} ${link.from} -> ${link.to}: "${end}" is not an actor or use case`)
    }
    if (link.from === link.to) add("error", `link ${link.type}: "${link.from}" links to itself`)
    const fromActor = actorIds.has(link.from)
    const toActor = actorIds.has(link.to)
    if (link.type === "association" && !(fromActor !== toActor)) add("error", `association ${link.from} - ${link.to} must join one actor and one use case`)
    if (link.type === "generalization" && fromActor !== toActor) add("error", `generalization ${link.from} -> ${link.to}: join two actors or two use cases, never one of each`)
    if ((link.type === "include" || link.type === "extend") && (fromActor || toActor)) add("error", `${link.type} ${link.from} -> ${link.to}: include/extend join two use cases, never an actor`)
    if (link.type === "extend" && !link.point) add("warn", `extend ${link.from} -> ${link.to} names no extension point; UML needs the condition point on the base use case`)
  }

  // UML 2.5.1 use case relations. A use case and its own ancestor or descendant (generalization) are one concept at two levels:
  // include or extend between them is wrong. The same pair is never both included and extended.
  const parentsOf = new Map()
  for (const l of links) if (l.type === "generalization" && ucIds.has(l.from) && ucIds.has(l.to)) parentsOf.set(l.from, [...(parentsOf.get(l.from) ?? []), l.to])
  const ancestors = (id, seenIds = new Set()) => {
    for (const p of parentsOf.get(id) ?? []) if (!seenIds.has(p)) { seenIds.add(p); ancestors(p, seenIds) }
    return seenIds
  }
  for (const l of links) {
    if (l.type !== "include" && l.type !== "extend") continue
    if (ancestors(l.from).has(l.to) || ancestors(l.to).has(l.from)) add("error", `${l.type} ${l.from} -> ${l.to}: one of them is a generalization ancestor of the other; a use case cannot include or extend its own parent or child`)
  }
  const pairKinds = new Map()
  for (const l of links) if (l.type === "include" || l.type === "extend") pairKinds.set([l.from, l.to].sort().join("|"), new Set([...(pairKinds.get([l.from, l.to].sort().join("|")) ?? []), l.type]))
  for (const [pair, kinds] of pairKinds) if (kinds.size > 1) add("error", `${pair.replace("|", " and ")} are linked by both include and extend`)
  // Every extend names the condition (its extension point) and the base lists it; an include never carries one.
  for (const l of links) if (l.type === "include" && l.point) add("error", `include ${l.from} -> ${l.to} carries an extension point; only extend does`)
  // An actor never links to the same use case twice, and a generalization child never has its own actor line.
  const assoc = new Set()
  for (const l of links) if (l.type === "association") {
    const key = `${l.from}|${l.to}`
    if (assoc.has(key)) add("error", `actor ${l.from} is linked to ${l.to} twice`)
    assoc.add(key)
  }

  // Direction: a base never extends its own extension, and include/extend never loop.
  const edges = new Map()
  for (const l of links) if (l.type === "include" || l.type === "extend") edges.set(`${l.from}>${l.to}`, l.type)
  for (const [key, type] of edges) {
    const [a, b] = key.split(">")
    const back = edges.get(`${b}>${a}`)
    if (back) add("error", `${a} and ${b} point at each other (${type} + ${back}); fix the direction`)
  }
  const seen = new Set()
  for (const l of links) {
    const key = `${l.type}|${l.from}|${l.to}|${l.point ?? ""}`
    if (seen.has(key)) add("warn", `duplicate link ${l.type} ${l.from} -> ${l.to}`)
    seen.add(key)
  }

  // A parent use case stands for at least two children; one child is a rename, not a generalization.
  const kids = new Map()
  for (const l of links) if (l.type === "generalization" && ucIds.has(l.to)) kids.set(l.to, (kids.get(l.to) ?? 0) + 1)
  for (const [parent, n] of kids) if (n < 2) add("warn", `parent use case "${byId.get(parent).name}" has one child; a generalization groups at least two similar use cases`)

  // Detail diagram (no system box): the actor links only to the main use case (the parent). Its functions are children
  // (generalization arrows into the parent); the parent holds the include and extend lines. (Decision of the human, UNI-96.)
  if (!overview) {
    const children = new Set(links.filter((l) => l.type === "generalization" && ucIds.has(l.from)).map((l) => l.from))
    for (const l of links) {
      if (l.type === "association" && children.has(l.to)) add("error", `actor "${byId.get(l.from)?.name}" links to the child use case "${byId.get(l.to).name}"; link the actor to its parent only and make this one a generalization of the parent`)
    }
    for (const a of actors) {
      const targets = links.filter((l) => l.type === "association" && l.from === a.id)
      if (targets.length > 1) add("warn", `actor "${a.name}" links to ${targets.length} use cases; a detail diagram has one main use case (the parent) and the actor links only to it`)
    }
  }

  // Every element is connected.
  const linked = new Set(links.flatMap((l) => [l.from, l.to]))
  for (const a of actors) if (!linked.has(a.id)) add("warn", `actor "${a.name}" has no link`)
  for (const u of useCases) if (!linked.has(u.id)) add("warn", `use case "${u.name}" has no link`)

  // Every use case is reachable from an actor through association, include or extend.
  const adj = new Map()
  for (const l of links) {
    if (l.type === "generalization" && actorIds.has(l.from)) continue
    for (const [x, y] of [[l.from, l.to], [l.to, l.from]]) adj.set(x, [...(adj.get(x) ?? []), y])
  }
  const reach = new Set()
  const queue = actors.map((a) => a.id)
  queue.forEach((id) => reach.add(id))
  while (queue.length) {
    const id = queue.shift()
    for (const next of adj.get(id) ?? []) if (!reach.has(next)) { reach.add(next); queue.push(next) }
  }
  for (const u of useCases) if (linked.has(u.id) && !reach.has(u.id)) add("warn", `use case "${u.name}" cannot be reached from any actor`)

  // Shape of the figure.
  if (overview) {
    if (actors.length < 2) add("warn", "overview diagram has fewer than 2 actors; check that external systems are drawn as actors")
  } else {
    if (actors.length > 2) add("warn", `detail diagram has ${actors.length} actors; the template uses one, sometimes two`)
    const entry = links.some((l) => l.type === "association")
    if (!entry) add("warn", "detail diagram has no association from an actor to an entry use case")
  }
  if (useCases.length > MAX_USE_CASES) add("warn", `${useCases.length} use cases; above ${MAX_USE_CASES} the figure is hard to read, split by actor or subsystem`)
  const names = new Map()
  for (const u of useCases) names.set(norm(u.name), (names.get(norm(u.name)) ?? 0) + 1)
  for (const [name, n] of names) if (n > 1) add("warn", `use case "${name}" appears ${n} times; merge similar use cases into one`)
  for (const u of useCases) {
    if (words(u.name) > MAX_NAME_WORDS) add("warn", `use case "${u.name}" is longer than ${MAX_NAME_WORDS} words; use a short verb phrase`)
    if (UC_CODE.test(u.name)) add("warn", `use case "${u.name}" carries a code; put the code in the table, not in the ellipse`)
  }
  for (const a of actors) {
    if (CODE_LIKE.test(a.name)) add("warn", `actor "${a.name}" looks like a code; use the role name the reader knows`)
    if (/\d$/.test(a.name)) add("warn", `actor "${a.name}" ends with a digit; Visual Paradigm renames duplicates that way`)
  }
  // Extension points of a base should be backed by extends (the builder also refuses an unused one).
  for (const u of useCases) {
    for (const p of u.extensionPoints ?? []) {
      if (!links.some((l) => l.type === "extend" && l.to === u.id && l.point === p)) add("warn", `extension point "${p}" of "${u.name}" has no extend`)
    }
  }
  if (!ucIds.size) add("error", "no use case")
}

function walkSteps(steps, visit, depth = 0) {
  for (const step of steps) {
    if (step.fragment) {
      visit(step, depth)
      for (const op of step.operands ?? []) walkSteps(op.steps ?? [], visit, depth + 1)
    } else visit(step, depth)
  }
}

function lintSequence(d, add) {
  const participants = d.participants ?? []
  const steps = d.steps ?? []
  const byId = new Map(participants.map((p) => [p.id, p]))
  const kind = (id) => byId.get(id)?.kind ?? "lifeline"

  if (participants.length > MAX_SEQ_PARTICIPANTS) add("warn", `${participants.length} lifelines; above ${MAX_SEQ_PARTICIPANTS} split the flow into two diagrams`)
  if (participants[0] && kind(participants[0].id) !== "actor") add("warn", "the first lifeline should be the user (kind actor)")

  const plain = participants.filter((p) => !p.kind || p.kind === "lifeline")
  if (plain.length) add("warn", `lifelines without a kind: ${plain.map((p) => p.name).join(", ")}; use boundary (screen), control (controller, service, repository) or entity (domain object)`)
  const hasLayer = participants.some((p) => ["boundary", "control", "entity"].includes(p.kind))
  if (hasLayer) {
    // actor -> boundary -> control -> entity; an external system (actor) may stand last.
    let rank = 0
    participants.forEach((p, i) => {
      const r = KIND_RANK[p.kind ?? "lifeline"]
      const lastExternal = p.kind === "actor" && i > 0
      if (!lastExternal && r < rank) add("warn", `lifeline "${p.name}" (${p.kind}) stands after a deeper layer; order is actor, boundary, control, entity, external system`)
      if (!lastExternal) rank = Math.max(rank, r)
    })
    participants.forEach((p, i) => {
      if (p.kind === "actor" && i > 0 && i < participants.length - 1 && participants.slice(i + 1).some((q) => q.kind !== "actor")) {
        add("warn", `external system "${p.name}" should stand rightmost`)
      }
    })
  }

  let count = 0
  const calls = new Map()
  const returns = new Map()
  const lastMsg = { value: null }
  walkSteps(steps, (step, depth) => {
    if (step.fragment) {
      if (depth + 1 > MAX_FRAGMENT_DEPTH) add("warn", `fragment "${step.fragment}" nests deeper than ${MAX_FRAGMENT_DEPTH}; split the flow`)
      const ops = step.operands ?? []
      if (step.fragment === "alt") {
        if (ops.length < 2) add("warn", "alt fragment has a single branch; use opt")
        ops.forEach((op, i) => {
          if (!op.guard) add("warn", "alt branch without a guard")
          if (i === ops.length - 1 && ops.length > 1 && op.guard && op.guard !== "else") add("warn", `last alt branch "${op.guard}" should be "else" or the branch set may be incomplete`)
        })
      }
      if (step.fragment === "opt" && ops.length > 1) add("warn", "opt fragment has several branches; use alt")
      if (["opt", "loop", "break", "critical"].includes(step.fragment) && ops.some((op) => !op.guard)) add("warn", `${step.fragment} fragment without a guard`)
      return
    }
    if (step.note) return
    if (!step.text || !String(step.text).trim()) add("error", `message ${step.from} -> ${step.to} has no text`)
    count += 1
    lastMsg.value = step
    if (step.from === step.to) return
    const key = `${step.from}|${step.to}`
    if ((step.type ?? "call") === "return") {
      if (!(calls.get(`${step.to}|${step.from}`) > 0)) add("warn", `return "${step.text}" (${step.from} -> ${step.to}) answers no earlier call`)
      returns.set(`${step.to}|${step.from}`, (returns.get(`${step.to}|${step.from}`) ?? 0) + 1)
    } else calls.set(key, (calls.get(key) ?? 0) + 1)
  })
  if (count > MAX_SEQ_STEPS) add("warn", `${count} messages; above ${MAX_SEQ_STEPS} split the flow into two diagrams`)
  for (const [key, n] of calls) {
    const [from, to] = key.split("|")
    if (kind(to) === "actor" && to !== participants[0]?.id) continue
    if (kind(from) !== "actor" && kind(to) !== "actor" && !(returns.get(key) > 0) && kind(to) !== "boundary") {
      add("warn", `${n} call(s) ${byId.get(from)?.name} -> ${byId.get(to)?.name} have no return; add a return message for every call that returns data`)
    }
  }
  if (lastMsg.value && participants[0]?.kind === "actor" && lastMsg.value.to !== participants[0].id) {
    add("warn", "the last message should go back to the user so the diagram shows the result on screen")
  }
}

function lintClass(d, add) {
  const classes = d.classes ?? []
  const relations = d.relations ?? []
  const ids = new Set(classes.map((c) => c.id))
  for (const c of classes) {
    if (!/^[A-Z][A-Za-z0-9]*$/.test(c.name)) add("warn", `class "${c.name}" is not UpperCamelCase`)
    for (const a of c.attributes ?? []) if (!/^[-+#~]/.test(a)) add("warn", `attribute "${a}" of ${c.name} has no visibility (- + # ~)`)
    if ((c.operations ?? []).length) add("warn", `class ${c.name} has operations; the analysis-stage entity diagram has attributes only`)
  }
  for (const r of relations) {
    for (const end of [r.from, r.to]) if (!ids.has(end)) add("error", `relation ${r.from} -> ${r.to}: "${end}" is not a class`)
    if (r.from === r.to) continue
    const type = r.type ?? "association"
    if (type === "association" && (!r.fromMult || !r.toMult)) add("warn", `association ${r.from} - ${r.to} lacks a multiplicity on one end`)
    if ((type === "composition" || type === "aggregation") && (!r.fromMult || !r.toMult)) add("warn", `${type} ${r.from} -> ${r.to} lacks multiplicities`)
    if ((type === "composition" || type === "aggregation") && r.fromMult && !WHOLE_MULTS.has(r.fromMult)) add("warn", `${type} whole ${r.from} has multiplicity ${r.fromMult}; the whole is 1 or 0..1`)
  }
  const used = new Set(relations.flatMap((r) => [r.from, r.to, r.via].filter(Boolean)))
  for (const c of classes) if (classes.length > 1 && !used.has(c.id)) add("warn", `class ${c.name} has no relation`)
}

const FLAGS = new Set(["PK", "FK", "U", "NULL"])
function columnInfo(col) {
  if (typeof col === "object") return { name: col.name, type: col.type ?? "", pk: Boolean(col.pk), fk: Boolean(col.fk), nullable: Boolean(col.nullable) }
  const parts = String(col).trim().split(/\s+/)
  const flags = parts.filter((p) => FLAGS.has(p))
  const rest = parts.filter((p) => !FLAGS.has(p))
  return { name: rest[0], type: rest.slice(1).join(" "), pk: flags.includes("PK"), fk: flags.includes("FK"), nullable: flags.includes("NULL") }
}

function lintErd(d, add) {
  const tables = d.tables ?? []
  const relations = d.relations ?? []
  const ids = new Set(tables.map((t) => t.id))
  const fkCount = new Map()
  for (const r of relations) {
    for (const end of [r.child, r.parent]) if (!ids.has(end)) add("error", `relation ${r.child} -> ${r.parent}: "${end}" is not a table`)
    fkCount.set(r.child, (fkCount.get(r.child) ?? 0) + 1)
  }
  for (const t of tables) {
    const cols = (t.columns ?? []).map(columnInfo)
    if (!cols.some((c) => c.pk)) add("warn", `table ${t.name} has no PK column`)
    if (!/^tbl[A-Z]/.test(t.name)) add("warn", `table ${t.name} does not follow the tblPascalCase name of docs/database/`)
    for (const c of cols) {
      if (!c.type && typeof t.columns?.[0] === "string") add("warn", `column ${t.name}.${c.name} has no type`)
      if (/^varchar$|^char$/i.test(c.type)) add("warn", `column ${t.name}.${c.name} is ${c.type} without a length`)
      if (c.pk && c.nullable) add("error", `column ${t.name}.${c.name} is PK and NULL`)
    }
    const fks = cols.filter((c) => c.fk).length
    if (fks > (fkCount.get(t.id) ?? 0)) add("warn", `table ${t.name} marks ${fks} FK column(s) but has ${fkCount.get(t.id) ?? 0} relation line(s); draw every FK`)
    if ((fkCount.get(t.id) ?? 0) > fks && fks > 0) add("warn", `table ${t.name} has more relation lines than FK columns`)
  }
  const used = new Set(relations.flatMap((r) => [r.child, r.parent]))
  for (const t of tables) if (tables.length > 1 && !used.has(t.id)) add("warn", `table ${t.name} has no relation line`)
}

/** Layered component diagram: every element is reachable by a line, an actor only uses, nothing floats. */
function lintComponent(d, add) {
  const frames = d.frames ?? []
  const items = frames.flatMap((f) => f.items ?? [])
  const kind = new Map([...frames.map((f) => [f.id, "frame"]), ...items.map((it) => [it.id, it.kind ?? "component"])])
  const linked = new Set((d.links ?? []).flatMap((l) => [l.from, l.to]))
  for (const l of d.links ?? []) {
    if (!kind.has(l.from) || !kind.has(l.to)) add("error", `link ${l.from} -> ${l.to} uses an unknown id`)
    if (kind.get(l.to) === "actor") add("warn", `link ${l.from} -> ${l.to} ends at an actor; a dependency points from the user of a service to the service`)
    if ((l.label ?? "").length > 40) add("warn", `link ${l.from} -> ${l.to}: label longer than 40 characters, shorten it or break it with \\n`)
  }
  for (const it of items) {
    if ((it.kind ?? "component") !== "note" && !linked.has(it.id) && !frames.some((f) => linked.has(f.id) && (f.items ?? []).includes(it))) {
      add("warn", `"${it.name}" has no line and its frame has none either; say why it is on the picture or remove it`)
    }
  }
  const rows = new Set(frames.map((f, i) => (Number.isInteger(f.row) ? f.row : i)))
  const rowOf = new Map()
  frames.forEach((f, i) => {
    const r = Number.isInteger(f.row) ? f.row : i
    rowOf.set(f.id, r)
    for (const it of f.items ?? []) rowOf.set(it.id, r)
  })
  const sorted = [...rows].sort((a, b) => a - b)
  for (const l of d.links ?? []) {
    const gap = Math.abs(sorted.indexOf(rowOf.get(l.from)) - sorted.indexOf(rowOf.get(l.to)))
    if (gap > 1) add("warn", `link ${l.from} -> ${l.to} skips ${gap - 1} row(s) and may cross a frame; put the two frames in neighbouring rows`)
  }
  if (items.length > 20) add("warn", `${items.length} items in one diagram; split it`)
}

const LINTERS = { usecase: lintUseCase, sequence: lintSequence, class: lintClass, erd: lintErd, component: lintComponent }

const norm = (text) => String(text).trim().toLowerCase().replace(/\s+/g, " ")

/** Detail diagrams are extracted from the overview: same actors, and the function is one of its use cases. */
function lintOverviewVsDetail(spec, addFor) {
  const useCaseDiagrams = (spec.diagrams ?? []).filter((d) => (d.type ?? "usecase") === "usecase")
  const overview = useCaseDiagrams.find((d) => d.system)
  if (!overview) return
  const actorNames = new Set((overview.actors ?? []).map((a) => norm(a.name)))
  const ucNames = new Set((overview.useCases ?? []).map((u) => norm(u.name)))
  for (const d of useCaseDiagrams) {
    if (d === overview || d.system) continue
    const add = addFor(d)
    for (const a of d.actors ?? []) if (!actorNames.has(norm(a.name))) add("warn", `actor "${a.name}" is not in the overview diagram; extract the detail from the overview or add the actor there`)
    // The main (parent) use case of a detail diagram keeps the name of the overview use case it breaks down.
    const main = (d.useCases ?? []).filter((u) => (d.links ?? []).some((l) => l.type === "generalization" && l.to === u.id))
    const candidates = main.length ? main : d.useCases ?? []
    if (!candidates.some((u) => ucNames.has(norm(u.name)))) add("warn", "no use case of this detail diagram has the name of an overview use case; the detail is the overview function broken down, keep the name")
  }
}

/** Returns { errors: string[], warnings: string[] } for the whole spec. */
export function lintSpec(spec) {
  const errors = []
  const warnings = []
  for (const diagram of spec.diagrams ?? []) {
    const type = diagram.type ?? "usecase"
    const add = (level, message) => (level === "error" ? errors : warnings).push(`[${diagram.id}] ${message}`)
    LINTERS[type]?.(diagram, add)
  }
  lintOverviewVsDetail(spec, (diagram) => (level, message) => (level === "error" ? errors : warnings).push(`[${diagram.id}] ${message}`))
  return { errors, warnings }
}
