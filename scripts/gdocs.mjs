#!/usr/bin/env node
// Reads the UniPass thesis Google Doc and adds text under one heading. It never deletes or rewrites text.
//   node scripts/gdocs.mjs login                                   sign in once per machine
//   node scripts/gdocs.mjs toc                                     list headings
//   node scripts/gdocs.mjs get-url --heading "2.2.3. ..."          link to one heading
//   node scripts/gdocs.mjs insert-after-heading --heading "..." --file section.md [--yes]
//   node scripts/gdocs.mjs format-section --heading "..." [--yes]    apply the school format to text already in a section
// insert-after-heading and format-section are dry runs until --yes is given. Inserted text gets the school format
// (see FORMAT below) unless --no-format is passed.
// Needs Node 18+ and these keys in .env: GOOGLE_DOCS_REPORT_ID, GOOGLE_OAUTH_CLIENT_ID, GOOGLE_OAUTH_CLIENT_SECRET.
// The sign-in token is stored in ~/.unipass/gdocs-token.json, outside the repo. No dependency to install.
import { createHash, randomBytes } from "node:crypto";
import { chmodSync, existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { createServer } from "node:http";
import { homedir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const SCOPE = "https://www.googleapis.com/auth/documents";
const TOKEN_FILE = join(homedir(), ".unipass", "gdocs-token.json");
const API = "https://docs.googleapis.com/v1/documents";

// Loads .env from the repo root without overriding variables already set and without printing any value.
function loadEnv() {
  const file = join(dirname(fileURLToPath(import.meta.url)), "..", ".env");
  if (!existsSync(file)) return;
  for (const line of readFileSync(file, "utf8").split(/\r?\n/)) {
    const m = line.match(/^\s*([A-Z0-9_]+)\s*=\s*(.*?)\s*$/);
    if (!m || m[1] in process.env) continue;
    process.env[m[1]] = m[2].replace(/^(['"])(.*)\1$/, "$2");
  }
}

function need(name) {
  const value = process.env[name];
  if (!value) throw new Error(`${name} is missing. Set it in .env (see scripts/README.md, section gdocs.mjs).`);
  return value;
}

// ---------- sign-in ----------

async function tokenRequest(body) {
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ client_id: need("GOOGLE_OAUTH_CLIENT_ID"), client_secret: need("GOOGLE_OAUTH_CLIENT_SECRET"), ...body }),
  });
  const json = await res.json();
  if (!res.ok) throw new Error(`Google sign-in failed: ${json.error_description ?? json.error ?? res.status}`);
  return json;
}

// Opens a one-shot local listener, prints the consent URL, and stores the refresh token.
async function login() {
  const verifier = randomBytes(32).toString("base64url");
  const state = randomBytes(16).toString("hex");
  const server = createServer();
  await new Promise((ok) => server.listen(0, "127.0.0.1", ok));
  const redirect = `http://127.0.0.1:${server.address().port}`;
  const url = "https://accounts.google.com/o/oauth2/v2/auth?" + new URLSearchParams({
    client_id: need("GOOGLE_OAUTH_CLIENT_ID"), redirect_uri: redirect, response_type: "code", scope: SCOPE, state,
    code_challenge: createHash("sha256").update(verifier).digest("base64url"), code_challenge_method: "S256",
    access_type: "offline", prompt: "consent",
  });
  console.log("Open this link in your browser and allow access:\n" + url + "\n");
  const code = await new Promise((ok, fail) => {
    const timer = setTimeout(() => fail(new Error("Sign-in timed out after 5 minutes.")), 300_000);
    server.on("request", (req, res) => {
      const q = new URL(req.url, redirect).searchParams;
      if (!q.has("code") && !q.has("error")) { res.end(); return; }
      res.end(q.has("code") ? "Signed in. You can close this tab." : "Sign-in was cancelled.");
      clearTimeout(timer);
      if (q.get("state") !== state) fail(new Error("Sign-in state mismatch."));
      else if (q.has("error")) fail(new Error(`Google returned: ${q.get("error")}`));
      else ok(q.get("code"));
    });
  }).finally(() => server.close());
  const token = await tokenRequest({ code, code_verifier: verifier, redirect_uri: redirect, grant_type: "authorization_code" });
  if (!token.refresh_token) throw new Error("Google sent no refresh token. Remove the app at myaccount.google.com/permissions and run login again.");
  mkdirSync(dirname(TOKEN_FILE), { recursive: true });
  writeFileSync(TOKEN_FILE, JSON.stringify({ refresh_token: token.refresh_token }), { mode: 0o600 });
  try { chmodSync(TOKEN_FILE, 0o600); } catch { /* Windows has no POSIX mode */ }
  console.log(`Signed in. Token saved to ${TOKEN_FILE}`);
}

async function accessToken() {
  if (!existsSync(TOKEN_FILE)) throw new Error("Not signed in. Run: node scripts/gdocs.mjs login");
  const { refresh_token } = JSON.parse(readFileSync(TOKEN_FILE, "utf8"));
  return (await tokenRequest({ refresh_token, grant_type: "refresh_token" })).access_token;
}

// ---------- Docs API ----------

async function docsCall(path, init = {}) {
  const res = await fetch(`${API}/${need("GOOGLE_DOCS_REPORT_ID")}${path}`, {
    ...init,
    headers: { Authorization: `Bearer ${await accessToken()}`, "Content-Type": "application/json" },
  });
  const json = await res.json();
  if (!res.ok) throw new Error(`Docs API ${res.status}: ${json.error?.message ?? "request failed"}`);
  return json;
}

const getDoc = () => docsCall("");

// Headings at the top level of the body, with the character range of each heading paragraph.
export function findHeadings(doc) {
  const out = [];
  for (const el of doc.body.content) {
    const style = el.paragraph?.paragraphStyle;
    const level = style?.namedStyleType?.match(/^HEADING_(\d)$/)?.[1];
    if (!level) continue;
    const text = el.paragraph.elements.map((e) => e.textRun?.content ?? "").join("").trim();
    if (text) out.push({ text, level: Number(level), start: el.startIndex, end: el.endIndex, id: style.headingId });
  }
  return out;
}

const norm = (s) => s.replace(/\s+/g, " ").trim().toLowerCase();

export function pickHeading(headings, wanted) {
  const hits = headings.filter((h) => norm(h.text) === norm(wanted));
  if (hits.length === 1) return hits[0];
  const near = headings.filter((h) => norm(h.text).startsWith(norm(wanted).slice(0, 8))).map((h) => `  - ${h.text}`);
  throw new Error(`${hits.length === 0 ? "No heading" : "More than one heading"} matches "${wanted}".` + (near.length ? `\nClose headings:\n${near.join("\n")}` : ""));
}

// Where new text goes: the end of the section, just before the next heading (or the end of the document).
export function sectionEnd(doc, headings, heading) {
  const next = headings.find((h) => h.start > heading.start);
  const insertAt = (next ? next.start : doc.body.content.at(-1).endIndex) - 1;
  const bodyParagraphs = doc.body.content.filter((el) => el.startIndex >= heading.end && el.endIndex <= insertAt + 1
    && el.paragraph?.elements.some((e) => e.textRun?.content.trim())).length;
  return { insertAt, next, bodyParagraphs };
}

// ---------- Markdown -> Docs requests ----------

const tableCells = (line) => line.trim().replace(/^\|/, "").replace(/\|$/, "").split("|").map((c) => c.trim());
const isTableRule = (line) => /^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)*\|?\s*$/.test(line);

