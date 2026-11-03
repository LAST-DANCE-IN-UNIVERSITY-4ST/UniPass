#!/usr/bin/env node
// Fills Generated-cases Result / Bằng chứng / Lần chạy in .vibe/<jira-key>/TEST.md from runner artifacts.
//
//   node scripts/test-report.mjs <jira-key>              print mapping + diagnostics (no write)
//   node scripts/test-report.mjs <jira-key> --write      update TEST.md
//   node scripts/test-report.mjs <jira-key> --check      exit 1 if stored Result ≠ computed (after mapping)
//
// Inputs (override with flags):
//   --surefire <dir>     default server/target/surefire-reports
//   --vitest <file>      default frontend/test-results/vitest.json
//   --playwright <file>  default frontend/test-results/playwright.json
//   --test-md <file>     default .vibe/<jira-key>/TEST.md
//
// Matches T-ids via /\bT\d+\b/ in JUnit / Vitest / Playwright titles.
// Manual/static rows (thủ công|manual|review tĩnh|grep|…) → Chờ người chạy when no automated match.
// No npm packages. Needs Node 18+. Run from repo root.
import { execFileSync } from "node:child_process";
import { existsSync, readdirSync, readFileSync, writeFileSync } from "node:fs";
import { join, resolve } from "node:path";

// Invoke from repo root (same as scripts/init-env.mjs / export-openapi.mjs).
const REPO = process.cwd();

const LABELS = Object.freeze({
  pass: "Đạt",
  fail: "Không đạt",
  error: "Lỗi chạy",
  missing: "Chưa test",
  manual: "Chờ người chạy",
});

const MANUAL_RE =
  /\b(thủ công|manual|review tĩnh|grep|đọc `?server\/src\/main|README e2e|chờ người)\b/i;

function die(msg) {
  console.error(`[test-report] ERROR: ${msg}`);
  process.exit(2);
}

function parseArgs(argv) {
  const out = {
    key: null,
    write: false,
    check: false,
    surefire: join(REPO, "server/target/surefire-reports"),
    vitest: join(REPO, "frontend/test-results/vitest.json"),
    playwright: join(REPO, "frontend/test-results/playwright.json"),
    testMd: null,
  };
  const rest = [];
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === "--write") out.write = true;
    else if (a === "--check") out.check = true;
    else if (a === "--surefire") out.surefire = resolve(argv[++i] ?? die("--surefire needs a path"));
    else if (a === "--vitest") out.vitest = resolve(argv[++i] ?? die("--vitest needs a path"));
    else if (a === "--playwright") out.playwright = resolve(argv[++i] ?? die("--playwright needs a path"));
    else if (a === "--test-md") out.testMd = resolve(argv[++i] ?? die("--test-md needs a path"));
    else if (a.startsWith("-")) die(`unknown flag ${a}`);
    else rest.push(a);
  }
  out.key = rest[0] ?? die("usage: node scripts/test-report.mjs <jira-key> [--write|--check]");
  out.testMd = out.testMd ?? join(REPO, ".vibe", out.key, "TEST.md");
  return out;
}

function gitShort() {
  try {
    return execFileSync("git", ["rev-parse", "--short", "HEAD"], {
      cwd: REPO,
      encoding: "utf8",
    }).trim();
  } catch {
    return "unknown";
  }
}

function runStamp() {
  const d = new Date();
  const dd = String(d.getDate()).padStart(2, "0");
  const mm = String(d.getMonth() + 1).padStart(2, "0");
  const yyyy = d.getFullYear();
  return `${dd}/${mm}/${yyyy} ${gitShort()}`;
}

function extractTIds(text) {
  const ids = new Set();
  for (const m of text.matchAll(/\bT(\d+)\b/g)) ids.add(`T${m[1]}`);
  return [...ids];
}

/** @returns {{ status: 'pass'|'fail'|'error'|'skip', evidence: string }[]} */
function parseSurefireDir(dir) {
  if (!existsSync(dir)) return [];
  const out = [];
  for (const file of readdirSync(dir)) {
    if (!file.startsWith("TEST-") || !file.endsWith(".xml")) continue;
    const xml = readFileSync(join(dir, file), "utf8");
    const classFromFile = file.replace(/^TEST-/, "").replace(/\.xml$/, "");
    // Self-closing first — otherwise `>` of `/>` lets the open-tag branch swallow the next cases.
    const re =
      /<testcase\b([^>]*?)\/>|<testcase\b([^>]*)>([\s\S]*?)<\/testcase>/g;
    let m;
    while ((m = re.exec(xml))) {
      const attrs = m[1] ?? m[2] ?? "";
      const body = m[3] ?? "";
      const name = /(?:^|\s)name="([^"]*)"/.exec(attrs)?.[1] ?? "";
      const classname = /(?:^|\s)classname="([^"]*)"/.exec(attrs)?.[1] ?? classFromFile;
      const hay = `${classname} ${name}`;
      const ids = extractTIds(hay);
      if (ids.length === 0) continue;
      let status = "pass";
      if (/<failure\b/.test(body)) status = "fail";
      else if (/<error\b/.test(body)) status = "error";
      else if (/<skipped\b/.test(body)) status = "skip";
      const simple = classname.split(".").pop();
      const evidence = `${simple}#${name}`;
      for (const id of ids) out.push({ id, status, evidence, source: "surefire" });
    }
  }
  return out;
}

