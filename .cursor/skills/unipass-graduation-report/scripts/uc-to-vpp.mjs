#!/usr/bin/env node
/**
 * Turns a diagram spec (JSON: use case, sequence, class, ER, layered component) into a Visual
 * Paradigm project (.vpp) and one white-background PNG per diagram, rendered by
 * Visual Paradigm itself.
 * Usage (from repo root):
 *   node .cursor/skills/unipass-graduation-report/scripts/uc-to-vpp.mjs <spec.json> [--out DIR] [--vp-home DIR] [--xml-only]
 * Output: DIR/<spec-name>.vpp, DIR/img/<diagram-id>.png. DIR defaults to the spec's folder.
 * The XML recipe is in ../reference.md.
 */
import { copyFileSync, existsSync, mkdirSync, readdirSync, readFileSync, rmSync, statSync, writeFileSync } from "node:fs"
import { tmpdir } from "node:os"
import { basename, dirname, join, resolve } from "node:path"
import { spawnSync } from "node:child_process"
import { buildClassDiagram } from "./lib/classes.mjs"
import { buildComponentDiagram } from "./lib/component.mjs"
import { buildErDiagram } from "./lib/erd.mjs"
import { SEQUENCE_STEREOTYPES, buildSequenceDiagram } from "./lib/sequence.mjs"
import { USE_CASE_STEREOTYPES, buildUseCaseDiagram } from "./lib/usecase.mjs"
import { lintSpec } from "./lib/lint.mjs"
import { findVpHome, runVpCommand } from "./lib/vp.mjs"
import { SharedModels, SpecError, escapeXml, fail } from "./lib/xml.mjs"
import { findRepoRoot } from "./lib/sources.mjs"
import { diagramHash, pngProblems, sha256, verifySource } from "./verify-diagrams.mjs"

/**
 * Composite the PNG onto opaque white. png_with_background is usually enough; this
 * catches any remaining alpha so actors never sit on a dark IDE or VP chrome.
 */
function flattenPngOntoWhite(pngPath) {
  if (process.platform === "win32") {
    const ps = `
Add-Type -AssemblyName System.Drawing
$src=[System.Drawing.Bitmap]::FromFile('${pngPath.replace(/'/g, "''")}')
$dst=New-Object System.Drawing.Bitmap $src.Width,$src.Height
$g=[System.Drawing.Graphics]::FromImage($dst)
$g.Clear([System.Drawing.Color]::White)
$g.DrawImage($src,0,0)
$g.Dispose(); $src.Dispose()
$dst.Save('${pngPath.replace(/'/g, "''")}',[System.Drawing.Imaging.ImageFormat]::Png)
$dst.Dispose()
`
    const result = spawnSync("powershell", ["-NoProfile", "-Command", ps], { encoding: "utf8" })
    if (result.status !== 0) fail(`flatten PNG failed:\n${result.stdout ?? ""}${result.stderr ?? ""}`)
    return
  }
  // Linux and macOS: composite onto white with Pillow, else ImageMagick. If neither exists the
  // VP export is left as-is (png_with_background + diagramBackground) and the corner check decides.
  const py = spawnSync(
    "python3",
    ["-I", "-c", "import sys\nfrom PIL import Image\nim=Image.open(sys.argv[1]).convert('RGBA')\nbg=Image.new('RGBA',im.size,(255,255,255,255))\nbg.alpha_composite(im)\nbg.convert('RGB').save(sys.argv[1],'PNG')", pngPath],
    { encoding: "utf8" },
  )
  if (py.status === 0) return
  const magick = spawnSync("convert", [pngPath, "-background", "white", "-alpha", "remove", "-alpha", "off", pngPath], { encoding: "utf8" })
  if (magick.status !== 0) console.warn("WARN could not flatten the PNG (no Pillow, no ImageMagick); relying on the VP export background")
}

const BUILDERS = {
  usecase: buildUseCaseDiagram,
  sequence: buildSequenceDiagram,
  class: buildClassDiagram,
  erd: buildErDiagram,
  component: buildComponentDiagram,
}

