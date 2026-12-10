#!/usr/bin/env node
// Puts every diagram of the thesis (use case, sequence, class, ER) into ONE Visual Paradigm project file, so it opens in one window.
//   node build-all-vpp.mjs [out.vpp]        (default docs/report/diagrams/UniPass-tat-ca-so-do.vpp)
// Each spec (*.uc.json) becomes one package in the model tree, named below, so the same name in two diagrams (the actor "Hành khách",
// the table tblUserAccount drawn in full in one module and as a reference box in another) never turns into "Name2". Every id of a spec
// gets its own prefix, so two specs never share an id. The file is rebuilt from scratch each run: edit the .mmd sources, not the .vpp.
import { copyFileSync, existsSync, mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs"
import { tmpdir } from "node:os"
import { basename, dirname, join, resolve } from "node:path"
import { spawnSync } from "node:child_process"
import { fileURLToPath } from "node:url"
import { findVpHome, runVpCommand } from "./lib/vp.mjs"
import { findRepoRoot } from "./lib/sources.mjs"

const here = dirname(fileURLToPath(import.meta.url))
const root = findRepoRoot(process.cwd())
const out = resolve(process.argv[2] ?? join(root, "docs/report/diagrams/UniPass-tat-ca-so-do.vpp"))

// [spec file, package name]. Order is the order in the model tree.
const SPECS = [
  ["docs/specs/he-thong/uc/uc-he-thong.uc.json", "01 Use case tổng quan hệ thống"],
  ["docs/specs/kien/uc/uc-dang-nhap.uc.json", "02 Use case Đăng nhập (Kiên)"],
  ["docs/specs/tuan-anh/uc/uc-thu.uc.json", "03 Use case Thu (Tuấn Anh)"],
  ["docs/specs/tuan-anh/uc/uc-do.uc.json", "04 Use case Đo (Tuấn Anh)"],
  ["docs/specs/bao/uc/uc-bao.uc.json", "05 Use case Xác minh và giám sát (Bảo)"],
  ["docs/specs/tuan-anh/seq/seq-thu.uc.json", "06 Tuần tự Thu và Đo (Tuấn Anh)"],
  ["docs/specs/db/modules/cls-m1-tuan-anh.uc.json", "07 Lớp thực thể Tuấn Anh"],
  ["docs/specs/db/modules/cls-m2-kien.uc.json", "08 Lớp thực thể Kiên"],
  ["docs/specs/db/modules/cls-m3-bao.uc.json", "09 Lớp thực thể Bảo"],
  ["docs/specs/db/modules/erd-00-tong-quan.uc.json", "10a ERD tổng quan cơ sở dữ liệu"],
  ["docs/specs/db/modules/erd-m1-tuan-anh.uc.json", "10 ERD Tuấn Anh"],
  ["docs/specs/db/modules/erd-m2-kien.uc.json", "11 ERD Kiên"],
  ["docs/specs/db/modules/erd-m3-bao.uc.json", "12 ERD Bảo"],
  ["docs/specs/db/modules/cls-m1a-tuan-anh-thu.uc.json", "13 Lớp thực thể Tuấn Anh, bản chia Thu"],
  ["docs/specs/db/modules/cls-m1b-tuan-anh-do.uc.json", "14 Lớp thực thể Tuấn Anh, bản chia Đo"],
  ["docs/specs/db/modules/erd-m1a-tuan-anh-thu.uc.json", "15 ERD Tuấn Anh, bản chia Thu"],
  ["docs/specs/db/modules/erd-m1b-tuan-anh-do.uc.json", "16 ERD Tuấn Anh, bản chia Đo"],
  ["docs/specs/bao/uc/uc-module-do.uc.json", "17 Module Đo (Bảo, bản cũ)"],
]

const esc = (t) => String(t).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;")

/** Every id gets the prefix, and so does every attribute value that points at one. */
function prefixIds(xml, pre) {
  const ids = new Set([...xml.matchAll(/\bid="([^"]+)"/g)].map((m) => m[1]))
  return xml.replace(/="([^"]*)"/g, (all, v) => (ids.has(v) ? `="${pre}${v}"` : all))
}

/** The models of the spec go under one package; the diagrams stay at the top. */
function wrap(xml, pre, name) {
  const a = xml.indexOf("<Models>")
  const b = xml.indexOf("</Models>")
  if (a < 0 || b < 0) throw new Error("no <Models> in the project XML")
  const inner = xml.slice(a + "<Models>".length, b)
  const pkg = `\n\t\t<Model id="${pre}package" modelType="Package" name="${esc(name)}"><ModelProperties><StringProperty name="name" value="${esc(name)}"/></ModelProperties><ChildModels>\n${inner}\n\t\t</ChildModels></Model>\n\t`
  return xml.slice(0, a + "<Models>".length) + pkg + xml.slice(b)
}

const vpHome = findVpHome()
const work = join(tmpdir(), `unipass-all-vpp-${Date.now()}`)
mkdirSync(work, { recursive: true })
mkdirSync(dirname(out), { recursive: true })
rmSync(out, { force: true })
let count = 0
let diagrams = 0
for (const [i, [file, name]] of SPECS.entries()) {
  const spec = join(root, file)
  if (!existsSync(spec)) {
    console.log(`skip (not found): ${file}`)
    continue
  }
  const outDir = join(work, String(i))
  mkdirSync(outDir, { recursive: true })
  let r = spawnSync("node", [join(here, "uc-to-vpp.mjs"), spec, "--xml-only", "--out", outDir], { encoding: "utf8" })
  if (r.status !== 0) r = spawnSync("node", [join(here, "uc-to-vpp.mjs"), spec, "--xml-only", "--skip-source-check", "--out", outDir], { encoding: "utf8" })
  if (r.status !== 0) {
    console.error(`FAILED ${file}\n${r.stdout}${r.stderr}`)
    process.exit(1)
  }
  const xmlFile = readdirSync(outDir).find((f) => f.endsWith(".vp.xml"))
  const pre = `p${String(i).padStart(2, "0")}_`
  const raw = readFileSync(join(outDir, xmlFile), "utf8")
  const xml = wrap(prefixIds(raw, pre), pre, name)
  const final = join(work, `${pre}${basename(xmlFile)}`)
  writeFileSync(final, xml, "utf8")
  runVpCommand(vpHome, "ImportXML", ["-project", out, "-file", final])
  const n = (raw.match(/<Diagram /g) ?? []).length
  diagrams += n
  count++
  console.log(`+ ${name}: ${n} diagram(s)`)
  for (const f of readdirSync(dirname(out))) if (f.startsWith(`${basename(out)}.bak_`)) rmSync(join(dirname(out), f), { force: true })
}
rmSync(work, { recursive: true, force: true })
console.log(`\n${count} packages, ${diagrams} diagrams -> ${out}`)
