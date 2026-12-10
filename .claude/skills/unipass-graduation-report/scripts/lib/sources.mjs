/**
 * Reads the facts a diagram must agree with: Flyway migrations (tables, columns, keys),
 * docs/api/openapi.json (endpoints), server Java files (classes, methods, entity fields)
 * and docs/specs (requirement codes). Plain Node, no package, works on Linux and Windows.
 */
import { existsSync, readFileSync, readdirSync, statSync } from "node:fs"
import { dirname, join, resolve } from "node:path"

export function findRepoRoot(from) {
  let dir = resolve(from)
  for (let i = 0; i < 12; i++) {
    if (existsSync(join(dir, "CLAUDE.md")) && existsSync(join(dir, "docs"))) return dir
    const up = dirname(dir)
    if (up === dir) break
    dir = up
  }
  throw new Error(`Repo root (CLAUDE.md + docs/) not found above ${from}`)
}

function walk(dir, accept, out = []) {
  if (!existsSync(dir)) return out
  for (const name of readdirSync(dir)) {
    if (name === "node_modules" || name === "target" || name === ".git") continue
    const full = join(dir, name)
    if (statSync(full).isDirectory()) walk(full, accept, out)
    else if (accept(full)) out.push(full)
  }
  return out
}

/** ---------- SQL ---------- */

const TYPE_ALIAS = {
  int: "integer", int4: "integer", int8: "bigint", int2: "smallint",
  "character varying": "varchar", character: "char", bool: "boolean",
  decimal: "numeric", float8: "double precision", float4: "real", timestamptz: "timestamptz",
}

/** "VARCHAR (32)" -> "varchar(32)"; "int8" -> "bigint". */
export function normalizeType(raw) {
  const text = String(raw).trim().toLowerCase().replace(/\s+/g, " ")
  const match = text.match(/^([a-z0-9_ ]+?)\s*(\(\s*\d+(?:\s*,\s*\d+)?\s*\))?$/)
  if (!match) return text
  const base = TYPE_ALIAS[match[1].trim()] ?? match[1].trim()
  return base + (match[2] ? match[2].replace(/\s+/g, "") : "")
}

function stripSql(sql) {
  return sql
    .replace(/\/\*[\s\S]*?\*\//g, " ")
    .replace(/--[^\n]*/g, " ")
    .replace(/\$\$[\s\S]*?\$\$/g, " ") // dynamic DO blocks are not read
}

function splitTop(text) {
  const parts = []
  let depth = 0
  let current = ""
  for (const ch of text) {
    if (ch === "(") depth++
    if (ch === ")") depth--
    if (ch === "," && depth === 0) {
      parts.push(current)
      current = ""
    } else current += ch
  }
  if (current.trim()) parts.push(current)
  return parts.map((p) => p.trim()).filter(Boolean)
}

function balanced(text, openAt) {
  let depth = 0
  for (let i = openAt; i < text.length; i++) {
    if (text[i] === "(") depth++
    if (text[i] === ")" && --depth === 0) return i
  }
  return -1
}

const COLUMN_STOP = /\s+(not\s+null|null|default|primary\s+key|references|check|unique|generated|constraint|collate)\b/i
const TABLE_CONSTRAINT = /^(constraint|primary|unique|foreign|check|like|exclude)\b/i

function parseColumnDef(def) {
  const name = def.match(/^"?([A-Za-z_][\w]*)"?\s+/)?.[1]
  if (!name) return null
  const rest = def.slice(def.indexOf(name) + name.length).trim()
  const stop = rest.search(COLUMN_STOP)
  const type = normalizeType(stop === -1 ? rest : rest.slice(0, stop))
  return {
    name,
    type,
    pk: /primary\s+key/i.test(rest),
    notNull: /not\s+null/i.test(rest) || /primary\s+key/i.test(rest),
    unique: /\bunique\b/i.test(rest),
    ref: rest.match(/references\s+"?(\w+)"?/i)?.[1]?.toLowerCase() ?? null,
  }
}

function table(db, name) {
  const key = name.toLowerCase()
  if (!db.tables.has(key)) db.tables.set(key, { name, columns: new Map(), pkColumns: new Set(), uniqueColumns: new Set() })
  return db.tables.get(key)
}

function applyTableConstraint(t, text) {
  const pk = text.match(/primary\s+key\s*\(([^)]*)\)/i)
  if (pk) for (const c of pk[1].split(",")) {
    const column = t.columns.get(c.trim().toLowerCase())
    if (column) {
      column.pk = true
      column.notNull = true
    }
    t.pkColumns.add(c.trim().toLowerCase())
  }
  const fk = text.match(/foreign\s+key\s*\(([^)]*)\)\s*references\s+"?(\w+)"?/i)
  if (fk) for (const c of fk[1].split(",")) {
    const column = t.columns.get(c.trim().toLowerCase())
    if (column) column.ref = fk[2].toLowerCase()
  }
  const uq = text.match(/(?:^|\s)unique\s*\(([^)]*)\)/i)
  if (uq && !uq[1].includes(",")) t.uniqueColumns.add(uq[1].trim().toLowerCase())
}