function toTable(lines) {
  const rows = lines.filter((l) => !isTableRule(l)).map(tableCells);
  const bad = rows.findIndex((r) => r.length !== rows[0].length);
  if (bad > 0) throw new Error(`Table row ${bad + 1} has ${rows[bad].length} cells, the header has ${rows[0].length}. A "|" inside a cell is not supported.`);
  return { type: "table", rows, cols: rows[0].length };
}

// Block types: heading, paragraph, bullet, number, table. Code fences are refused instead of degraded.
export function parseMarkdown(src) {
  const blocks = [];
  let para = [];
  let table = [];
  const flush = () => { if (para.length) blocks.push({ type: "paragraph", text: para.join(" ") }); para = []; };
  const closeTable = () => { if (table.length) blocks.push(toTable(table)); table = []; };
  for (const raw of src.split(/\r?\n/)) {
    const line = raw.trimEnd();
    if (/^\s*```/.test(line)) throw new Error("Code fences and Mermaid are not supported. Keep the diagram as a file and place the picture in the Doc by hand.");
    if (/^\s*\|/.test(line)) { flush(); table.push(line); continue; }
    closeTable();
    let m;
    if (!line.trim()) flush();
    else if ((m = line.match(/^(#{1,6})\s+(.*)$/))) { flush(); blocks.push({ type: "heading", level: m[1].length, text: m[2] }); }
    else if ((m = line.match(/^\s*[-*]\s+(.*)$/))) { flush(); blocks.push({ type: "bullet", text: m[1] }); }
    else if ((m = line.match(/^\s*\d+[.)]\s+(.*)$/))) { flush(); blocks.push({ type: "number", text: m[1] }); }
    else para.push(line.trim());
  }
  flush();
  closeTable();
  if (!blocks.length) throw new Error("The file has no text.");
  return blocks;
}

// Splits **bold** and `code` markers out of one line. Returns plain text and spans relative to that text.
function inline(text) {
  let plain = "";
  const spans = [];
  for (const part of text.split(/(\*\*[^*]+\*\*|`[^`]+`)/)) {
    const bold = part.startsWith("**") && part.endsWith("**") && part.length > 4;
    const code = part.startsWith("`") && part.endsWith("`") && part.length > 2;
    const body = bold ? part.slice(2, -2) : code ? part.slice(1, -1) : part;
    if (bold || code) spans.push({ start: plain.length, end: plain.length + body.length, kind: bold ? "bold" : "code" });
    plain += body;
  }
  return { plain, spans };
}

