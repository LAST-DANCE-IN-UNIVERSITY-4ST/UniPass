import { readFileSync } from "node:fs"
import { join } from "node:path"
import { describe, expect, it } from "vitest"

const DICTIONARIES = ["vi.json", "en.json"]

// Reads a pretty-printed JSON file line by line and reports a key that appears twice in the same object. JSON.parse keeps
// the last one silently, which is how "{{month}}" replaced "{{period}}" in clearing.runMonthTitle (UNI-79 Q1).
function duplicateKeys(text: string): string[] {
  const found: string[] = []
  const scopes = new Map<number, Set<string>>()
  for (const line of text.split("\n")) {
    const match = /^(\s*)"([^"]+)"\s*:/.exec(line)
    if (!match) continue
    const indent = match[1].length
    for (const depth of Array.from(scopes.keys())) {
      if (depth > indent) scopes.delete(depth)
    }
    const keys = scopes.get(indent) ?? new Set<string>()
    if (keys.has(match[2])) found.push(`${match[2]} (indent ${indent})`)
    keys.add(match[2])
    scopes.set(indent, keys)
    if (/:\s*\{\s*$/.test(line)) scopes.delete(indent + 2)
  }
  return found
}

describe("i18n dictionaries (UNI-79 U6)", () => {
  for (const name of DICTIONARIES) {
    it(`${name} has no key declared twice in the same object`, () => {
      const text = readFileSync(join(__dirname, "../../../src/lib/i18n/dictionaries", name), "utf8")
      expect(duplicateKeys(text)).toEqual([])
    })
  }

  it("clearing.runMonthTitle is filled with the period parameter the screen passes", () => {
    const vi = JSON.parse(
      readFileSync(join(__dirname, "../../../src/lib/i18n/dictionaries/vi.json"), "utf8"),
    ) as { clearing: { runMonthTitle: string } }
    expect(vi.clearing.runMonthTitle).toContain("{{period}}")
  })
})
