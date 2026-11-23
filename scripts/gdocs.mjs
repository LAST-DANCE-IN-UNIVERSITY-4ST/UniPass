#!/usr/bin/env node
// Reads the UniPass thesis Google Doc and adds text under one heading. It never deletes or rewrites text.
//   node scripts/gdocs.mjs login                                   sign in once per machine
//   node scripts/gdocs.mjs toc                                     list headings
//   node scripts/gdocs.mjs get-url --heading "2.2.3. ..."          link to one heading
//   node scripts/gdocs.mjs insert-after-heading --heading "..." --file section.md [--yes] [--at-top | --after-text "<paragraph>"]
//   ... --list   for DANH MỤC BẢNG BIỂU / HÌNH ẢNH: one line per paragraph, no caption style, no indent
//   node scripts/gdocs.mjs read-section --heading "..."                read-only: paragraphs and table rows of one section
//   node scripts/gdocs.mjs append-rows --heading "..." --file rows.md [--yes]   add rows below the last table of a section
//   node scripts/gdocs.mjs add-column --heading "..." --file col.md [--yes]      add one column at the right end of the last table
//   node scripts/gdocs.mjs set-cells --heading "..." --file cells.md [--yes]      replace the text of named cells (the only command that replaces text)
//   node scripts/gdocs.mjs fit-table --heading "..." --widths 7,14,29,50 [--yes]   set column widths as percentages of the text width
//   (add-column also takes --widths, one percentage per column including the new one)
//   node scripts/gdocs.mjs format-section --heading "..." [--yes]    apply the school format to text already in a section
//   node scripts/gdocs.mjs link-citations [--only "48-56"] [--fix-wrong] [--yes]   link each unlinked "[n]" to the URL / DOI of reference n
//     (style only, no text change); --fix-wrong also resets links of those numbers that point elsewhere than their entry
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

// In a table cell "<br>" is a line break: each step of a scenario table sits on its own line.
const cellInline = (text) => inline(String(text).replace(/<br\s*\/?>/gi, "\n"));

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
// 6 pt around paragraphs. Table and figure captions and table text are 12 pt. Captions are centered and the whole
// caption line is bold and italic, label and title. Sub-headings are 14 pt bold. Change the numbers here, nowhere else.
// Pass --no-format to keep the Doc's own styles instead.
export const FORMAT = { font: "Times New Roman", body: 13, small: 12, heading: 14, lineSpacing: 150, bodySpace: 6, captionSpace: 12, cellSpace: 4, firstLine: 36 };
const pt = (n) => ({ magnitude: n, unit: "PT" });
const fontStyle = (size) => ({ weightedFontFamily: { fontFamily: FORMAT.font }, fontSize: pt(size) });
// A caption is "Bảng 2.1. Tên" or "Hình 2.1. Tên": a period and a space after the number. A sentence such as
// "Hình 2.1 cho thấy…" or a list line such as "Bảng 2.1 Tên" is not a caption.
const CAPTION = /^(Bảng|Hình) \d+(\.\d+)*\.\s/;

// Builds one atomic batchUpdate. Text goes in with a single insertText, then styles are set by range.
// list = true is for the lines of DANH MỤC BẢNG BIỂU and DANH MỤC HÌNH ẢNH: body font, no first-line indent,
// and a line that starts with "Bảng x.y" is not treated as a caption (no centering, no italics).
export function buildRequests(blocks, insertAt, format = true, list = false) {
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
    const caption = p.type === "paragraph" && !list ? p.plain.match(CAPTION) : null;
    let paragraphStyle = { namedStyleType: named };
    let fields = "namedStyleType";
    if (format) {
      const space = caption ? FORMAT.captionSpace : FORMAT.bodySpace;
      paragraphStyle = { ...paragraphStyle, lineSpacing: caption ? 100 : FORMAT.lineSpacing, spaceAbove: pt(space), spaceBelow: pt(space) };
      fields += ",lineSpacing,spaceAbove,spaceBelow";
      if (p.type === "paragraph" && !caption && !list) { paragraphStyle.indentFirstLine = pt(FORMAT.firstLine); fields += ",indentFirstLine"; }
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
      if (caption) requests.push({ updateTextStyle: { range: range(start, end), textStyle: { bold: true, italic: true }, fields: "bold,italic" } });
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
export function buildPlan(blocks, insertAt, format = true, list = false) {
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
      const built = buildRequests(seg.text, insertAt, format, list);
      requests.push(...built.requests);
      paragraphs += built.paragraphs;
      chars += built.chars;
    }
  }
  return { requests, paragraphs, chars, tables: blocks.filter((b) => b.type === "table") };
}