// School report format (university guide on graduation reports): Times New Roman 13, line spacing 1.5,
// 6 pt around paragraphs. Table and figure captions and table text are 12 pt. Captions are centered, with the
// label ("Bảng 2.1", "Hình 2.1") in italics. Sub-headings are 14 pt bold. Change the numbers here, nowhere else.
// Pass --no-format to keep the Doc's own styles instead.
export const FORMAT = { font: "Times New Roman", body: 13, small: 12, heading: 14, lineSpacing: 150, bodySpace: 6, captionSpace: 12, cellSpace: 4 };
const pt = (n) => ({ magnitude: n, unit: "PT" });
const fontStyle = (size) => ({ weightedFontFamily: { fontFamily: FORMAT.font }, fontSize: pt(size) });
const CAPTION = /^(Bảng|Hình) \d+(\.\d+)*\./;

// Builds one atomic batchUpdate. Text goes in with a single insertText, then styles are set by range.
export function buildRequests(blocks, insertAt, format = true) {
  const paragraphs = blocks.map((b) => ({ ...b, ...inline(b.text) }));
  const text = "\n" + paragraphs.map((p) => p.plain).join("\n");
  const requests = [{ insertText: { location: { index: insertAt }, text } }];
  const range = (start, end) => ({ startIndex: start, endIndex: end });
  requests.push({ updateTextStyle: { range: range(insertAt + 1, insertAt + text.length), textStyle: { bold: false, italic: false }, fields: "bold,italic" } });
  let pos = insertAt + 1;
  let run = null;
  for (const p of paragraphs) {
    const start = pos;
    const end = pos + p.plain.length;
    const named = p.type === "heading" ? `HEADING_${p.level}` : "NORMAL_TEXT";
    const caption = p.type === "paragraph" ? p.plain.match(CAPTION) : null;
    let paragraphStyle = { namedStyleType: named };
    let fields = "namedStyleType";
    if (format) {
      const space = caption ? FORMAT.captionSpace : FORMAT.bodySpace;
      paragraphStyle = { ...paragraphStyle, lineSpacing: caption ? 100 : FORMAT.lineSpacing, spaceAbove: pt(space), spaceBelow: pt(space) };
      fields += ",lineSpacing,spaceAbove,spaceBelow";
      if (caption) {
        paragraphStyle.alignment = "CENTER";
        fields += ",alignment";
        if (caption[1] === "Bảng") { paragraphStyle.keepWithNext = true; fields += ",keepWithNext"; }
      }
    }
    requests.push({ updateParagraphStyle: { range: range(start, end + 1), paragraphStyle, fields } });
    if (format) {
      const size = caption ? FORMAT.small : p.type === "heading" ? FORMAT.heading : FORMAT.body;
      const textStyle = p.type === "heading" ? { ...fontStyle(size), bold: true } : fontStyle(size);
      requests.push({ updateTextStyle: { range: range(start, end), textStyle, fields: "weightedFontFamily,fontSize" + (p.type === "heading" ? ",bold" : "") } });
      if (caption) requests.push({ updateTextStyle: { range: range(start, start + caption[0].length - 1), textStyle: { italic: true }, fields: "italic" } });
    }
    const listKind = p.type === "bullet" || p.type === "number" ? p.type : null;
    if (listKind && run?.kind === listKind) run.end = end + 1;
    else { if (run) requests.push(bulletRequest(run)); run = listKind ? { kind: listKind, start, end: end + 1 } : null; }
    for (const s of p.spans) {
      const textStyle = s.kind === "bold" ? { bold: true } : { weightedFontFamily: { fontFamily: "Courier New" } };
      requests.push({ updateTextStyle: { range: range(start + s.start, start + s.end), textStyle, fields: s.kind === "bold" ? "bold" : "weightedFontFamily" } });
    }
    pos = end + 1;
  }
  if (run) requests.push(bulletRequest(run));
  return { requests, paragraphs: paragraphs.length, chars: text.length - 1 };
}

