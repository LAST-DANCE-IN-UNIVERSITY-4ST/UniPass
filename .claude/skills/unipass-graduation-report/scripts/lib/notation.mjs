/**
 * Notation rules from the Visual Paradigm guides (see reference.md, "Notation rules and sources").
 * Each check says which rule it enforces. ERROR = the diagram breaks a stated rule or cannot be read;
 * WARN = a habit the guides recommend.
 */

const VISIBILITY = /^[-+#~]\s*/
const ATTRIBUTE = /^[-+#~]\s*\w+\s*:\s*\S/
const OPERATION = /^[-+#~]\s*\w+\s*\(.*\)(\s*:\s*\S.*)?$/
const MULTIPLICITY_NEEDED = new Set(["association", "aggregation", "composition"])
const RESERVED_COLUMN = new Set(["user", "order", "group", "table", "select", "from", "where", "check", "default", "primary", "references", "column", "limit", "offset", "grant", "analyse", "analyze"])

function flatten(steps, out = []) {
  for (const step of steps ?? []) {
    if (step.fragment) for (const operand of step.operands ?? []) flatten(operand.steps, out)
    else out.push(step)
  }
  return out
}

function lintUseCase(d, report) {
  const where = `use case "${d.id}"`
  const ids = new Map([...(d.actors ?? []).map((a) => [a.id, "actor"]), ...(d.useCases ?? []).map((u) => [u.id, "usecase"])])
  const connected = new Set()
  for (const link of d.links ?? []) {
    connected.add(link.from)
    connected.add(link.to)
    const from = ids.get(link.from)
    const to = ids.get(link.to)
    if (link.type === "association" && !(from === "actor" && to === "usecase") && !(from === "usecase" && to === "actor")) {
      report.error(where, `association ${link.from} -> ${link.to}: a communication link joins an actor and a use case`)
    }
    if ((link.type === "include" || link.type === "extend") && !(from === "usecase" && to === "usecase")) {
      report.error(where, `${link.type} ${link.from} -> ${link.to}: include and extend join two use cases`)
    }
    if (link.type === "generalization" && from !== to) report.error(where, `generalization ${link.from} -> ${link.to}: both ends must be the same kind (two actors or two use cases)`)
  }
  for (const actor of d.actors ?? []) {
    if (!connected.has(actor.id)) report.error(where, `actor "${actor.name}" is connected to no use case (each actor needs at least one)`)
  }
  for (const uc of d.useCases ?? []) {
    if (!connected.has(uc.id)) report.warn(where, `use case "${uc.name}" is connected to nothing`)
  }
  if ((d.useCases ?? []).length > 20) report.warn(where, `${d.useCases.length} use cases: more than about 20 suggests the diagram should be split by module`)
  if (!d.system && (d.actors ?? []).length > 2) report.warn(where, "a detail diagram normally has one actor, sometimes two (template)")
}

function lintClass(d, report) {
  const where = `class "${d.id}"`
  const ids = new Set((d.classes ?? []).map((c) => c.id))
  for (const c of d.classes ?? []) {
    for (const a of c.attributes ?? []) {
      if (!VISIBILITY.test(a)) report.error(where, `${c.name}: attribute "${a}" has no visibility symbol (+ - # ~)`)
      else if (!ATTRIBUTE.test(a)) report.error(where, `${c.name}: attribute "${a}" must read "-name: Type"`)
    }
    for (const o of c.operations ?? []) {
      if (!VISIBILITY.test(o)) report.error(where, `${c.name}: operation "${o}" has no visibility symbol`)
      else if (!OPERATION.test(o)) report.error(where, `${c.name}: operation "${o}" must read "+name(param: Type): Return"`)
    }
  }
  for (const r of d.relations ?? []) {
    const type = r.type ?? "association"
    if (MULTIPLICITY_NEEDED.has(type) && (!r.fromMult || !r.toMult)) report.warn(where, `${type} ${r.from} -> ${r.to}: give both multiplicities (one-to-many etc.)`)
    if (type === "association" && !r.name && !r.fromMult && !r.toMult) report.warn(where, `association ${r.from} -> ${r.to}: no name and no multiplicity`)
    if (r.from === r.to && type !== "association") report.warn(where, `${type} of ${r.from} to itself`)
  }
  const parents = new Map()
  for (const r of (d.relations ?? []).filter((x) => x.type === "generalization")) parents.set(r.from, r.to)
  for (const start of parents.keys()) {
    const seen = new Set()
    for (let cur = start; cur; cur = parents.get(cur)) {
      if (seen.has(cur)) {
        report.error(where, `generalization cycle through ${cur}`)
        break
      }
      seen.add(cur)
    }
  }
  const linked = new Set((d.relations ?? []).flatMap((r) => [r.from, r.to, r.via].filter(Boolean)))
  for (const id of ids) if (!linked.has(id)) report.warn(where, `class ${id} has no relation`)
}

function lintSequence(d, report) {
  const where = `sequence "${d.id}"`
  const kind = new Map((d.participants ?? []).map((p) => [p.id, p.kind ?? "lifeline"]))
  const check = (steps) => {
    for (const s of steps ?? []) {
      if (!s.fragment) continue
      const operands = s.operands ?? []
      const need = s.fragment === "alt" ? "at least 2 operands" : "exactly 1 operand"
      if ((s.fragment === "alt" && operands.length < 2) || (["opt", "loop", "break", "critical"].includes(s.fragment) && operands.length !== 1)) {
        report.error(where, `fragment ${s.fragment} has ${operands.length} operand(s), needs ${need}`)
      }
      operands.forEach((o, i) => {
        if (!String(o.guard ?? "").trim()) report.error(where, `fragment ${s.fragment}, operand ${i + 1}: empty guard`)
        if (s.fragment === "alt" && i === operands.length - 1 && operands.length > 1 && !/^else$/i.test(o.guard) && !/không|else|ngược/i.test(o.guard)) {
          report.warn(where, `alt: the last branch "${o.guard}" is not "else"; say what the remaining case is`)
        }
        check(o.steps)
      })
    }
  }
  check(d.steps)
  const flat = flatten(d.steps).filter((s) => s.from)
  const pending = new Map()
  for (const s of flat) {
    if (s.type === "return") {
      const key = `${s.from}>${s.to}`
      if (pending.get(key) > 0) pending.set(key, pending.get(key) - 1)
    } else if (s.from !== s.to && kind.get(s.to) !== "actor") {
      const key = `${s.to}>${s.from}`
      pending.set(key, (pending.get(key) ?? 0) + 1)
    }
  }
  for (const [key, count] of pending) {
    if (count > 0) {
      const [callee, caller] = key.split(">")
      report.warn(where, `${count} call(s) from ${caller} to ${callee} have no return message (a call that returns data needs one)`)
    }
  }
  const used = new Set(flat.flatMap((s) => [s.from, s.to]))
  for (const p of d.participants ?? []) if (!used.has(p.id)) report.warn(where, `participant ${p.name} sends or receives no message`)
  const first = new Map()
  flat.forEach((s, i) => {
    for (const id of [s.from, s.to]) if (!first.has(id)) first.set(id, i)
  })
  const order = (d.participants ?? []).map((p) => first.get(p.id)).filter((v) => v !== undefined)
  if (order.some((v, i) => i > 0 && v < order[i - 1])) report.warn(where, "participants are not placed left to right in the order they first take part")
  if (flat.length > 25) report.warn(where, `${flat.length} messages: split the flow into several diagrams or use a ref fragment`)
}

function lintErd(d, report) {
  const where = `ERD "${d.id}"`
  const byId = new Map((d.tables ?? []).map((t) => [t.id, t]))
  for (const t of d.tables ?? []) {
    const cols = (t.columns ?? []).map((c) => (typeof c === "object" ? { name: c.name, pk: c.pk } : { name: String(c).split(/\s+/)[0], pk: /\bPK\b/i.test(String(c)) }))
    if (!cols.some((c) => c.pk)) report.error(where, `${t.name}: no primary key (every entity has one)`)
    for (const c of cols) if (RESERVED_COLUMN.has(c.name.toLowerCase())) report.warn(where, `${t.name}.${c.name}: reserved word as a column name`)
  }
  for (const r of d.relations ?? []) {
    if (!byId.has(r.child) || !byId.has(r.parent)) report.error(where, `relation ${r.child} -> ${r.parent} names an unknown table`)
  }
  const linked = new Set((d.relations ?? []).flatMap((r) => [r.child, r.parent]))
  for (const t of d.tables ?? []) if (!linked.has(t.id)) report.warn(where, `${t.name} has no relation line`)
}

export function lintNotation(diagram, report) {
  const type = diagram.type ?? "usecase"
  if (type === "usecase") lintUseCase(diagram, report)
  else if (type === "class") lintClass(diagram, report)
  else if (type === "sequence") lintSequence(diagram, report)
  else if (type === "erd") lintErd(diagram, report)
}