function addColumn(t, def) {
  const column = parseColumnDef(def)
  if (column) {
    t.columns.set(column.name.toLowerCase(), column)
    if (column.unique) t.uniqueColumns.add(column.name.toLowerCase())
  }
}

export function loadDatabase(root) {
  const dir = join(root, "server/src/main/resources/db/migration")
  const files = existsSync(dir) ? readdirSync(dir).filter((f) => /^V\d+__.*\.sql$/.test(f)).sort((a, b) => parseInt(a.slice(1)) - parseInt(b.slice(1))) : []
  const db = { tables: new Map(), files }
  for (const file of files) {
    const sql = stripSql(readFileSync(join(dir, file), "utf8"))
    for (const match of sql.matchAll(/create\s+table\s+(?:if\s+not\s+exists\s+)?"?(\w+)"?\s*\(/gi)) {
      const open = match.index + match[0].length - 1
      const close = balanced(sql, open)
      if (close === -1) continue
      const t = table(db, match[1])
      for (const part of splitTop(sql.slice(open + 1, close))) {
        if (TABLE_CONSTRAINT.test(part)) applyTableConstraint(t, part)
        else addColumn(t, part)
      }
    }
    for (const stmt of sql.split(";")) {
      const head = stmt.match(/^\s*alter\s+table\s+(?:only\s+)?(?:if\s+exists\s+)?"?(\w+)"?\s+([\s\S]*)$/i)
      if (!head || !db.tables.has(head[1].toLowerCase())) continue
      const t = table(db, head[1])
      for (const clause of splitTop(head[2])) {
        const add = clause.match(/^add\s+(?:column\s+)?(?:if\s+not\s+exists\s+)?([\s\S]+)$/i)
        const drop = clause.match(/^drop\s+column\s+(?:if\s+exists\s+)?"?(\w+)"?/i)
        if (drop) {
          t.columns.delete(drop[1].toLowerCase())
          continue
        }
        const alter = clause.match(/^alter\s+column\s+"?(\w+)"?\s+(.+)$/i)
        if (add && TABLE_CONSTRAINT.test(add[1])) applyTableConstraint(t, add[1])
        else if (add && /^add\s+primary/i.test(clause)) applyTableConstraint(t, add[1])
        else if (add) addColumn(t, add[1])
        else if (alter) {
          const column = t.columns.get(alter[1].toLowerCase())
          if (!column) continue
          const type = alter[2].match(/^(?:set\s+data\s+)?type\s+(.+?)(?:\s+using\b.*)?$/i)
          if (type) column.type = normalizeType(type[1])
          if (/^drop\s+not\s+null/i.test(alter[2])) column.notNull = false
          if (/^set\s+not\s+null/i.test(alter[2])) column.notNull = true
        }
      }
    }
    for (const gone of sql.matchAll(/drop\s+table\s+(?:if\s+exists\s+)?"?(\w+)"?/gi)) db.tables.delete(gone[1].toLowerCase())
    for (const index of sql.matchAll(/create\s+unique\s+index\s+\w+\s+on\s+"?(\w+)"?\s*\(\s*(\w+)\s*\)([^;]*)/gi)) {
      if (/\bwhere\b/i.test(index[3])) continue // a partial unique index (for example one ACTIVE card per account) is not a unique column
      db.tables.get(index[1].toLowerCase())?.uniqueColumns.add(index[2].toLowerCase())
    }
    // V48 adds DeletedAt to every existing table inside a DO block, which stripSql does not read: apply its documented effect.
    if (/deleted_at_and_audit_columns/i.test(file)) {
      for (const t of db.tables.values()) {
        if (!t.columns.has("deletedat")) t.columns.set("deletedat", { name: "DeletedAt", type: "timestamptz", pk: false, notNull: false, unique: false, ref: null })
      }
    }
  }
  return db
}

/** ---------- API ---------- */

function pathKey(path) {
  return path.split("?")[0].replace(/\{[^}]*\}|:[A-Za-z_]\w*/g, "{}").replace(/\/+$/, "") || "/"
}