// Step 1 of a write: text segments and empty tables, all at the end of the section, in one atomic batch.
// Every piece goes in at the same index, so pieces are sent last to first and end up in document order.
export function buildPlan(blocks, insertAt, format = true) {
  const segments = [];
  for (const b of blocks) {
    if (b.type === "table") segments.push({ table: b });
    else if (segments.at(-1)?.text) segments.at(-1).text.push(b);
    else segments.push({ text: [b] });
  }
  const requests = [];
  let paragraphs = 0;
  let chars = 0;
  for (const seg of segments.reverse()) {
    if (seg.table) requests.push({ insertTable: { location: { index: insertAt }, rows: seg.table.rows.length, columns: seg.table.cols } });
    else {
      const built = buildRequests(seg.text, insertAt, format);
      requests.push(...built.requests);
      paragraphs += built.paragraphs;
      chars += built.chars;
    }
  }
  return { requests, paragraphs, chars, tables: blocks.filter((b) => b.type === "table") };
}

// Step 2 of a write: the empty tables are now in the Doc, so read their real cell positions and fill them.
// Cells are filled last to first so earlier positions do not move. The header row is bold.
export function buildTableFill(doc, heading, tables, format = true) {
  const headings = findHeadings(doc);
  const h = headings.find((x) => norm(x.text) === norm(heading.text));
  if (!h) throw new Error("The heading disappeared while the tables were being added.");
  const next = headings.find((x) => x.start > h.start);
  const found = doc.body.content.filter((el) => el.table && el.startIndex >= h.end && (!next || el.endIndex <= next.start)).slice(-tables.length);
  const empty = (t) => t.tableRows.every((r) => r.tableCells.every((c) => c.content.every((p) => !p.paragraph?.elements.some((e) => e.textRun?.content.trim()))));
  const fits = found.length === tables.length && found.every((el, i) => el.table.rows === tables[i].rows.length && el.table.columns === tables[i].cols && empty(el.table));
  if (!fits) throw new Error("Could not find the new empty tables in the section. Nothing was filled; check the Doc.");
  const requests = [];
  for (let t = tables.length - 1; t >= 0; t--) {
    for (let r = tables[t].rows.length - 1; r >= 0; r--) {
      for (let c = tables[t].cols - 1; c >= 0; c--) {
        const text = inline(tables[t].rows[r][c]).plain;
        if (!text) continue;
        const index = found[t].table.tableRows[r].tableCells[c].content[0].startIndex;
        requests.push({ insertText: { location: { index }, text } });
        if (format) {
          const cell = { startIndex: index, endIndex: index + text.length };
          requests.push({ updateTextStyle: { range: cell, textStyle: fontStyle(FORMAT.small), fields: "weightedFontFamily,fontSize" } });
          requests.push({ updateParagraphStyle: { range: cell, paragraphStyle: { lineSpacing: 100, spaceAbove: pt(FORMAT.cellSpace), spaceBelow: pt(FORMAT.cellSpace) }, fields: "lineSpacing,spaceAbove,spaceBelow" } });
        }
        if (r === 0) requests.push({ updateTextStyle: { range: { startIndex: index, endIndex: index + text.length }, textStyle: { bold: true }, fields: "bold" } });
      }
    }
  }
  return requests;
}