function collectVitestAssertions(node, bag) {
  if (!node || typeof node !== "object") return;
  if (Array.isArray(node)) {
    for (const x of node) collectVitestAssertions(x, bag);
    return;
  }
  // Vitest / Jest-like assertionResults
  if (Array.isArray(node.assertionResults)) {
    for (const a of node.assertionResults) {
      const title = `${a.fullName ?? ""} ${a.title ?? ""} ${a.name ?? ""}`;
      const ids = extractTIds(title);
      if (ids.length === 0) continue;
      const st = String(a.status ?? "").toLowerCase();
      let status = "pass";
      if (st === "failed" || st === "fail") status = "fail";
      else if (st === "pending" || st === "todo" || st === "skipped") status = "skip";
      else if (st && st !== "passed" && st !== "pass") status = "error";
      const evidence = a.fullName || a.title || a.name || "vitest";
      for (const id of ids) bag.push({ id, status, evidence, source: "vitest" });
    }
  }
  // Vitest file tasks (alternative shape)
  if (Array.isArray(node.tasks) || Array.isArray(node.testResults)) {
    collectVitestAssertions(node.tasks ?? node.testResults, bag);
  }
  for (const v of Object.values(node)) {
    if (v && typeof v === "object") collectVitestAssertions(v, bag);
  }
}

function dedupeHits(bag) {
  const seen = new Set();
  return bag.filter((r) => {
    const k = `${r.id}|${r.status}|${r.evidence}|${r.source}`;
    if (seen.has(k)) return false;
    seen.add(k);
    return true;
  });
}

function parseVitestFile(path) {
  if (!existsSync(path)) return [];
  let json;
  try {
    json = JSON.parse(readFileSync(path, "utf8"));
  } catch (e) {
    die(`cannot parse vitest JSON ${path}: ${e.message}`);
  }
  const bag = [];
  collectVitestAssertions(json, bag);
  return dedupeHits(bag);
}

/** Playwright JSON reporter: walk suites → specs → tests → results. */
function collectPlaywrightSpecs(suite, bag, fileHint) {
  if (!suite || typeof suite !== "object") return;
  const file = suite.file || fileHint || "";
  for (const spec of suite.specs ?? []) {
    const title = `${spec.title ?? ""} ${file}`;
    const ids = extractTIds(title);
    if (!ids.length) continue;
    const tests = Array.isArray(spec.tests) ? spec.tests : [];
    let status = "pass";
    if (!tests.length) {
      status = spec.ok === false ? "fail" : "pass";
    } else {
      const statuses = tests.flatMap((t) =>
        (t.results ?? []).map((r) => String(r.status ?? "").toLowerCase()),
      );
      if (!statuses.length) status = spec.ok === false ? "fail" : "pass";
      else if (statuses.some((s) => s === "failed" || s === "timedout" || s === "interrupted")) {
        status = statuses.some((s) => s === "timedout" || s === "interrupted") ? "error" : "fail";
      } else if (statuses.every((s) => s === "skipped" || s === "pending")) status = "skip";
      else if (statuses.some((s) => s !== "passed" && s !== "expected" && s !== "skipped")) status = "error";
    }
    const evidence = `e2e/${(file.split(/[/\\]/).pop() || "spec")}#${spec.title ?? "?"}`;
    for (const id of ids) bag.push({ id, status, evidence, source: "playwright" });
  }
  for (const child of suite.suites ?? []) collectPlaywrightSpecs(child, bag, file);
}