export function loadApi(root) {
  const file = join(root, "docs/api/openapi.json")
  if (!existsSync(file)) return { routes: new Set(), loaded: false }
  const spec = JSON.parse(readFileSync(file, "utf8"))
  const routes = new Set()
  for (const [path, methods] of Object.entries(spec.paths ?? {})) {
    for (const method of Object.keys(methods)) routes.add(`${method.toUpperCase()} ${pathKey(path)}`)
  }
  return { routes, loaded: true }
}

export function hasRoute(api, method, path) {
  const key = pathKey(path)
  if (api.routes.has(`${method} ${key}`)) return true
  const withBase = key.startsWith("/api/") ? key : `/api/v1${key}`
  return api.routes.has(`${method} ${withBase}`)
}

/** ---------- Java and docs ---------- */

export function loadJava(root) {
  const files = new Map()
  for (const file of walk(join(root, "server/src/main/java"), (f) => f.endsWith(".java"))) {
    const name = file.split(/[\\/]/).pop().replace(/\.java$/, "")
    // Two files can share a name (service/PassAllocation and entity/PassAllocation): a diagram entity means the one under entity/.
    if (!files.has(name) || /[\\/]entity[\\/]/.test(file)) files.set(name, file)
  }
  return { files, read: (name) => (files.has(name) ? readFileSync(files.get(name), "utf8") : null) }
}

const SPRING_DATA_INHERITED = new Set(["findById", "findAll", "save", "saveAndFlush", "saveAll", "existsById", "deleteById", "delete", "count", "findAllById", "saveAllAndFlush", "getReferenceById"])

export function javaHasMethod(source, method) {
  if (new RegExp(`\\b${method}\\s*\\(`).test(source)) return true
  // Lombok writes these at compile time: getters, setters, builder().
  if (/@(?:Getter|Data)\b/.test(source) && /^(?:get|is)[A-Z]/.test(method)) return true
  if (/@(?:Setter|Data)\b/.test(source) && /^set[A-Z]/.test(method)) return true
  if (/@(?:Super)?Builder\b/.test(source) && ["builder", "build"].includes(method)) return true
  // A Spring Data repository inherits these from JpaRepository and does not declare them.
  return /interface\s+\w+\s+extends\s+(?:Jpa|Crud)Repository/.test(source) && SPRING_DATA_INHERITED.has(method)
}

export function javaFields(source) {
  const fields = new Set()
  for (const match of source.matchAll(/(?:private|protected|public)\s+(?:final\s+)?[\w<>,\[\]?\s]+?\s+(\w+)\s*(?:=[^;]*)?;/g)) fields.add(match[1])
  for (const match of source.matchAll(/^\s*(?:@\w+(?:\([^)]*\))?\s+)*(?:[\w<>,\[\]?]+)\s+(\w+)\s*[,)]/gm)) fields.add(match[1]) // record components
  return fields
}

export function loadSpecText(root) {
  return walk(join(root, "docs/specs"), (f) => f.endsWith(".md")).map((f) => readFileSync(f, "utf8")).join("\n")
}

export function loadFrontendNames(root) {
  const names = new Set()
  for (const file of walk(join(root, "frontend/src"), (f) => /\.(tsx|ts)$/.test(f))) names.add(file.split(/[\\/]/).pop().replace(/\.(tsx|ts)$/, ""))
  return names
}
