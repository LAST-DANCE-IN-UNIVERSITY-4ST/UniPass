// Lists every t("key") used in mobile/src and mobile/app that has no entry in the merged vi and en dictionaries.
import { readFileSync, readdirSync, statSync } from "node:fs"
import { join } from "node:path"
const root = new URL("../mobile/", import.meta.url).pathname
const flat = (o, p = "", out = {}) => { for (const k in o) typeof o[k] === "object" ? flat(o[k], `${p}${k}.`, out) : (out[`${p}${k}`] = o[k]); return out }
const dict = (l) => flat(JSON.parse(readFileSync(join(root, `src/lib/i18n/dictionaries/${l}.json`), "utf8")))
const vi = dict("vi"), en = dict("en")
const walk = (d) => readdirSync(d).flatMap((f) => { const p = join(d, f); return statSync(p).isDirectory() ? (f === "node_modules" || f === "lib" && p.endsWith("i18n/lib") ? [] : walk(p)) : /\.tsx?$/.test(f) ? [p] : [] })
const used = new Set()
for (const f of [...walk(join(root, "src")), ...walk(join(root, "app"))]) for (const m of readFileSync(f, "utf8").matchAll(/\bt\(\s*["'`]([a-zA-Z0-9_.]+)["'`]/g)) used.add(m[1])
const missing = [...used].filter((k) => k !== "namespace.key").filter((k) => !(k in vi) || !(k in en)).sort()
console.log(`used=${used.size} missing=${missing.length}`)
for (const k of missing) console.log(k, k in vi ? "" : "[vi]", k in en ? "" : "[en]")
process.exit(missing.length ? 1 : 0)