function parsePlaywrightFile(path) {
  if (!existsSync(path)) return [];
  let json;
  try {
    json = JSON.parse(readFileSync(path, "utf8"));
  } catch (e) {
    die(`cannot parse playwright JSON ${path}: ${e.message}`);
  }
  const bag = [];
  const roots = Array.isArray(json.suites) ? json.suites : [json];
  for (const s of roots) collectPlaywrightSpecs(s, bag, "");
  return dedupeHits(bag);
}

function parseGeneratedCases(md) {
  const start = md.search(/^## Generated cases\s*$/m);
  if (start < 0) die("TEST.md has no ## Generated cases section");
  const after = md.slice(start);
  const next = after.search(/\n## /);
  const section = next < 0 ? after : after.slice(0, next);
  const lines = section.split(/\r?\n/);
  const tableLines = [];
  let headerIdx = -1;
  for (let i = 0; i < lines.length; i++) {
    if (/^\|.+\|/.test(lines[i]) && /Id/i.test(lines[i])) {
      headerIdx = i;
      break;
    }
  }
  if (headerIdx < 0) die("Generated cases table header not found");
  for (let i = headerIdx; i < lines.length; i++) {
    if (!/^\|/.test(lines[i])) break;
    tableLines.push(lines[i]);
  }
  if (tableLines.length < 2) die("Generated cases table is empty");
  return { before: md.slice(0, start), sectionStart: start, section, tableLines, afterSection: md.slice(start + section.length) };
}

function splitRow(line) {
  const raw = line.trim().replace(/^\|/, "").replace(/\|$/, "");
  return raw.split("|").map((c) => c.trim());
}

function joinRow(cells) {
  return `| ${cells.join(" | ")} |`;
}

function ensureColumns(headerCells) {
  const lower = headerCells.map((h) => h.toLowerCase());
  const cols = [...headerCells];
  const idx = {
    id: lower.findIndex((h) => h === "id"),
    result: lower.findIndex((h) => h === "result" || h === "kết quả"),
    evidence: lower.findIndex((h) => h === "bằng chứng" || h === "evidence"),
    run: lower.findIndex((h) => h === "lần chạy" || h === "run"),
  };
  if (idx.id < 0) die("table needs an Id column");
  if (idx.result < 0) {
    cols.push("Result");
    idx.result = cols.length - 1;
  }
  if (idx.evidence < 0) {
    cols.push("Bằng chứng");
    idx.evidence = cols.length - 1;
  }
  if (idx.run < 0) {
    cols.push("Lần chạy");
    idx.run = cols.length - 1;
  }
  return { cols, idx };
}

function isSeparator(cells) {
  return cells.every((c) => /^:?-+:?$/.test(c) || c === "");
}

function rowLooksManual(cells, idxByName, headerCells) {
  // Join Input + Expected + Kind if present
  const map = {};
  headerCells.forEach((h, i) => {
    map[h.toLowerCase()] = cells[i] ?? "";
  });
  const blob = [
    map["input"],
    map["expected"],
    map["kind (function / screen)"],
    map["kind"],
  ]
    .filter(Boolean)
    .join(" ");
  return MANUAL_RE.test(blob);
}

function aggregateForId(hits) {
  if (!hits.length) return null;
  const actionable = hits.filter((h) => h.status !== "skip");
  const use = actionable.length ? actionable : hits;
  if (use.some((h) => h.status === "error")) {
    return {
      result: LABELS.error,
      evidence: use
        .filter((h) => h.status === "error")
        .map((h) => h.evidence)
        .join("; "),
    };
  }
  if (use.some((h) => h.status === "fail")) {
    return {
      result: LABELS.fail,
      evidence: use
        .filter((h) => h.status === "fail")
        .map((h) => h.evidence)
        .join("; "),
    };
  }
  if (use.every((h) => h.status === "pass" || h.status === "skip")) {
    const passed = use.filter((h) => h.status === "pass");
    if (!passed.length) {
      return { result: LABELS.error, evidence: use.map((h) => h.evidence).join("; ") + " (skipped)" };
    }
    return {
      result: LABELS.pass,
      evidence: passed.map((h) => h.evidence).join("; "),
    };
  }
  return { result: LABELS.error, evidence: use.map((h) => h.evidence).join("; ") };
}

function buildMapping(opts) {
  const surefireHits = parseSurefireDir(opts.surefire);
  const vitestHits = parseVitestFile(opts.vitest);
  const playwrightHits = parsePlaywrightFile(opts.playwright);
  const allHits = [...surefireHits, ...vitestHits, ...playwrightHits];
  const byId = new Map();
  for (const h of allHits) {
    if (!byId.has(h.id)) byId.set(h.id, []);
    byId.get(h.id).push(h);
  }

  const md = readFileSync(opts.testMd, "utf8");
  const parsed = parseGeneratedCases(md);
  const headerCells = splitRow(parsed.tableLines[0]);
  const { cols: newHeader, idx } = ensureColumns(headerCells);
  const stamp = runStamp();

  const tIdsInTable = [];
  const duplicates = new Set();
  const seenIds = new Set();
  const rows = [];

  for (let i = 1; i < parsed.tableLines.length; i++) {
    const cells = splitRow(parsed.tableLines[i]);
    if (isSeparator(cells)) {
      rows.push({ kind: "sep" });
      continue;
    }
    // Pad old rows to new width
    while (cells.length < newHeader.length) cells.push("");
    const id = cells[idx.id];
    if (!/^T\d+$/.test(id)) {
      rows.push({ kind: "data", id, cells, skip: true });
      continue;
    }
    if (seenIds.has(id)) duplicates.add(id);
    seenIds.add(id);
    tIdsInTable.push(id);

    const hits = byId.get(id) ?? [];
    const agg = aggregateForId(hits);
    const manual = rowLooksManual(cells, idx, headerCells);
    let result;
    let evidence;
    if (agg) {
      result = agg.result;
      evidence = agg.evidence;
    } else if (manual) {
      result = LABELS.manual;
      evidence = cells[idx.evidence] || "ca thủ công/static — không có runner";
    } else {
      result = LABELS.missing;
      evidence = `không có test mang mã ${id}`;
    }

    const prevResult = cells[idx.result] || "";
    rows.push({
      kind: "data",
      id,
      cells,
      result,
      evidence,
      run: stamp,
      prevResult,
      regression: prevResult === LABELS.pass && result === LABELS.fail,
    });
  }

  const orphanTests = [...byId.keys()].filter((id) => !seenIds.has(id));
  const missingTests = tIdsInTable.filter((id) => !(byId.get(id)?.length));

  return {
    md,
    parsed,
    newHeader,
    idx,
    rows,
    stamp,
    duplicates: [...duplicates],
    orphanTests,
    missingTests,
    byId,
    surefireCount: surefireHits.length,
    vitestCount: vitestHits.length,
    playwrightCount: playwrightHits.length,
  };
}

function renderTable(mapping) {
  const { newHeader, idx, rows } = mapping;
  const sep = newHeader.map(() => "---");
  const lines = [joinRow(newHeader), joinRow(sep)];
  for (const r of rows) {
    if (r.kind === "sep") continue; // rebuilt separator once
    if (r.skip) {
      const cells = [...r.cells];
      while (cells.length < newHeader.length) cells.push("");
      lines.push(joinRow(cells.slice(0, newHeader.length)));
      continue;
    }
    const cells = [...r.cells];
    while (cells.length < newHeader.length) cells.push("");
    cells[idx.result] = r.result;
    cells[idx.evidence] = r.evidence;
    cells[idx.run] = r.run;
    lines.push(joinRow(cells.slice(0, newHeader.length)));
  }
  return lines.join("\n");
}

function applyWrite(mapping) {
  const { parsed, md } = mapping;
  const tableText = renderTable(mapping);
  // Rebuild Generated cases section: keep prose before table, replace table lines
  const sectionLines = parsed.section.split(/\r?\n/);
  let headerIdx = -1;
  for (let i = 0; i < sectionLines.length; i++) {
    if (/^\|.+\|/.test(sectionLines[i]) && /Id/i.test(sectionLines[i])) {
      headerIdx = i;
      break;
    }
  }
  let endIdx = headerIdx;
  while (endIdx < sectionLines.length && /^\|/.test(sectionLines[endIdx])) endIdx++;
  const newSection =
    sectionLines.slice(0, headerIdx).join("\n") +
    (headerIdx > 0 ? "\n" : "") +
    tableText +
    (endIdx < sectionLines.length ? "\n" + sectionLines.slice(endIdx).join("\n") : "");
  return md.slice(0, parsed.sectionStart) + newSection + parsed.afterSection;
}

function printReport(mapping, opts) {
  console.log(`[test-report] key=${opts.key}`);
  console.log(`[test-report] TEST.md=${opts.testMd}`);
  console.log(
    `[test-report] surefire hits=${mapping.surefireCount} dir=${opts.surefire} exists=${existsSync(opts.surefire)}`,
  );
  console.log(
    `[test-report] vitest hits=${mapping.vitestCount} file=${opts.vitest} exists=${existsSync(opts.vitest)}`,
  );
  console.log(
    `[test-report] playwright hits=${mapping.playwrightCount} file=${opts.playwright} exists=${existsSync(opts.playwright)}`,
  );
  console.log(`[test-report] stamp=${mapping.stamp}`);
  if (mapping.duplicates.length) {
    console.log(`[test-report] DUPLICATE T-ids in TEST.md: ${mapping.duplicates.join(", ")}`);
  }
  if (mapping.orphanTests.length) {
    console.log(`[test-report] orphan tests (T in runners, not in TEST.md): ${mapping.orphanTests.join(", ")}`);
  }
  const dataRows = mapping.rows.filter((r) => r.kind === "data" && !r.skip);
  const counts = Object.fromEntries(Object.values(LABELS).map((l) => [l, 0]));
  for (const r of dataRows) counts[r.result] = (counts[r.result] ?? 0) + 1;
  console.log("[test-report] counts:", JSON.stringify(counts));
  for (const r of dataRows) {
    const flag = r.regression ? " REGRESSION" : "";
    console.log(`  ${r.id}\t${r.result}\t${r.evidence}${flag}`);
  }
  const blockers = dataRows.filter((r) =>
    [LABELS.fail, LABELS.error, LABELS.missing].includes(r.result),
  );
  if (blockers.length) {
    console.log(`[test-report] gate blockers (${blockers.length}): ${blockers.map((r) => r.id).join(", ")}`);
  } else {
    console.log("[test-report] no gate blockers (Đạt / Chờ người chạy only)");
  }
}

function checkAgainstFile(mapping) {
  const { idx, rows } = mapping;
  const mismatches = [];
  for (const r of rows) {
    if (r.kind !== "data" || r.skip) continue;
    const stored = (r.cells[idx.result] || "").trim();
    // Allow stored evidence notes after label, e.g. "Đạt (grep: ...)"
    const storedLabel = Object.values(LABELS).find((l) => stored === l || stored.startsWith(l));
    if (storedLabel !== r.result) {
      mismatches.push({ id: r.id, stored, computed: r.result });
    }
  }
  return mismatches;
}

const opts = parseArgs(process.argv.slice(2));
if (!existsSync(opts.testMd)) die(`missing ${opts.testMd}`);

const mapping = buildMapping(opts);
printReport(mapping, opts);

if (opts.check) {
  const mismatches = checkAgainstFile(mapping);
  if (mapping.duplicates.length) {
    console.error("[test-report] --check failed: duplicate T-ids");
    process.exit(1);
  }
  if (mismatches.length) {
    console.error("[test-report] --check failed: Result mismatch");
    for (const m of mismatches) {
      console.error(`  ${m.id}: stored=${JSON.stringify(m.stored)} computed=${m.computed}`);
    }
    process.exit(1);
  }
  console.log("[test-report] --check ok");
}

if (opts.write) {
  const next = applyWrite(mapping);
  writeFileSync(opts.testMd, next);
  console.log(`[test-report] wrote ${opts.testMd}`);
}

const hasBlockers = mapping.rows.some(
  (r) =>
    r.kind === "data" &&
    !r.skip &&
    [LABELS.fail, LABELS.error, LABELS.missing].includes(r.result),
);
if (!opts.write && !opts.check) process.exit(0);
if (opts.write && hasBlockers) process.exit(1);
process.exit(0);
