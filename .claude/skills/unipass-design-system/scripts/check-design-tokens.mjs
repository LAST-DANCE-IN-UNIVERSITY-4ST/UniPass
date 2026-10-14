#!/usr/bin/env node
/**
 * Flags colors that bypass the UniPass design tokens in frontend/src:
 * raw #hex / rgb() / hsl() literals and Tailwind default palette classes.
 * The token files themselves are exempt. A line ending with the comment
 * `design-tokens-ignore` is skipped.
 * Usage (from repo root):
 *   node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs
 */
import { readFileSync, readdirSync, existsSync } from "node:fs"
import { dirname, join, relative, resolve, sep } from "node:path"
import { fileURLToPath } from "node:url"

const __dirname = dirname(fileURLToPath(import.meta.url))
const root = resolve(__dirname, "../../../../")
const srcDir = join(root, "frontend/src")
const extensions = [".ts", ".tsx", ".css", ".scss"]
const tokenFiles = new Set(["frontend/src/styles/tokens.css", "frontend/src/lib/theme/antd-theme.ts"])
const ignoreMarker = "design-tokens-ignore"

const palette =
  "slate|gray|zinc|neutral|stone|red|orange|amber|yellow|lime|green|emerald|teal|cyan|sky|blue|indigo|violet|purple|fuchsia|pink|rose"
const utilities =
  "bg|text|border|ring|fill|stroke|from|via|to|outline|divide|shadow|accent|caret|decoration|placeholder"

const checks = [
  { name: "hex color", pattern: /(?<![\w&/-])#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3,4})\b/g },
  { name: "rgb/hsl literal", pattern: /\b(?:rgba?|hsla?)\(\s*\d/g },
  { name: "Tailwind palette class", pattern: new RegExp(`\\b(?:${utilities})-(?:${palette})-\\d{2,3}\\b`, "g") },
]

function walk(dir, out = []) {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const path = join(dir, entry.name)
    if (entry.isDirectory()) {
      walk(path, out)
    } else if (extensions.some((ext) => entry.name.endsWith(ext))) {
      out.push(path)
    }
  }
  return out
}

if (!existsSync(srcDir)) {
  console.log("check-design-tokens: OK (frontend/src not found)")
  process.exit(0)
}

let findings = 0
const files = walk(srcDir)

for (const file of files) {
  const rel = relative(root, file).split(sep).join("/")
  if (tokenFiles.has(rel)) continue
  const lines = readFileSync(file, "utf8").split(/\r?\n/)
  lines.forEach((line, index) => {
    if (line.includes(ignoreMarker)) return
    for (const { name, pattern } of checks) {
      for (const match of line.matchAll(pattern)) {
        console.error(`${rel}:${index + 1}: ${name} "${match[0]}" — use a design token`)
        findings += 1
      }
    }
  })
}

if (findings > 0) {
  console.error(`check-design-tokens: ${findings} color(s) bypass the tokens`)
  process.exit(1)
}

console.log(`check-design-tokens: OK (${files.length} files)`)