// Applies the school format to text already in one section (between its heading and the next heading).
// It changes font, size, spacing and caption alignment only. It never changes words.
export function buildFormatRequests(doc, heading, next) {
  const range = (startIndex, endIndex) => ({ startIndex, endIndex });
  const requests = [];
  let paragraphs = 0;
  let tableCells = 0;
  for (const el of doc.body.content) {
    if (el.startIndex < heading.end || (next && el.endIndex > next.start)) continue;
    if (el.paragraph) {
      const text = el.paragraph.elements.map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
      if (!text.trim() || /^HEADING_/.test(el.paragraph.paragraphStyle?.namedStyleType ?? "")) continue;
      const caption = text.match(CAPTION);
      const space = caption ? FORMAT.captionSpace : FORMAT.bodySpace;
      const paragraphStyle = { lineSpacing: caption ? 100 : FORMAT.lineSpacing, spaceAbove: pt(space), spaceBelow: pt(space) };
      let fields = "lineSpacing,spaceAbove,spaceBelow";
      if (caption) {
        Object.assign(paragraphStyle, { alignment: "CENTER", keepWithNext: caption[1] === "Bảng" });
        fields += ",alignment,keepWithNext";
      }
      requests.push({ updateParagraphStyle: { range: range(el.startIndex, el.endIndex), paragraphStyle, fields } });
      requests.push({ updateTextStyle: { range: range(el.startIndex, el.startIndex + text.length), textStyle: fontStyle(caption ? FORMAT.small : FORMAT.body), fields: "weightedFontFamily,fontSize" } });
      if (caption) requests.push({ updateTextStyle: { range: range(el.startIndex, el.startIndex + caption[0].length - 1), textStyle: { italic: true }, fields: "italic" } });
      paragraphs++;
    } else if (el.table) {
      for (const row of el.table.tableRows) for (const c of row.tableCells) for (const cp of c.content) {
        const len = (cp.paragraph?.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "").length;
        if (!len) continue;
        requests.push({ updateTextStyle: { range: range(cp.startIndex, cp.startIndex + len), textStyle: fontStyle(FORMAT.small), fields: "weightedFontFamily,fontSize" } });
        requests.push({ updateParagraphStyle: { range: range(cp.startIndex, cp.endIndex), paragraphStyle: { lineSpacing: 100, spaceAbove: pt(FORMAT.cellSpace), spaceBelow: pt(FORMAT.cellSpace) }, fields: "lineSpacing,spaceAbove,spaceBelow" } });
        tableCells++;
      }
    }
  }
  return { requests, paragraphs, tableCells };
}

