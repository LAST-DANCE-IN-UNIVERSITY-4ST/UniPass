// Class diagram relation lines (3.3.1). Every foreign key is one association line, except the arrows of Hình 3.26 listed in
// references/cls-relations.json: composition and aggregation (diamond at the whole) and the many-to-many split through a junction class.
import { readFileSync } from "node:fs"

export function loadClsRelations(file) {
  return JSON.parse(readFileSync(file, "utf8"))
}

/**
 * drawn: foreign keys {child, parent, column, nullable}; className/camel name the classes and columns.
 * Returns Mermaid lines in the same order as the foreign keys, plus the extra lines that have no foreign key (Ride o-- TapEvent).
 */
export function classRelationLines(drawn, rels, className, camel) {
  const used = new Set()
  const lines = []
  const classes = new Set()
  const pairKind = (parent, child) => {
    for (const kind of ["composition", "aggregation"]) {
      const hit = rels[kind].find((r) => r.whole === parent && r.part === child && !r.noForeignKey)
      if (hit) return { kind, hit }
    }
    return null
  }
  const splitOf = (parent, child, column) => {
    const entry = rels.split.find((s) => s.junction === child)
    if (!entry) return false
    return entry.parents.some((p) => (typeof p === "string" ? p === parent : p.class === parent && p.column === column))
  }
  for (const f of drawn) {
    const parent = className(f.parent.name)
    const child = className(f.child.name)
    classes.add(parent)
    classes.add(child)
    const column = camel(f.column)
    const key = `${parent}|${child}`
    const found = pairKind(parent, child)
    if (found && !used.has(key)) {
      used.add(key)
      const op = found.kind === "composition" ? "*--" : "o--"
      const wholeMult = found.hit.wholeMult ?? "1"
      lines.push(`  ${parent} "${wholeMult}" ${op} "${found.hit.partMult}" ${child} : ${column}`)
    } else if (splitOf(parent, child, column)) {
      lines.push(`  ${parent} "${f.nullable ? "0..1" : "1"}" -- "0..*" ${child} : ${column}`)
    } else {
      // Every other foreign key is whole-part, never a plain arrow (VP class diagram: diamond at the parent). The rule reads only the
      // Flyway column: NOT NULL means the child cannot exist without the parent (composition, filled diamond); a nullable key means it
      // can (aggregation, hollow diamond). The JSON lists above win over this rule.
      if (f.nullable) lines.push(`  ${parent} "0..1" o-- "0..*" ${child} : ${column}`)
      else lines.push(`  ${parent} "1" *-- "0..*" ${child} : ${column}`)
    }
  }
  for (const r of rels.aggregation.filter((x) => x.noForeignKey)) {
    if (classes.has(r.whole) && classes.has(r.part)) lines.push(`  ${r.whole} "${r.wholeMult ?? "1"}" o-- "${r.partMult}" ${r.part} : ${r.label}`)
  }
  return lines
}