// Step 2 of a write: the empty tables are now in the Doc, so read their real cell positions and fill them.
// Cells are filled last to first so earlier positions do not move. The header row is bold.
export function buildTableFill(doc, heading, tables, format = true, atTop = false) {
  const headings = findHeadings(doc);
  const h = headings.find((x) => norm(x.text) === norm(heading.text));
  if (!h) throw new Error("The heading disappeared while the tables were being added.");
  const next = headings.find((x) => x.start > h.start);
  const foundAll = doc.body.content.filter((el) => el.table && el.startIndex >= h.end && (!next || el.endIndex <= next.start));
  const found = atTop ? foundAll.slice(0, tables.length) : foundAll.slice(-tables.length);
  const empty = (t) => t.tableRows.every((r) => r.tableCells.every((c) => c.content.every((p) => !p.paragraph?.elements.some((e) => e.textRun?.content.trim()))));
  const fits = found.length === tables.length && found.every((el, i) => el.table.rows === tables[i].rows.length && el.table.columns === tables[i].cols && empty(el.table));
  if (!fits) throw new Error("Could not find the new empty tables in the section. Nothing was filled; check the Doc.");
  const requests = [];
  for (let t = tables.length - 1; t >= 0; t--) {
    for (let r = tables[t].rows.length - 1; r >= 0; r--) {
      for (let c = tables[t].cols - 1; c >= 0; c--) {
        const text = cellInline(tables[t].rows[r][c]).plain;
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

// The last table of a section, or undefined.
const lastTable = (doc, heading) => {
  const headings = findHeadings(doc);
  const h = headings.find((x) => norm(x.text) === norm(heading.text));
  const next = headings.find((x) => x.start > h.start);
  return doc.body.content.filter((el) => el.table && el.startIndex >= h.end && (!next || el.endIndex <= next.start)).at(-1);
};

const cellText = (cell) => cell.content.map((p) => (p.paragraph?.elements ?? []).map((e) => e.textRun?.content ?? "").join("")).join("").replace(/\n/g, " ").trim();

// Read-only view of one section: paragraphs as text, tables as "a | b | c" rows.
export function describeSection(doc, heading, next) {
  const lines = [];
  for (const el of doc.body.content) {
    if (el.startIndex < heading.end || (next && el.endIndex > next.start)) continue;
    if (el.paragraph) {
      const text = el.paragraph.elements.map((e) => e.textRun?.content ?? "").join("").trim();
      if (text) lines.push(text);
    } else if (el.table) {
      lines.push(`[table ${el.table.rows} rows x ${el.table.columns} columns]`);
      for (const row of el.table.tableRows) lines.push("  " + row.tableCells.map(cellText).join(" | "));
    }
  }
  return lines;
}

// append-rows step 1. Rows that are already empty at the bottom of the section's last table are used first;
// only the rest are added, below the last row.
export function buildRowInsert(doc, heading, count) {
  const table = lastTable(doc, heading);
  if (!table) throw new Error("This section has no table. Use insert-after-heading with a markdown table to create one.");
  const tableRows = table.table.tableRows;
  let trailingEmpty = 0;
  while (trailingEmpty < tableRows.length - 1 && tableRows.at(-1 - trailingEmpty).tableCells.every((c) => !cellText(c))) trailingEmpty++;
  const added = Math.max(0, count - trailingEmpty);
  const last = table.table.rows - 1;
  const requests = Array.from({ length: added }, () => ({ insertTableRow: { tableCellLocation: { tableStartLocation: { index: table.startIndex }, rowIndex: last, columnIndex: 0 }, insertBelow: true } }));
  return { requests, columns: table.table.columns, rowsBefore: table.table.rows, fillFrom: table.table.rows - trailingEmpty, reused: Math.min(count, trailingEmpty), added };
}

// append-rows step 2: fill the target rows. Cells go last to first so positions do not move.
export function buildRowFill(doc, heading, fillFrom, expectedRows, rows, format = true) {
  const table = lastTable(doc, heading);
  if (!table || table.table.rows !== expectedRows) throw new Error("The rows were not found where expected. Check the Doc.");
  const requests = [];
  for (let r = rows.length - 1; r >= 0; r--) {
    for (let c = rows[r].length - 1; c >= 0; c--) {
      const text = cellInline(rows[r][c]).plain;
      if (!text) continue;
      const index = table.table.tableRows[fillFrom + r].tableCells[c].content[0].startIndex;
      requests.push({ insertText: { location: { index }, text } });
      const range = { startIndex: index, endIndex: index + text.length };
      requests.push({ updateTextStyle: { range, textStyle: { ...(format ? fontStyle(FORMAT.small) : {}), bold: false }, fields: (format ? "weightedFontFamily,fontSize," : "") + "bold" } });
      if (format) requests.push({ updateParagraphStyle: { range, paragraphStyle: { lineSpacing: 100, spaceAbove: pt(FORMAT.cellSpace), spaceBelow: pt(FORMAT.cellSpace) }, fields: "lineSpacing,spaceAbove,spaceBelow" } });
    }
  }
  return requests;
}

// add-column step 1: one empty column to the right of the last column of the section's last table.
export function buildColumnInsert(doc, heading) {
  const table = lastTable(doc, heading);
  if (!table) throw new Error("This section has no table.");
  const columns = table.table.columns;
  return { request: { insertTableColumn: { tableCellLocation: { tableStartLocation: { index: table.startIndex }, rowIndex: 0, columnIndex: columns - 1 }, insertRight: true } }, rows: table.table.rows, columns };
}

// add-column step 2: fill the new column, one text per row, first row bold. Last to first so positions do not move.
export function buildColumnFill(doc, heading, columnsBefore, cells, format = true) {
  const table = lastTable(doc, heading);
  if (!table || table.table.columns !== columnsBefore + 1 || table.table.rows !== cells.length) throw new Error("The new column was not found where expected. Check the Doc.");
  const requests = [];
  for (let r = cells.length - 1; r >= 0; r--) {
    const text = cellInline(cells[r]).plain;
    if (!text) continue;
    const index = table.table.tableRows[r].tableCells[columnsBefore].content[0].startIndex;
    requests.push({ insertText: { location: { index }, text } });
    const range = { startIndex: index, endIndex: index + text.length };
    requests.push({ updateTextStyle: { range, textStyle: { ...(format ? fontStyle(FORMAT.small) : {}), bold: r === 0 }, fields: (format ? "weightedFontFamily,fontSize," : "") + "bold" } });
    if (format) requests.push({ updateParagraphStyle: { range, paragraphStyle: { lineSpacing: 100, spaceAbove: pt(FORMAT.cellSpace), spaceBelow: pt(FORMAT.cellSpace) }, fields: "lineSpacing,spaceAbove,spaceBelow" } });
  }
  return requests;
}

// set-cells: replace the text of the named cells (row and column count from 1) in the section's last table.
// Each edit deletes the old text of that one cell and writes the new text. Last cell first so positions do not move.
export function buildCellEdits(doc, heading, edits, format = true) {
  const table = lastTable(doc, heading);
  if (!table) throw new Error("This section has no table.");
  for (const e of edits) {
    if (e.row < 1 || e.row > table.table.rows || e.col < 1 || e.col > table.table.columns) throw new Error(`Cell row ${e.row}, column ${e.col} is outside the table (${table.table.rows} x ${table.table.columns}).`);
  }
  const before = [];
  const requests = [];
  for (const e of [...edits].sort((a, b) => b.row - a.row || b.col - a.col)) {
    const cell = table.table.tableRows[e.row - 1].tableCells[e.col - 1];
    const startIndex = cell.content[0].startIndex;
    const endIndex = cell.content.at(-1).endIndex - 1;
    before.push({ ...e, old: cellText(cell) });
    if (endIndex > startIndex) requests.push({ deleteContentRange: { range: { startIndex, endIndex } } });
    const text = cellInline(e.text).plain;
    requests.push({ insertText: { location: { index: startIndex }, text } });
    const range = { startIndex, endIndex: startIndex + text.length };
    requests.push({ updateTextStyle: { range, textStyle: { ...(format ? fontStyle(FORMAT.small) : {}), bold: e.row === 1 }, fields: (format ? "weightedFontFamily,fontSize," : "") + "bold" } });
  }
  return { requests, before: before.reverse() };
}

// fit-table: set the width of every column of the section's last table as a percentage of the text area
// (page width minus the left and right margins), so the table never runs past the margins.
export function buildTableFit(doc, heading, percents) {
  const table = lastTable(doc, heading);
  if (!table) throw new Error("This section has no table.");
  if (percents.length !== table.table.columns) throw new Error(`--widths has ${percents.length} numbers, the table has ${table.table.columns} columns.`);
  const sum = percents.reduce((a, b) => a + b, 0);
  if (percents.some((p) => !(p > 0)) || Math.abs(sum - 100) > 0.5) throw new Error(`--widths must be positive numbers that add up to 100 (got ${sum}).`);
  const style = doc.documentStyle ?? {};
  const [page, left, right] = [style.pageSize?.width?.magnitude, style.marginLeft?.magnitude, style.marginRight?.magnitude];
  if (![page, left, right].every(Number.isFinite)) throw new Error("The page width or the margins were not found in the document.");
  const usable = page - left - right;
  const current = (table.table.tableStyle?.tableColumnProperties ?? []).map((p) => p.width?.magnitude ?? null);
  const widths = percents.map((p) => Math.round(usable * p / 10) / 10);
  const requests = widths.map((width, i) => ({
    updateTableColumnProperties: { tableStartLocation: { index: table.startIndex }, columnIndices: [i], tableColumnProperties: { widthType: "FIXED_WIDTH", width: { magnitude: width, unit: "PT" } }, fields: "width,widthType" },
  }));
  return { requests, usable, current, widths };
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
      if (caption) requests.push({ updateTextStyle: { range: range(el.startIndex, el.startIndex + text.length), textStyle: { bold: true, italic: true }, fields: "bold,italic" } });
      paragraphs++;
    } else if (el.table) {
      // The first row of a table holds the column titles and is bold; the other rows are not.
      for (const [rowIndex, row] of el.table.tableRows.entries()) for (const c of row.tableCells) for (const cp of c.content) {
        const len = (cp.paragraph?.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "").length;
        if (!len) continue;
        requests.push({ updateTextStyle: { range: range(cp.startIndex, cp.startIndex + len), textStyle: { ...fontStyle(FORMAT.small), bold: rowIndex === 0 }, fields: "weightedFontFamily,fontSize,bold" } });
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

// ---------- citation links ----------

// Every paragraph of the body, tables included, in document order.
function allParagraphs(content, out = []) {
  for (const el of content ?? []) {
    if (el.paragraph) out.push(el);
    for (const row of el.table?.tableRows ?? []) for (const cell of row.tableCells) allParagraphs(cell.content, out);
  }
  return out;
}

const linkKind = (link) => (link.bookmarkId || link.bookmark ? "bookmark" : link.headingId || link.heading ? "heading" : link.url ? "url" : "other");
const linkTarget = (link) => link.bookmarkId ?? link.bookmark?.id ?? link.headingId ?? link.heading?.id ?? link.url;

// Where reference n sends the reader: the URL written in its entry, else its DOI, else the reference list heading
// (the Docs API cannot create a bookmark on the entry).
function referenceLink(entryText, refHeading) {
  const urls = entryText.match(/https?:\/\/[^\s,;]+/g);
  if (urls) return { url: urls.at(-1).replace(/[.)]+$/, "") };
  const doi = entryText.match(/\bDOI\s+(10\.\d{4,9}\/[^\s,;]+)/i);
  if (doi) return { url: `https://doi.org/${doi[1].replace(/[.)]+$/, "")}` };
  return { headingId: refHeading.id };
}

const sameTarget = (a, b) => String(linkTarget(a) ?? "").replace(/\/+$/, "") === String(linkTarget(b) ?? "").replace(/\/+$/, "");

// Links each "[n]" that has no link yet to the source of reference n (see referenceLink). Links that already exist are
// never changed; the ones that point somewhere else than their entry are only reported.
// Only the link style of the "n" characters changes; no text is added or removed.
export function buildCitationLinks(doc, refHeadingText, fromHeadingText, only = null, fixWrong = false) {
  const headings = findHeadings(doc);
  const refHeading = pickHeading(headings, refHeadingText);
  const refNext = headings.find((h) => h.start > refHeading.start);
  const fromStart = fromHeadingText ? pickHeading(headings, fromHeadingText).start : 0;
  const inRefs = (i) => i >= refHeading.start && (!refNext || i < refNext.start);
  const refs = new Map();
  const markers = [];
  for (const p of allParagraphs(doc.body.content)) {
    const runs = p.paragraph.elements.filter((e) => e.textRun);
    const text = runs.map((e) => e.textRun.content).join("");
    if (inRefs(p.startIndex)) {
      const m = text.match(/^\s*\[(\d+)\]/);
      if (m) refs.set(Number(m[1]), referenceLink(text, refHeading));
      continue;
    }
    if (p.startIndex < fromStart) continue;
    // A marker may be split over several runs (a link on part of it): scan the paragraph text and map back to runs.
    const spans = [];
    let at = 0;
    for (const e of runs) {
      spans.push({ from: at, to: at + e.textRun.content.length, doc: e.startIndex, link: e.textRun.textStyle?.link });
      at += e.textRun.content.length;
    }
    const docIndex = (i) => { const s = spans.find((x) => i >= x.from && i < x.to); return s ? s.doc + (i - s.from) : null; };
    const linksOver = (from, to) => spans.filter((s) => s.from < to && s.to > from);
    for (const m of text.matchAll(/\[(\d+)\]/g)) {
      const start = docIndex(m.index);
      const last = docIndex(m.index + m[0].length - 1);
      if (start == null || last == null || last - start !== m[0].length - 1) continue;
      const over = linksOver(m.index, m.index + m[0].length);
      // Linked = every character of "[n]" carries the same link; anything less is redone on the whole marker.
      const link = over.every((s) => s.link && sameTarget(s.link, over[0].link)) ? over[0].link : undefined;
      markers.push({ n: Number(m[1]), start, end: last + 1, link, partial: !link && over.some((s) => s.link), context: text.slice(Math.max(0, m.index - 30), m.index).replace(/\s+/g, " ") });
    }
  }
  const linkKinds = {};
  const wrong = [];
  for (const mk of markers.filter((x) => x.link)) {
    linkKinds[linkKind(mk.link)] = (linkKinds[linkKind(mk.link)] ?? 0) + 1;
    if (refs.has(mk.n) && !sameTarget(mk.link, refs.get(mk.n))) wrong.push({ n: mk.n, now: linkTarget(mk.link), entry: linkTarget(refs.get(mk.n)), context: mk.context, start: mk.start, end: mk.end });
  }
  const todo = [];
  const missing = new Set();
  const requests = [];
  const sectionOf = (i) => headings.filter((h) => h.start < i).at(-1)?.text ?? "(before the first heading)";
  for (const mk of markers.filter((x) => !x.link && (!only || only.has(x.n)))) {
    if (!refs.has(mk.n)) { missing.add(mk.n); continue; }
    const link = refs.get(mk.n);
    todo.push({ n: mk.n, target: `${linkKind(link)} ${linkTarget(link)}`, context: mk.context, section: sectionOf(mk.start) });
    requests.push({ updateTextStyle: { range: { startIndex: mk.start, endIndex: mk.end }, textStyle: { link }, fields: "link" } });
  }
  // --fix-wrong: a link that points elsewhere than its entry is set to the entry's target, only for the numbers in --only.
  if (fixWrong) {
    if (!only) throw new Error("--fix-wrong needs --only, so links of other chapters are never changed by accident.");
    for (const w of wrong.filter((x) => only.has(x.n))) requests.push({ updateTextStyle: { range: { startIndex: w.start, endIndex: w.end }, textStyle: { link: refs.get(w.n) }, fields: "link" } });
  }
  const viaUrl = [...refs.values()].filter((l) => l.url).length;
  return { refHeading: refHeading.text, refs, viaUrl, total: markers.length, linked: markers.filter((x) => x.link).length, linkKinds, todo, wrong, missing, requests };
}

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
  if (cmd === "read-section") {
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const heading = pickHeading(headings, flag(args, "heading") ?? "");
    const next = headings.find((h) => h.start > heading.start);
    console.log(`Heading : ${heading.text}\n`);
    for (const line of describeSection(doc, heading, next)) console.log(line);
    return;
  }
  if (cmd === "inventory") {
    // Read-only. Walks the body in order and prints headings, captions ("Bảng/Hình n.m."), tables and pictures,
    // so a caption can be checked against the picture or table next to it.
    const doc = await getDoc();
    for (const el of doc.body.content) {
      if (el.table) { console.log(`  [table ${el.table.rows} rows x ${el.table.columns} columns]`); continue; }
      if (!el.paragraph) continue;
      const text = el.paragraph.elements.map((e) => e.textRun?.content ?? "").join("").trim();
      const pics = el.paragraph.elements.filter((e) => e.inlineObjectElement || e.positionedObjectElement).length;
      const style = el.paragraph.paragraphStyle?.namedStyleType ?? "";
      if (/^HEADING_/.test(style) && text) console.log(`## ${text}`);
      else if (pics) console.log(`  [picture x${pics}]${text ? " " + text : ""}`);
      else if (CAPTION.test(text) || /^(Bảng|Hình) \d+\.x\./.test(text)) console.log(`  ${text}`);
    }
    return;
  }
  if (cmd === "renumber") {
    // Renames captions. The file holds one pair per line: "| old caption | new caption |", each the full caption
    // line ("Hình 4.1. Tên"). Every occurrence in the Doc is renamed, the list pages included. Only the label
    // changes; the title is repeated so that two captions never match each other.
    const file = flag(args, "file");
    if (!file) throw new Error("--file is required.");
    const pairs = readFileSync(file, "utf8").split(/\r?\n/).filter((l) => /^\s*\|/.test(l) && !isTableRule(l)).map(tableCells)
      .map(([from, to]) => ({ from, to }));
    const label = /^(Bảng|Hình) \d+\.(\d+|x)\.\s/; // "4.x" marks a caption whose number is not set yet
    if (!pairs.length || pairs.some((p) => !label.test(p.from) || !CAPTION.test(p.to) || p.from === p.to)) throw new Error('Each line must be "| old caption | new caption |", both starting "Bảng n.m." or "Hình n.m.", and different.');
    const olds = new Set(pairs.map((p) => p.from));
    if (olds.size !== pairs.length) throw new Error("The same old caption appears twice in the file.");
    // A renamed caption must not become another pair's old text (it would be renamed twice), and an old text must not
    // be the start of another old text (a shorter match would hit a longer caption).
    for (const p of pairs) {
      if (olds.has(p.to)) throw new Error(`"${p.to}" is also an old caption in the file; the rename would chain.`);
      for (const o of olds) if (o !== p.from && o.startsWith(p.from)) throw new Error(`"${p.from}" is the start of another old caption "${o}".`);
    }
    const doc = await getDoc();
    const all = allParagraphs(doc.body.content).map((el) => el.paragraph.elements.map((e) => e.textRun?.content ?? "").join("")).join("\n");
    let missing = 0;
    for (const p of pairs) {
      const hits = all.split(p.from).length - 1;
      if (!hits) missing++;
      console.log(`${hits} x  ${p.from}  ->  ${p.to}${hits ? "" : "   (NOT FOUND, skipped)"}`);
    }
    console.log(`\n${pairs.length - missing} caption(s) will change. Only the label inside a caption is replaced. Nothing is deleted.`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    const requests = pairs.filter((p) => all.includes(p.from)).map((p) => ({ replaceAllText: { containsText: { text: p.from, matchCase: true }, replaceText: p.to } }));
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "edit-list") {
    // Edits single lines of the list page (the section of --heading, default DANH MỤC BẢNG BIỂU). One op per line:
    //   | - | caption |            deletes the line whose whole text is exactly this caption
    //   | anchor | new caption |    inserts a new line right after the line whose whole text is exactly the anchor
    // Ops run in file order, each on the Doc as the one before left it. Only lines inside the list section are touched.
    const file = flag(args, "file");
    if (!file) throw new Error("--file is required.");
    const ops = readFileSync(file, "utf8").split(/\r?\n/).filter((l) => /^\s*\|/.test(l) && !isTableRule(l)).map(tableCells)
      .map(([a, b]) => (a === "-" ? { del: b } : { anchor: a, add: b }));
    if (!ops.length || ops.some((o) => !(o.del ?? o.add))) throw new Error('Each line must be "| - | caption |" or "| anchor | new caption |".');
    const wanted = flag(args, "heading") ?? "DANH MỤC BẢNG BIỂU";
    const listParas = (doc) => {
      const headings = findHeadings(doc);
      const heading = pickHeading(headings, wanted);
      const next = headings.find((h) => h.start > heading.start);
      return doc.body.content.filter((el) => el.paragraph && el.startIndex >= heading.end && (!next || el.endIndex <= next.start))
        .map((el) => ({ el, text: el.paragraph.elements.map((e) => e.textRun?.content ?? "").join("").trim() }));
    };
    const find = (doc, text) => { const hits = listParas(doc).filter((p) => p.text === text); return hits.length === 1 ? hits[0] : hits.length ? null : undefined; };
    const yes = args.includes("--yes");
    let bad = 0;
    for (const op of ops) {
      const key = op.del ?? op.anchor;
      const label = op.del ? `delete  ${op.del}` : `insert  ${op.add}   (after: ${op.anchor})`;
      // Someone else may edit the Doc between the read and the write; then the revision no longer matches. Read again and retry.
      for (let attempt = 1; ; attempt++) {
        const doc = await getDoc();
        const hit = find(doc, key);
        if (!hit) { bad++; console.log(`${label}   (${hit === null ? "ANCHOR MATCHES MORE THAN ONE LINE" : "LINE NOT FOUND"}, skipped)`); break; }
        if (attempt === 1) console.log(label);
        if (!yes) break;
        const { startIndex, endIndex } = hit.el;
        const requests = op.del
          ? [{ deleteContentRange: { range: { startIndex, endIndex } } }]
          : [{ insertText: { location: { index: endIndex - 1 }, text: `\n${op.add}` } }];
        try { await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) }); break; }
        catch (e) { if (attempt >= 4 || !/revision/i.test(e.message)) throw e; }
      }
    }
    console.log(yes ? `\nWritten. ${bad} op(s) skipped.` : `\nDry run (anchors are checked against the Doc as it is now, so an anchor that a rename creates shows NOT FOUND until the rename is written). Nothing was written. Add --yes to write.`);
    return;
  }
  if (cmd === "append-rows") {
    const file = flag(args, "file");
    if (!file) throw new Error("--file is required.");
    // The file holds table rows only, one "| a | b |" line per row. No header, no separator line.
    const rows = readFileSync(file, "utf8").split(/\r?\n/).filter((l) => /^\s*\|/.test(l) && !isTableRule(l)).map(tableCells);
    if (!rows.length) throw new Error("The file has no table rows.");
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const heading = pickHeading(headings, flag(args, "heading") ?? "");
    const plan = buildRowInsert(doc, heading, rows.length);
    const bad = rows.findIndex((r) => r.length !== plan.columns);
    if (bad >= 0) throw new Error(`Row ${bad + 1} has ${rows[bad].length} cells, the table has ${plan.columns} columns.`);
    console.log(`Heading : ${heading.text}`);
    console.log(`Adds    : ${rows.length} row(s) to the last table (${plan.rowsBefore} rows now): ${plan.reused} fill empty rows at the bottom, ${plan.added} are new rows. Nothing is deleted.`);
    for (const r of rows.slice(0, 8)) console.log("  " + r.join(" | "));
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    const format = !args.includes("--no-format");
    const send = (requests, revision) => docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: revision } }) });
    if (plan.requests.length) await send(plan.requests, doc.revisionId);
    const after = await getDoc();
    try { await send(buildRowFill(after, heading, plan.fillFrom, plan.rowsBefore + plan.added, rows, format), after.revisionId); }
    catch (e) { throw new Error(`Empty rows were added, but filling them failed: ${e.message}\nFill or delete the empty rows by hand.`); }
    console.log("\nWritten.");
    return;
  }
  if (cmd === "add-column") {
    const file = flag(args, "file");
    if (!file) throw new Error("--file is required.");
    // The file holds one cell per line, "| text |": the first line is the column title, then one line per row.
    const cells = readFileSync(file, "utf8").split(/\r?\n/).filter((l) => /^\s*\|/.test(l) && !isTableRule(l)).map((l) => tableCells(l)[0]);
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const heading = pickHeading(headings, flag(args, "heading") ?? "");
    const plan = buildColumnInsert(doc, heading);
    const widthsArg = flag(args, "widths") ? flag(args, "widths").split(",").map((x) => Number(x.trim())) : null;
    if (widthsArg && (widthsArg.length !== plan.columns + 1 || widthsArg.some((x) => !(x > 0)) || Math.abs(widthsArg.reduce((a, b) => a + b, 0) - 100) > 0.5)) throw new Error(`--widths needs ${plan.columns + 1} positive numbers that add up to 100.`);
    if (cells.length !== plan.rows) throw new Error(`The file has ${cells.length} lines, the table has ${plan.rows} rows (title row included).`);
    console.log(`Heading : ${heading.text}`);
    console.log(`Adds    : one column at the right end of the last table (${plan.columns} columns now, ${plan.columns + 1} after). Nothing is deleted.`);
    cells.slice(0, 20).forEach((c, i) => console.log(`  row ${i + 1}: ${c}`));
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    const format = !args.includes("--no-format");
    const send = (requests, revision) => docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: revision } }) });
    await send([plan.request], doc.revisionId);
    const after = await getDoc();
    try { await send(buildColumnFill(after, heading, plan.columns, cells, format), after.revisionId); }
    catch (e) { throw new Error(`The empty column was added, but filling it failed: ${e.message}\nFill or delete the empty column by hand.`); }
    if (widthsArg) {
      const fitted = await getDoc();
      try { await send(buildTableFit(fitted, heading, widthsArg).requests, fitted.revisionId); }
      catch (e) { throw new Error(`The column was added and filled, but the widths were not set: ${e.message}\nRun fit-table.`); }
      console.log("\nWritten. Column widths set.");
    } else console.log("\nWritten. The new column has the Doc's default width and the table may run past the margins: run fit-table.");
    return;
  }
  if (cmd === "set-cells") {
    const file = flag(args, "file");
    if (!file) throw new Error("--file is required.");
    // Each line: "| row | column | new text |", row and column counted from 1.
    const edits = readFileSync(file, "utf8").split(/\r?\n/).filter((l) => /^\s*\|/.test(l) && !isTableRule(l)).map((l) => {
      const [row, col, ...text] = tableCells(l);
      return { row: Number(row), col: Number(col), text: text.join(" | ") };
    });
    if (!edits.length || edits.some((e) => !Number.isInteger(e.row) || !Number.isInteger(e.col) || !e.text)) throw new Error('Each line must be "| row | column | new text |" with whole numbers and a non-empty text.');
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const heading = pickHeading(headings, flag(args, "heading") ?? "");
    const format = !args.includes("--no-format");
    const plan = buildCellEdits(doc, heading, edits, format);
    console.log(`Heading : ${heading.text}`);
    console.log(`Replaces: ${edits.length} cell(s) of the last table. Only the named cells change.`);
    for (const b of plan.before) console.log(`  row ${b.row}, col ${b.col}: "${b.old}" -> "${b.text}"`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: plan.requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "fit-table") {
    const widths = (flag(args, "widths") ?? "").split(",").map((x) => Number(x.trim()));
    if (!widths.length || widths.some((x) => !Number.isFinite(x))) throw new Error('--widths "a,b,c,d" is required: percentages of the text width, one per column, adding up to 100.');
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const heading = pickHeading(headings, flag(args, "heading") ?? "");
    const plan = buildTableFit(doc, heading, widths);
    const total = plan.current.reduce((a, b) => a + (b ?? 0), 0);
    console.log(`Heading : ${heading.text}`);
    console.log(`Text area: ${plan.usable.toFixed(1)} pt wide`);
    console.log(`Now     : ${plan.current.map((w) => (w == null ? "?" : w.toFixed(1))).join(" + ")} = ${total.toFixed(1)} pt${total > plan.usable + 0.5 ? "  (wider than the text area)" : ""}`);
    console.log(`After   : ${plan.widths.map((w) => w.toFixed(1)).join(" + ")} = ${plan.widths.reduce((a, b) => a + b, 0).toFixed(1)} pt`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: plan.requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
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
  if (cmd === "link-citations") {
    const doc = await getDoc();
    // --only "48-56,60": link only these reference numbers (the others stay as they are).
    const onlyArg = flag(args, "only");
    const only = onlyArg ? new Set(onlyArg.split(",").flatMap((part) => {
      const [a, b] = part.split("-").map((x) => Number(x.trim()));
      if (!Number.isInteger(a) || (b !== undefined && !Number.isInteger(b))) throw new Error('--only takes numbers and ranges, for example "48-56,60".');
      return Array.from({ length: (b ?? a) - a + 1 }, (_, k) => a + k);
    })) : null;
    const plan = buildCitationLinks(doc, flag(args, "heading") ?? "TÀI LIỆU THAM KHẢO", flag(args, "from-heading"), only, args.includes("--fix-wrong"));
    console.log(`References: ${plan.refs.size} entries under "${plan.refHeading}" (${plan.viaUrl} with a URL or DOI, the rest link to the heading).`);
    console.log(`Markers   : ${plan.total} citation number(s) in the text, ${plan.linked} already linked, ${plan.todo.length} to link.`);
    for (const [kind, n] of Object.entries(plan.linkKinds)) console.log(`  already linked to ${kind}: ${n}`);
    for (const t of plan.todo.slice(0, 40)) console.log(`  [${t.n}] in "${t.section}" -> ${t.target}  …${t.context}…`);
    if (plan.todo.length > 40) console.log(`  … ${plan.todo.length - 40} more`);
    if (plan.wrong.length) {
      console.log(`Existing links that point elsewhere than their entry (not changed): ${plan.wrong.length}`);
      for (const w of plan.wrong) console.log(`  [${w.n}] now ${w.now}  entry ${w.entry}  …${w.context}…`);
    }
    if (plan.missing.size) console.log(`No reference entry for:${[...plan.missing].sort((a, b) => a - b).map((n) => `[${n}]`).join(" ")}`);
    if (!args.includes("--yes") || !plan.requests.length) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: plan.requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log(`\nWritten: ${plan.requests.length} link(s).`);
    return;
  }
  if (cmd === "insert-after-heading") {
    const file = flag(args, "file");
    if (!file) throw new Error("--file is required.");
    const list = args.includes("--list");
    const source = readFileSync(file, "utf8");
    // --list: every non-empty line is its own paragraph, so "Bảng 2.1 Tên" lines are not merged into one.
    const blocks = list ? source.split(/\r?\n/).map((l) => l.trim()).filter(Boolean).map((text) => ({ type: "paragraph", text })) : parseMarkdown(source);
    if (!blocks.length) throw new Error("The file has no text.");
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const heading = pickHeading(headings, flag(args, "heading") ?? "");
    const atTop = args.includes("--at-top");
    const end = sectionEnd(doc, headings, heading);
    const { next, bodyParagraphs } = end;
    // --at-top: the text goes right under the heading, before the paragraphs the section already has.
    // --after-text "<text>": the text goes right under the first paragraph of the section that starts with that text.
    const afterText = flag(args, "after-text");
    let anchorEnd = null;
    if (afterText) {
      const want = norm(afterText);
      const el = doc.body.content.find((x) => x.paragraph && x.startIndex >= heading.end && (!next || x.endIndex <= next.start)
        && norm(x.paragraph.elements.map((e) => e.textRun?.content ?? "").join("").replace(/^[●•\s]+/, "")).startsWith(want));
      if (!el) throw new Error(`No paragraph in "${heading.text}" starts with: ${afterText}`);
      anchorEnd = el.endIndex - 1;
    }
    const insertAt = anchorEnd ?? (atTop ? heading.end - 1 : end.insertAt);
    const format = !args.includes("--no-format");
    const plan = buildPlan(blocks, insertAt, format, list);
    console.log(`Heading : ${heading.text}`);
    console.log(`Before  : ${next ? next.text : "(end of document)"}`);
    console.log(`Adds    : ${plan.paragraphs} paragraphs, ${plan.chars} characters, ${plan.tables.length} table(s). Nothing is deleted.`);
    if (bodyParagraphs) console.log(`Warning : this section already has ${bodyParagraphs} paragraph(s); the new text goes ${atTop ? "before" : "after"} them.`);
    for (const b of blocks.slice(0, 5)) console.log(`  [${b.type}] ${b.type === "table" ? `${b.rows.length} rows x ${b.cols} columns` : b.text.slice(0, 90)}`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    const send = (requests, revision) => docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: revision } }) });
    await send(plan.requests, doc.revisionId);
    if (plan.tables.length) {
      const after = await getDoc();
      try { await send(buildTableFill(after, heading, plan.tables, format, atTop), after.revisionId); }
      catch (e) { throw new Error(`Text and empty tables were added, but filling the tables failed: ${e.message}\nFill or delete the empty tables by hand.`); }
    }
    console.log("\nWritten.");
    return;
  }
  throw new Error("Usage: node scripts/gdocs.mjs login | toc | get-url --heading <text> | insert-after-heading --heading <text> --file <md> [--yes] [--no-format] [--list] | read-section --heading <text> | inventory | renumber --file <md> [--yes] | edit-list --file <md> [--heading <text>] [--yes] | append-rows --heading <text> --file <md> [--yes] | add-column --heading <text> --file <md> [--yes] | set-cells --heading <text> --file <md> [--yes] | fit-table --heading <text> --widths <a,b,..> [--yes] | format-section --heading <text> [--yes]");
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  main().catch((e) => { console.error(e.message); process.exitCode = 1; });
}