const bulletRequest = (run) => ({
  createParagraphBullets: {
    range: { startIndex: run.start, endIndex: run.end },
    bulletPreset: run.kind === "bullet" ? "BULLET_DISC_CIRCLE_SQUARE" : "NUMBERED_DECIMAL_ALPHA_ROMAN",
  },
});

// ---------- commands ----------

function flag(args, name) {
  const i = args.indexOf(`--${name}`);
  return i === -1 ? undefined : args[i + 1];
}

async function main() {
  loadEnv();
  const [cmd, ...args] = process.argv.slice(2);
  if (cmd === "login") return login();
  if (cmd === "toc") {
    for (const h of findHeadings(await getDoc())) console.log(`${"  ".repeat(h.level - 1)}${h.text}`);
    return;
  }
  if (cmd === "get-url") {
    const doc = await getDoc();
    const h = pickHeading(findHeadings(doc), flag(args, "heading") ?? "");
    console.log(`https://docs.google.com/document/d/${doc.documentId}/edit#heading=${h.id}`);
    return;
  }
  if (cmd === "format-section") {
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const heading = pickHeading(headings, flag(args, "heading") ?? "");
    const next = headings.find((h) => h.start > heading.start);
    const plan = buildFormatRequests(doc, heading, next);
    console.log(`Heading : ${heading.text}`);
    console.log(`Formats : ${plan.paragraphs} paragraph(s), ${plan.tableCells} table cell(s). Words are not changed.`);
    if (!plan.requests.length) return;
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: plan.requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "insert-after-heading") {
    const file = flag(args, "file");
    if (!file) throw new Error("--file is required.");
    const blocks = parseMarkdown(readFileSync(file, "utf8"));
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const heading = pickHeading(headings, flag(args, "heading") ?? "");
    const { insertAt, next, bodyParagraphs } = sectionEnd(doc, headings, heading);
    const format = !args.includes("--no-format");
    const plan = buildPlan(blocks, insertAt, format);
    console.log(`Heading : ${heading.text}`);
    console.log(`Before  : ${next ? next.text : "(end of document)"}`);
    console.log(`Adds    : ${plan.paragraphs} paragraphs, ${plan.chars} characters, ${plan.tables.length} table(s). Nothing is deleted.`);
    if (bodyParagraphs) console.log(`Warning : this section already has ${bodyParagraphs} paragraph(s); the new text goes after them.`);
    for (const b of blocks.slice(0, 5)) console.log(`  [${b.type}] ${b.type === "table" ? `${b.rows.length} rows x ${b.cols} columns` : b.text.slice(0, 90)}`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    const send = (requests, revision) => docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: revision } }) });
    await send(plan.requests, doc.revisionId);
    if (plan.tables.length) {
      const after = await getDoc();
      try { await send(buildTableFill(after, heading, plan.tables, format), after.revisionId); }
      catch (e) { throw new Error(`Text and empty tables were added, but filling the tables failed: ${e.message}\nFill or delete the empty tables by hand.`); }
    }
    console.log("\nWritten.");
    return;
  }
  throw new Error("Usage: node scripts/gdocs.mjs login | toc | get-url --heading <text> | insert-after-heading --heading <text> --file <md> [--yes] [--no-format] | format-section --heading <text> [--yes]");
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  main().catch((e) => { console.error(e.message); process.exitCode = 1; });
}
