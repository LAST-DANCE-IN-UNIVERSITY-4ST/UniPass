#!/usr/bin/env node
/**
 * Verifies vi / en dictionaries share the same key tree (default: vi).
 * Usage (from repo root):
 *   node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs
 */
import { readFileSync, existsSync } from "node:fs"
import { dirname, join, resolve } from "node:path"
import { fileURLToPath } from "node:url"

const __dirname = dirname(fileURLToPath(import.meta.url))
const root = resolve(__dirname, "../../../../")
const dictDir = join(root, "frontend/src/lib/i18n/dictionaries")
const locales = ["vi", "en"]

function flatten(obj, prefix = "", out = new Map()) {
  if (obj === null || typeof obj !== "object" || Array.isArray(obj)) {
    out.set(prefix, obj)
    return out
  }
  const keys = Object.keys(obj)
  if (keys.length === 0 && prefix) {
    out.set(prefix, obj)
    return out
  }
  for (const key of keys) {
    const path = prefix ? `${prefix}.${key}` : key
    const value = obj[key]
    if (value !== null && typeof value === "object" && !Array.isArray(value)) {
      flatten(value, path, out)
    } else {
      out.set(path, value)
    }
  }
  return out
}

function load(locale) {
  const path = join(dictDir, `${locale}.json`)
  if (!existsSync(path)) {
    console.error(`Missing dictionary: ${path}`)
    process.exitCode = 1
    return null
  }
  const raw = readFileSync(path, "utf8")
  if (raw.includes("\t")) {
    console.error(`${locale}.json: use 2-space indentation, not tabs`)
    process.exitCode = 1
  }
  try {
    return { path, data: JSON.parse(raw) }
  } catch (err) {
    console.error(`${locale}.json: invalid JSON — ${err instanceof Error ? err.message : err}`)
    process.exitCode = 1
    return null
  }
}

const loaded = locales.map((locale) => ({ locale, ...load(locale) })).filter((x) => x.data)

if (loaded.length !== locales.length) {
  process.exit(process.exitCode ?? 1)
}

const trees = loaded.map(({ locale, data }) => ({
  locale,
  keys: flatten(data),
}))

const allKeys = new Set(trees.flatMap((t) => [...t.keys.keys()]))
let missing = 0

for (const key of [...allKeys].sort()) {
  for (const tree of trees) {
    if (!tree.keys.has(key)) {
      console.error(`Missing key "${key}" in ${tree.locale}.json`)
      missing += 1
    }
  }
}

if (missing > 0) {
  console.error(`check-i18n: ${missing} missing key placement(s)`)
  process.exit(1)
}

console.log(`check-i18n: OK (${allKeys.size} keys × ${locales.length} locales)`)
