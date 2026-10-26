#!/usr/bin/env node
// Generates .claude/rules/*.md from .cursor/rules/*.mdc (the single source of rule text).
// Claude Code loads only *.md rules and scopes them with `paths:`. Cursor uses `globs:` in *.mdc.
// Run from the repo root: node scripts/sync-claude-rules.mjs   (add --check to fail on drift)
import { existsSync, mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const SRC = ".cursor/rules";
const DST = ".claude/rules";
// The gate lives in CLAUDE.md, which Claude Code always loads. A rule copy would only repeat it.
const SKIP = new Set(["unipass-orchestrator.mdc"]);
const check = process.argv.includes("--check");

// Split on commas that are not inside {...}.
function splitGlobs(value) {
  const parts = [];
  let depth = 0;
  let current = "";
  for (const ch of value) {
    if (ch === "{") depth++;
    if (ch === "}") depth--;
    if (ch === "," && depth === 0) {
      parts.push(current.trim());
      current = "";
    } else {
      current += ch;
    }
  }
  if (current.trim()) parts.push(current.trim());
  return parts;
}

function convert(text) {
  const match = /^---\r?\n([\s\S]*?)\r?\n---\r?\n([\s\S]*)$/.exec(text);
  if (!match) throw new Error("rule has no frontmatter");
  const globsLine = /^globs:\s*(.+)$/m.exec(match[1]);
  const globs = globsLine ? splitGlobs(globsLine[1].trim().replace(/^"|"$/g, "")) : [];
  const front = globs.length
    ? `---\npaths:\n${globs.map((g) => `  - "${g}"`).join("\n")}\n---\n`
    : "";
  const note = "<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->\n";
  return `${front}${note}${match[2].replace(/\r\n/g, "\n")}`;
}

const expected = new Map();
for (const name of readdirSync(SRC).filter((f) => f.endsWith(".mdc") && !SKIP.has(f))) {
  expected.set(name.replace(/\.mdc$/, ".md"), convert(readFileSync(join(SRC, name), "utf8")));
}

if (check) {
  let drift = false;
  for (const [file, body] of expected) {
    const path = join(DST, file);
    if (!existsSync(path) || readFileSync(path, "utf8") !== body) {
      console.error(`out of date: ${path}`);
      drift = true;
    }
  }
  for (const file of existsSync(DST) ? readdirSync(DST) : []) {
    if (!expected.has(file)) {
      console.error(`unexpected: ${join(DST, file)}`);
      drift = true;
    }
  }
  process.exit(drift ? 1 : 0);
}

mkdirSync(DST, { recursive: true });
for (const file of readdirSync(DST)) if (!expected.has(file)) rmSync(join(DST, file));
for (const [file, body] of expected) writeFileSync(join(DST, file), body);
console.log(`wrote ${expected.size} rules to ${DST}`);