function parseArgs(argv) {
  const args = { spec: null, out: null, vpHome: process.env.VP_HOME ?? null, xmlOnly: false, lintOnly: false, strict: false, skipSourceCheck: false }
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i]
    if (arg === "--out") args.out = argv[++i]
    else if (arg === "--vp-home") args.vpHome = argv[++i]
    else if (arg === "--xml-only") args.xmlOnly = true
    else if (arg === "--lint-only") args.lintOnly = true
    else if (arg === "--strict") args.strict = true
    else if (arg === "--skip-source-check") args.skipSourceCheck = true
    else if (!args.spec) args.spec = arg
    else fail(`Unknown argument: ${arg}`)
  }
  if (!args.spec) fail("Usage: uc-to-vpp.mjs <spec.json> [--out DIR] [--vp-home DIR] [--xml-only] [--lint-only] [--strict] [--skip-source-check]")
  return args
}

function validateSpec(spec) {
  if (!spec.project || !Array.isArray(spec.diagrams) || spec.diagrams.length === 0) {
    fail("Spec needs a project name and at least one diagram")
  }
  const ids = new Set()
  const names = new Set()
  for (const diagram of spec.diagrams) {
    const where = `diagram "${diagram.id}"`
    if (!/^[a-z0-9-]+$/.test(diagram.id ?? "")) fail(`${where}: id must be lowercase ascii, digits and dashes`)
    if (!diagram.name || /[\\/:*?"<>|]/.test(diagram.name)) fail(`${where}: name is required and must be a valid file name`)
    if (ids.has(diagram.id) || names.has(diagram.name)) fail(`${where}: id and name must be unique in the spec`)
    if (!BUILDERS[diagram.type ?? "usecase"]) fail(`${where}: type must be one of ${Object.keys(BUILDERS).join(", ")}`)
    ids.add(diagram.id)
    names.add(diagram.name)
  }
}

function buildProjectXml(spec) {
  const shared = new SharedModels()
  const parts = spec.diagrams.map((diagram, i) => BUILDERS[diagram.type ?? "usecase"](diagram, `d${i}_`, shared))
  const stereotypes =
    (spec.diagrams.some((d) => (d.type ?? "usecase") === "usecase") ? USE_CASE_STEREOTYPES : "") +
    (spec.diagrams.some((d) => d.type === "sequence") ? SEQUENCE_STEREOTYPES : "")
  return `<?xml version="1.0" encoding="UTF-8"?>
<Project name="${escapeXml(spec.project)}" umlVersion="2.x" xmlns="http://www.visual-paradigm.com/product/vpuml/modelexporter">
\t<Models>
${stereotypes}${shared.xml()}${parts.map((p) => p.models).join("")}\t</Models>
\t<Diagrams>
${parts.map((p) => p.diagramXml).join("")}\t</Diagrams>
</Project>
`
}

/** ImportXML leaves "<project>.vpp.bak_NNNN" copies next to the project. */
function removeBackups(vppPath) {
  const dir = dirname(vppPath)
  const prefix = `${basename(vppPath)}.bak_`
  for (const file of readdirSync(dir)) if (file.startsWith(prefix)) rmSync(join(dir, file), { force: true })
}

function exportImages(vpHome, vppPath, spec, imgDir, name) {
  const stamp = Date.now()
  const exportOut = join(tmpdir(), `${name}-img-${stamp}`)
  // The Java launcher on Windows expands a bare "*" into file names, so diagrams are listed in a file.
  const listPath = join(tmpdir(), `${name}-diagrams-${stamp}.txt`)
  writeFileSync(listPath, spec.diagrams.map((d) => d.name).join("\n"), "utf8")
  runVpCommand(vpHome, "ExportDiagramImage", ["-project", vppPath, "-out", exportOut, "-diagram", `@${listPath}`, "-type", "png_with_background"])
  rmSync(listPath, { force: true })

  // With a single diagram Visual Paradigm writes the image to the -out path itself.
  const single = existsSync(exportOut) && statSync(exportOut).isFile()
  const images = []
  const missing = []
  for (const diagram of spec.diagrams) {
    const exported = single ? exportOut : join(exportOut, `${diagram.name}.png`)
    if (!existsSync(exported)) {
      missing.push(diagram.id)
      continue
    }
    const target = join(imgDir, `${diagram.id}.png`)
    copyFileSync(exported, target)
    flattenPngOntoWhite(target)
    images.push(target)
  }
  rmSync(exportOut, { recursive: true, force: true })
  // A missing picture is a failed run, not a warning: the thesis would silently keep an old image.
  if (missing.length) fail(`Visual Paradigm exported no image for: ${missing.join(", ")}`)
  return images
}

/** img/manifest.json ties every PNG to the exact JSON it was drawn from, so a stale or hand-edited image is found. */
function writeManifest(imgDir, spec, vpHome, images) {
  const edition = /Visual[ _]Paradigm[ _]CE/i.test(vpHome) ? "ce" : "non-ce"
  // Several projects can share one img folder (Thu and Đo): keep the entries of the other projects.
  const manifestPath = join(imgDir, "manifest.json")
  const diagrams = existsSync(manifestPath) ? { ...(JSON.parse(readFileSync(manifestPath, "utf8")).diagrams ?? {}) } : {}
  for (const diagram of spec.diagrams) {
    const png = join(imgDir, `${diagram.id}.png`)
    const data = readFileSync(png)
    const problems = pngProblems(data)
    if (problems.length) fail(`Rendered image "${diagram.id}" is not usable: ${problems.join("; ")}`)
    diagrams[diagram.id] = { name: diagram.name, type: diagram.type ?? "usecase", edition, specSha256: diagramHash(diagram), pngSha256: sha256(data), renderedAt: new Date().toISOString() }
  }
  writeFileSync(join(imgDir, "manifest.json"), `${JSON.stringify({ edition, vpHome, diagrams }, null, 2)}\n`, "utf8")
  if (edition !== "ce") console.warn("WARN rendered with a non-Community copy: an evaluation copy stamps a watermark. Do not use these images in the thesis.")
  return images
}

function main() {
  const args = parseArgs(process.argv.slice(2))
  const specPath = resolve(args.spec)
  const spec = JSON.parse(readFileSync(specPath, "utf8"))
  validateSpec(spec)
  const { errors, warnings } = lintSpec(spec)
  for (const w of warnings) console.warn(`${args.strict ? "ERROR" : "WARN "} ${w}`)
  for (const e of errors) console.error(`ERROR ${e}`)
  console.log(`Lint: ${errors.length} error(s), ${warnings.length} warning(s)`)
  if (errors.length || (args.strict && warnings.length)) fail("Fix the lint findings above (rules: template.md), then run again")
  if (!args.skipSourceCheck) {
    const report = verifySource(spec, findRepoRoot(dirname(specPath)))
    for (const line of [...report.warnings, ...report.errors]) console.error(line)
    if (report.errors.length) fail(`${report.errors.length} source error(s): the diagram says something the repo does not. Fix the JSON, or the source if the source is wrong. Nothing was drawn.`)
  }
  if (args.lintOnly) return
  const name = basename(specPath).replace(/\.(uc|vpp)\.json$|\.json$/, "")
  const outDir = resolve(args.out ?? dirname(specPath))
  const imgDir = join(outDir, "img")
  mkdirSync(imgDir, { recursive: true })

  const xml = buildProjectXml(spec)
  const xmlPath = args.xmlOnly ? join(outDir, `${name}.vp.xml`) : join(tmpdir(), `${name}-${Date.now()}.vp.xml`)
  writeFileSync(xmlPath, xml, "utf8")
  if (args.xmlOnly) {
    console.log(`XML: ${xmlPath}`)
    return
  }

  const vpHome = findVpHome(args.vpHome)
  const vppPath = join(outDir, `${name}.vpp`)
  // ImportXML merges into an existing project, so the generated file is rebuilt from scratch.
  rmSync(vppPath, { force: true })
  runVpCommand(vpHome, "ImportXML", ["-project", vppPath, "-file", xmlPath])
  if (!existsSync(vppPath)) fail(`ImportXML did not create ${vppPath}`)
  removeBackups(vppPath)

  const images = exportImages(vpHome, vppPath, spec, imgDir, name)
  writeManifest(imgDir, spec, vpHome, images)
  removeBackups(vppPath)
  rmSync(xmlPath, { force: true })
  console.log(`VP project: ${vppPath}`)
  for (const image of images) console.log(`Image: ${image}`)
}

try {
  main()
} catch (error) {
  if (!(error instanceof SpecError)) throw error
  console.error(error.message)
  process.exit(1)
}
