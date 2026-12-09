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
//   node scripts/gdocs.mjs rename-caption --from "Hình 2.3. Tên" --to "Hình 2.9. Tên" [--yes]   renumber one caption (must occur exactly once)
//   node scripts/gdocs.mjs mark-use-case --before "<first words of a paragraph>" --label "<use case>" [--yes]   add the bold line "Use case: ..." in front of it
//   node scripts/gdocs.mjs edit-table-cell --caption "Bảng 2.25." --row 19 --col 5 --text "..." [--yes]   replace one cell of the table below a caption
//   node scripts/gdocs.mjs replace-text --from "<whole paragraph>" --to "<new>" [--substring] [--yes]   replace one whole paragraph (exactly once)
//   node scripts/gdocs.mjs delete-block --from "<start of first paragraph>" --until "<start of the paragraph after>" [--first-after] [--from-nth N] [--yes]   delete a block the agent wrote (explicit request only)
//   node scripts/gdocs.mjs delete-table-row --caption "Bảng 2.25." --row N [--yes]   delete one table row
//   node scripts/gdocs.mjs captions     list every Hình/Bảng caption in the Doc with its section, mark duplicates, give the next free numbers
//   node scripts/gdocs.mjs insert-images --dir docs/report/screens/final [--width 430] [--yes]   replace each note "[Chèn ảnh <file>.png tại đây]" by the image of that name (Drive upload, shared by link only while Docs reads it, then deleted)
//   node scripts/gdocs.mjs insert-figures --map docs/report/figure-images.json [--width 450] [--yes]   put each diagram PNG above its caption "Hình x.y. <title>" (matched by title, so renumbering is safe)
//   node scripts/gdocs.mjs unbullet-lines --prefix "● Module " [--yes]   remove the leading "● " from those lines and put them flush left (like "Use case: ...")
//   node scripts/gdocs.mjs style-headings --prefix "4.5." [--level 3] [--size 13] [--yes]   show or set the style of headings
//   node scripts/gdocs.mjs save-figure --caption "Hình 3.26." --out file.png   read-only: save the image above a caption so it can be looked at
//   node scripts/gdocs.mjs replace-image --caption "Hình 3.28." --file new.png [--yes]   replace the image above a caption, same width and place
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

// drive.file reaches only the files this app creates (the screenshots uploaded by insert-images), nothing else in Drive.
const SCOPE = "https://www.googleapis.com/auth/documents https://www.googleapis.com/auth/drive.file";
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
  // A dropped connection ("fetch failed") is tried again up to 3 times. A write carries the revision it was planned on, so if the first
  // try had reached the Doc, the retry is refused ("does not match the latest revision") and nothing is written twice.
  let res;
  for (let attempt = 1; ; attempt++) {
    try {
      res = await fetch(`${API}/${need("GOOGLE_DOCS_REPORT_ID")}${path}`, {
        ...init,
        headers: { Authorization: `Bearer ${await accessToken()}`, "Content-Type": "application/json" },
      });
      break;
    } catch (e) {
      if (attempt >= 3 || !/fetch failed/i.test(String(e.message))) throw e;
      console.log(`  network error, trying again (${attempt}/2)`);
      await new Promise((r) => setTimeout(r, 2000 * attempt));
    }
  }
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

// Every numbered citation [n] in the body becomes a link: to the URL written in reference n, or, when that
// reference has no URL (a state document with no web address), to the TÀI LIỆU THAM KHẢO heading. The reference
// list itself is left alone, and a marker that already has a link is skipped, so a second run adds nothing.
// The Docs API cannot create bookmarks, so a link straight to one list entry is not possible.
function* paragraphsOf(content) {
  for (const el of content ?? []) {
    if (el.paragraph) yield el;
    else if (el.table) for (const row of el.table.tableRows) for (const cell of row.tableCells) yield* paragraphsOf(cell.content);
  }
}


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
  if (cmd === "rename-caption") {
    // Renumbers one caption in place ("Hình 2.3. Tên" -> "Hình 2.9. Tên"). The old line must be a whole caption and must
    // occur exactly once, so nothing else in the Doc can change. It only changes text that the agent itself wrote.
    const from = flag(args, "from");
    const to = flag(args, "to");
    if (!from || !to || !/^(Hình|Bảng) \d+\.\d+\. \S/.test(from) || !/^(Hình|Bảng) \d+\.\d+\. \S/.test(to)) throw new Error('Give --from and --to, each a whole caption such as "Hình 2.3. Tên".');
    const doc = await getDoc();
    let count = 0;
    for (const el of paragraphsOf(doc.body.content)) {
      const text = (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
      if (text === from) count++;
    }
    console.log(`Caption "${from}" found ${count} time(s). Will become "${to}".`);
    if (count !== 1) throw new Error("The caption must occur exactly once. Nothing was changed.");
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: [{ replaceAllText: { containsText: { text: from, matchCase: true }, replaceText: to } }], writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "mark-use-case") {
    // Puts one bold line "Use case: <name>" in front of the paragraph that starts with --before, so a reader sees at once
    // which use case the figure and the table below it belong to. The paragraph must be found exactly once.
    const before = flag(args, "before");
    const label = flag(args, "label");
    if (!before || !label) throw new Error('Give --before "<first words of the paragraph>" and --label "<use case name>".');
    const doc = await getDoc();
    const found = [];
    for (const el of paragraphsOf(doc.body.content)) {
      const text = (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("");
      if (text.startsWith(before)) found.push(el);
    }
    const line = `Use case: ${label}`;
    console.log(`Paragraph starting "${before}" found ${found.length} time(s). Will add the bold line "${line}" before it.`);
    if (found.length !== 1) throw new Error("The paragraph must be found exactly once. Nothing was changed.");
    const previous = (doc.body.content.find((c) => c.endIndex === found[0].startIndex)?.paragraph?.elements ?? []).map((e) => e.textRun?.content ?? "").join("");
    if (previous.startsWith("● Use case:") || previous.startsWith("Use case:")) { console.log("Already marked. Nothing to do."); return; }
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    const at = found[0].startIndex;
    const requests = [
      { insertText: { location: { index: at }, text: `${line}\n` } },
      { updateParagraphStyle: { range: { startIndex: at, endIndex: at + line.length + 1 }, paragraphStyle: { indentFirstLine: { magnitude: 0, unit: "PT" }, spaceAbove: { magnitude: 12, unit: "PT" }, keepWithNext: true }, fields: "indentFirstLine,spaceAbove,keepWithNext" } },
      { updateTextStyle: { range: { startIndex: at, endIndex: at + line.length }, textStyle: { bold: true, italic: false, weightedFontFamily: { fontFamily: FORMAT.font }, fontSize: { magnitude: FORMAT.body, unit: "PT" } }, fields: "bold,italic,weightedFontFamily,fontSize" } },
    ];
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "captions") {
    // Every "Hình x.y." and "Bảng x.y." caption in the Doc, with its section, so a new label is chosen from what the Doc
    // really holds (other members write into it too) and not from a local list. Duplicated labels are marked.
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const rows = [];
    for (const el of paragraphsOf(doc.body.content)) {
      const text = (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
      const m = /^(Hình|Bảng) (\d+)\.(\d+)\. (.+)$/.exec(text);
      if (!m) continue;
      const h = [...headings].reverse().find((x) => x.start <= el.startIndex);
      rows.push({ kind: m[1], chapter: Number(m[2]), n: Number(m[3]), title: m[4], section: h ? h.text.split(" ")[0] : "-" });
    }
    // Lines in the DANH MỤC lists repeat the captions of the body, so only body captions count as uses of a label.
    const isList = (r) => /^DANH/.test(r.section);
    const seen = new Map();
    for (const r of rows.filter((x) => !isList(x))) seen.set(`${r.kind} ${r.chapter}.${r.n}`, (seen.get(`${r.kind} ${r.chapter}.${r.n}`) ?? 0) + 1);
    for (const r of rows) console.log(`${r.kind} ${r.chapter}.${r.n}${isList(r) ? "  (list)" : seen.get(`${r.kind} ${r.chapter}.${r.n}`) > 1 ? "  DUPLICATE" : ""}\t${r.section}\t${r.title.slice(0, 70)}`);
    const next = (kind, chapter) => 1 + Math.max(0, ...rows.filter((r) => r.kind === kind && r.chapter === chapter && !isList(r)).map((r) => r.n));
    console.log(`\nNext free numbers: ${[2, 3].map((c) => `Hình ${c}.${next("Hình", c)}, Bảng ${c}.${next("Bảng", c)}`).join(" | ")} (chapter 1: Hình 1.${next("Hình", 1)}, Bảng 1.${next("Bảng", 1)})`);
    return;
  }
  if (cmd === "link-lists") {
    // Makes each line of the DANH MỤC lists ("Hình x.y. ..." / "Bảng x.y. ...") a link to the heading of the section that holds
    // that caption. The Docs API cannot create bookmarks, so a link to the caption line itself is not possible. Lines that already
    // carry a link are skipped, so a second run adds nothing. Dry run unless --yes.
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const re = /^(Hình|Bảng) (\d+)\.(\d+)\. (.+)$/;
    const holderOf = (el) => [...headings].reverse().find((x) => x.start <= el.startIndex);
    const body = new Map();
    const lines = [];
    for (const el of paragraphsOf(doc.body.content)) {
      const text = (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
      const m = re.exec(text);
      if (!m) continue;
      const h = holderOf(el);
      const key = `${m[1]} ${m[2]}.${m[3]}`;
      if (h && /^DANH/.test(h.text)) lines.push({ el, text, key });
      else { const a = body.get(key) ?? []; a.push(h); body.set(key, a); }
    }
    const requests = [];
    const problems = [];
    let skipped = 0;
    for (const l of lines) {
      if ((l.el.paragraph.elements ?? []).some((e) => e.textRun?.textStyle?.link)) { skipped++; continue; }
      const holders = body.get(l.key) ?? [];
      if (holders.length !== 1 || !holders[0]?.id) { problems.push(`${l.key}: ${holders.length} caption(s) in the body`); continue; }
      requests.push({ updateTextStyle: { range: { startIndex: l.el.startIndex, endIndex: l.el.startIndex + l.text.length }, textStyle: { link: { headingId: holders[0].id } }, fields: "link" } });
    }
    console.log(`List lines: ${lines.length}. To link: ${requests.length}. Already linked: ${skipped}. Not linkable: ${problems.length}.`);
    for (const p of problems.slice(0, 20)) console.log(`  ${p}`);
    if (!args.includes("--yes")) { console.log("Dry run. Nothing was written. Add --yes to write."); return; }
    if (!requests.length) return;
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "unlink-lists") {
    // Undo of link-lists: removes the heading link (and the underline and colour the link added) from every line of the DANH MỤC
    // lists. Only lines whose link points to a heading are touched. Dry run unless --yes.
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const re = /^(Hình|Bảng) (\d+)\.(\d+)\. (.+)$/;
    const requests = [];
    for (const el of paragraphsOf(doc.body.content)) {
      const h = [...headings].reverse().find((x) => x.start <= el.startIndex);
      if (!h || !/^DANH/.test(h.text)) continue;
      const text = (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
      if (!re.test(text)) continue;
      if (!(el.paragraph.elements ?? []).some((e) => e.textRun?.textStyle?.link?.headingId)) continue;
      requests.push({ updateTextStyle: { range: { startIndex: el.startIndex, endIndex: el.startIndex + text.length }, textStyle: {}, fields: "link,underline,foregroundColor" } });
    }
    console.log(`List lines with a heading link: ${requests.length}.`);
    if (!args.includes("--yes")) { console.log("Dry run. Nothing was written. Add --yes to write."); return; }
    if (!requests.length) return;
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "edit-table-cell") {
    // Replaces the text of one cell of the table that follows a caption, e.g. --caption "Bảng 2.25." --row 19 --col 5 --text "...".
    // Row 1 is the header row. The caption must start a paragraph found exactly once; the table is the next one below it.
    const caption = flag(args, "caption");
    const row = Number(flag(args, "row"));
    const col = Number(flag(args, "col"));
    const text = flag(args, "text");
    if (!caption || !row || !col || text == null) throw new Error('Give --caption "<start of the caption>" --row N --col N --text "<new text>".');
    const doc = await getDoc();
    const caps = [];
    for (const el of paragraphsOf(doc.body.content)) {
      if ((el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").startsWith(caption) && el.startIndex >= 0) caps.push(el);
    }
    const body = doc.body.content;
    const real = caps.filter((c) => !body.some((b) => b.table && b.startIndex <= c.startIndex && c.startIndex < b.endIndex) || true);
    const inList = (c) => { const h = [...findHeadings(doc)].reverse().find((x) => x.start <= c.startIndex); return h && /^DANH/.test(h.text); };
    const found = real.filter((c) => !inList(c));
    if (found.length !== 1) throw new Error(`The caption must start exactly one paragraph outside the lists (found ${found.length}). Nothing was changed.`);
    const table = body.find((b) => b.table && b.startIndex > found[0].startIndex);
    if (!table) throw new Error("No table follows that caption.");
    if (row < 1 || row > table.table.rows || col < 1 || col > table.table.columns) throw new Error(`Cell ${row},${col} is outside the table (${table.table.rows} x ${table.table.columns}).`);
    const cell = table.table.tableRows[row - 1].tableCells[col - 1];
    const startIndex = cell.content[0].startIndex;
    const endIndex = cell.content.at(-1).endIndex - 1;
    const old = cell.content.flatMap((c) => (c.paragraph?.elements ?? []).map((e) => e.textRun?.content ?? "")).join("").trim();
    console.log(`Cell ${row},${col} of the table after "${caption}": "${old}" -> "${text}"`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    const requests = [];
    if (endIndex > startIndex) requests.push({ deleteContentRange: { range: { startIndex, endIndex } } });
    requests.push({ insertText: { location: { index: startIndex }, text } });
    requests.push({ updateTextStyle: { range: { startIndex, endIndex: startIndex + text.length }, textStyle: { weightedFontFamily: { fontFamily: FORMAT.font }, fontSize: { magnitude: FORMAT.small, unit: "PT" }, bold: row === 1 }, fields: "weightedFontFamily,fontSize,bold" } });
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "replace-text") {
    // Replaces one whole paragraph by exact text. The old paragraph must occur exactly once. Only for text the agent wrote itself.
    const from = flag(args, "from");
    const to = flag(args, "to");
    if (!from || !to) throw new Error('Give --from "<whole paragraph>" and --to "<new paragraph>".');
    const doc = await getDoc();
    let count = 0;
    for (const el of paragraphsOf(doc.body.content)) {
      const paragraphText = (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
      if (args.includes("--substring") ? paragraphText.includes(from) : paragraphText === from) count++;
    }
    console.log(`Paragraph found ${count} time(s).`);
    if (count !== 1) throw new Error("The paragraph must occur exactly once. Nothing was changed.");
    if (!args.includes("--yes")) { console.log(`Will become: ${to}\n\nDry run. Nothing was written. Add --yes to write.`); return; }
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: [{ replaceAllText: { containsText: { text: from, matchCase: true }, replaceText: to } }], writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "delete-block") {
    // Deletes a block the agent wrote, on the human's explicit request: from the paragraph that starts with --from up to, not
    // including, the paragraph that starts with --until. Both must be found exactly once outside the lists, the block must not
    // contain a heading, and it is a dry run until --yes. This is the only command besides edit-table-cell that removes text.
    const from = flag(args, "from");
    const until = flag(args, "until");
    if (!from || !until) throw new Error('Give --from "<start of the first paragraph>" and --until "<start of the paragraph after the block>".');
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const paras = [...paragraphsOf(doc.body.content)];
    const textOf = (el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("");
    const inList = (el) => { const h = [...headings].reverse().find((x) => x.start <= el.startIndex); return h && /^DANH/.test(h.text); };
    const fromNth = flag(args, "from-nth");
    let a = paras.filter((el) => textOf(el).startsWith(from) && !inList(el));
    if (fromNth) a = a.slice(Number(fromNth) - 1, Number(fromNth)); // --from-nth N: the Nth paragraph that starts with --from
    const b = paras.filter((el) => textOf(el).startsWith(until) && !inList(el));
    // --first-after: when --until text occurs several times, use the first one after --from (--from itself must still be unique).
    const firstAfter = args.includes("--first-after") && a.length === 1 ? b.filter((x) => x.startIndex > a[0].startIndex).slice(0, 1) : b;
    if (a.length !== 1 || firstAfter.length !== 1) throw new Error(`--from found ${a.length}, --until found ${firstAfter.length} (each must be exactly 1). Nothing was changed.`);
    const startIndex = a[0].startIndex;
    const endIndex = firstAfter[0].startIndex;
    if (endIndex <= startIndex) throw new Error("--until must come after --from.");
    if (headings.some((h) => h.start >= startIndex && h.start < endIndex)) throw new Error("The block contains a heading. Nothing was changed.");
    const inside = paras.filter((el) => el.startIndex >= startIndex && el.startIndex < endIndex);
    const tables = doc.body.content.filter((c) => c.table && c.startIndex >= startIndex && c.endIndex <= endIndex).length;
    console.log(`Block to delete: ${inside.length} paragraph(s) (including table cells) and ${tables} table(s), characters ${startIndex}-${endIndex}.`);
    for (const el of inside.slice(0, 6)) console.log(`  ${textOf(el).trim().slice(0, 90)}`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was deleted. Add --yes to delete."); return; }
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: [{ deleteContentRange: { range: { startIndex, endIndex } } }], writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nDeleted.");
    return;
  }
  if (cmd === "style-headings") {
    // Shows how the headings whose text starts with --prefix are styled (and a --like reference heading), and with --size N --yes
    // sets their font size, left alignment and zero indent. It changes style only, never words.
    const prefix = flag(args, "prefix");
    if (!prefix) throw new Error('Give --prefix "<start of the heading text>", e.g. "4.5.".');
    const like = flag(args, "like");
    const doc = await getDoc();
    const paras = [...paragraphsOf(doc.body.content)];
    const textOf = (el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
    const describe = (el) => {
      const ps = el.paragraph.paragraphStyle ?? {};
      const ts = el.paragraph.elements?.find((e) => e.textRun)?.textRun.textStyle ?? {};
      return `${ps.namedStyleType} | align ${ps.alignment ?? "-"} | indentStart ${ps.indentStart?.magnitude ?? 0} | indentFirst ${ps.indentFirstLine?.magnitude ?? 0} | size ${ts.fontSize?.magnitude ?? "-"} | bold ${ts.bold ?? "-"} | ${ts.weightedFontFamily?.fontFamily ?? "-"} | ${textOf(el).slice(0, 50)}`;
    };
    const isHeading = (el) => /^HEADING_/.test(el.paragraph.paragraphStyle?.namedStyleType ?? "");
    const level = flag(args, "level");
    const targets = paras.filter((el) => isHeading(el) && textOf(el).startsWith(prefix) && (!level || el.paragraph.paragraphStyle.namedStyleType === `HEADING_${level}`));
    if (like) for (const el of paras.filter((p) => isHeading(p) && textOf(p).startsWith(like)).slice(0, 3)) console.log("ref   " + describe(el));
    for (const el of targets) console.log("target " + describe(el));
    const size = flag(args, "size");
    if (!size) return;
    if (!args.includes("--yes")) { console.log(`\nDry run. ${targets.length} heading(s) would get size ${size}, left aligned, no indent. Add --yes to write.`); return; }
    const requests = targets.flatMap((el) => {
      const range = { startIndex: el.startIndex, endIndex: el.endIndex };
      const textRange = { startIndex: el.startIndex, endIndex: el.endIndex - 1 };
      return [
        { updateParagraphStyle: { range, paragraphStyle: { alignment: "START", indentStart: pt(0), indentFirstLine: pt(0) }, fields: "alignment,indentStart,indentFirstLine" } },
        { updateTextStyle: { range: textRange, textStyle: { fontSize: pt(Number(size)) }, fields: "fontSize" } },
      ];
    });
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log(`\nStyled ${targets.length} heading(s).`);
    return;
  }
  if (cmd === "delete-table-row") {
    // Deletes one row of the table that follows a caption (row 1 is the header row). Dry run until --yes.
    const caption = flag(args, "caption");
    const row = Number(flag(args, "row"));
    if (!caption || !row) throw new Error('Give --caption "<start of the caption>" --row N.');
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const caps = [...paragraphsOf(doc.body.content)].filter((el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").startsWith(caption) && !((h) => h && /^DANH/.test(h.text))([...headings].reverse().find((x) => x.start <= el.startIndex)));
    if (caps.length !== 1) throw new Error(`The caption must start exactly one paragraph outside the lists (found ${caps.length}).`);
    const table = doc.body.content.find((b) => b.table && b.startIndex > caps[0].startIndex);
    if (!table || row < 2 || row > table.table.rows) throw new Error("No such row (the header row cannot be deleted).");
    const text = table.table.tableRows[row - 1].tableCells.map((c) => c.content.flatMap((x) => (x.paragraph?.elements ?? []).map((e) => e.textRun?.content ?? "")).join("").trim()).join(" | ");
    console.log(`Row ${row} of the table after "${caption}": ${text}`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was deleted. Add --yes to delete."); return; }
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: [{ deleteTableRow: { tableCellLocation: { tableStartLocation: { index: table.startIndex }, rowIndex: row - 1, columnIndex: 0 } } }], writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nDeleted.");
    return;
  }
  if (cmd === "insert-images") {
    // Replaces every paragraph "[Chèn ảnh <name>.png tại đây]" whose file exists in --dir by that image, centered. The Docs API takes
    // only a URL it can fetch, so each file is uploaded to Drive (scope drive.file), shared "anyone with the link" only for the
    // moment Docs reads it, and deleted from Drive afterwards. Dry run until --yes. Captions below the notes stay as they are.
    const dir = flag(args, "dir");
    if (!dir) throw new Error("Give --dir <folder with the png files>.");
    const width = Number(flag(args, "width") ?? 430);
    const doc = await getDoc();
    const textOf = (el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
    const notes = [];
    for (const el of paragraphsOf(doc.body.content)) {
      const m = textOf(el).match(/^\[Chèn ảnh (\S+\.png) tại đây\]$/);
      if (!m) continue;
      const file = join(dir, m[1]);
      if (!existsSync(file)) { console.log(`missing  ${m[1]}`); continue; }
      notes.push({ el, name: m[1], file });
    }
    console.log(`${notes.length} note(s) have an image file in ${dir}.`);
    for (const n of notes.slice(0, 5)) console.log("  " + n.name);
    if (!notes.length) return;
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was uploaded or changed. Add --yes to write."); return; }
    const token = await accessToken();
    const drive = async (url, init = {}) => {
      const res = await fetch(url, { ...init, headers: { Authorization: `Bearer ${token}`, ...(init.headers ?? {}) } });
      if (res.status === 204) return {};
      const json = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(`Drive API ${res.status}: ${json.error?.message ?? "request failed"}`);
      return json;
    };
    const uploaded = [];
    try {
      for (const n of notes) {
        const data = readFileSync(n.file);
        const boundary = "b" + randomBytes(8).toString("hex");
        const meta = JSON.stringify({ name: `unipass-report-${n.name}`, mimeType: "image/png" });
        const body = Buffer.concat([
          Buffer.from(`--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${meta}\r\n--${boundary}\r\nContent-Type: image/png\r\n\r\n`),
          data, Buffer.from(`\r\n--${boundary}--`),
        ]);
        const file = await drive("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id", {
          method: "POST", headers: { "Content-Type": `multipart/related; boundary=${boundary}` }, body,
        });
        uploaded.push(file.id);
        await drive(`https://www.googleapis.com/drive/v3/files/${file.id}/permissions`, {
          method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ role: "reader", type: "anyone" }),
        });
        n.id = file.id;
        // PNG size from the header: width and height are big-endian 32-bit numbers at bytes 16 and 20.
        n.w = data.readUInt32BE(16);
        n.h = data.readUInt32BE(20);
        console.log(`uploaded ${n.name}`);
      }
      // Bottom to top, so the indexes of the notes above stay valid.
      const requests = [...notes].sort((a, b) => b.el.startIndex - a.el.startIndex).flatMap((n) => {
        const start = n.el.startIndex;
        const end = n.el.endIndex - 1; // keep the paragraph mark
        return [
          { deleteContentRange: { range: { startIndex: start, endIndex: end } } },
          { insertInlineImage: { location: { index: start }, uri: `https://drive.google.com/uc?export=download&id=${n.id}`, objectSize: { width: pt(width), height: pt(Math.round((width * n.h) / n.w)) } } },
          { updateParagraphStyle: { range: { startIndex: start, endIndex: start + 1 }, paragraphStyle: { alignment: "CENTER", indentFirstLine: pt(0), indentStart: pt(0) }, fields: "alignment,indentFirstLine,indentStart" } },
        ];
      });
      const fresh = await getDoc();
      if (fresh.revisionId !== doc.revisionId) throw new Error("The Doc changed while uploading. Nothing was inserted; run again.");
      await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
      console.log(`\nInserted ${notes.length} image(s).`);
    } finally {
      for (const id of uploaded) {
        try { await drive(`https://www.googleapis.com/drive/v3/files/${id}`, { method: "DELETE" }); }
        catch (e) { console.log(`Could not delete Drive file ${id}: ${e.message}. Delete it by hand (name starts with unipass-report-).`); }
      }
      console.log(`Removed ${uploaded.length} temporary Drive file(s).`);
    }
    return;
  }
  if (cmd === "unbullet-lines") {
    // Takes the leading bullet sign off lines that start with --prefix (for example "● Module ") and puts those lines flush left (no
    // first-line indent), like the "Use case: ..." lines. Only the sign and the space after it are removed; the words stay and so does
    // the bold. Real bullet-list items are not touched (they have no such sign in their text). Dry run until --yes.
    const prefix = flag(args, "prefix");
    const strip = flag(args, "strip") ?? "● ";
    if (!prefix || !prefix.startsWith(strip)) throw new Error('Give --prefix "● Module " (it must begin with the sign to remove, default "● ").');
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const paras = [...paragraphsOf(doc.body.content)];
    const textOf = (el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("");
    const inList = (el) => { const h = [...headings].reverse().find((x) => x.start <= el.startIndex); return h && /^DANH/.test(h.text); };
    const hits = paras.filter((el) => textOf(el).startsWith(prefix) && !inList(el));
    console.log(`${hits.length} line(s) start with "${prefix}".`);
    for (const el of hits) console.log(`  ${textOf(el).trim().slice(0, 90)}`);
    if (!hits.length) return;
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    const requests = [...hits].sort((a, b) => b.startIndex - a.startIndex).flatMap((el) => [
      { deleteContentRange: { range: { startIndex: el.startIndex, endIndex: el.startIndex + strip.length } } },
      { updateParagraphStyle: { range: { startIndex: el.startIndex, endIndex: el.endIndex - strip.length }, paragraphStyle: { alignment: "START", indentFirstLine: pt(0), indentStart: pt(0) }, fields: "alignment,indentFirstLine,indentStart" } },
    ]);
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "renumber-captions") {
    // Numbers every body caption "Hình x.y." and "Bảng x.y." by the chapter of its section and its order in the Doc (x = the chapter
    // number of the nearest heading "CHƯƠNG ..." or "n.m. ..."; y counts up from 1 per chapter and kind). Prints the old -> new table.
    // With --yes it rewrites the label of each caption in place and every in-text mention "Hình 2.35" / "Bảng 2.4" whose old label is
    // used by exactly one caption (a label used twice is reported, not changed). It writes the lists for DANH MỤC to --out-dir
    // (danh-muc-bang.txt, danh-muc-hinh.txt, doi-chieu-so-hieu.md); those files are local and are written even in a dry run.
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const paras = [...paragraphsOf(doc.body.content)];
    const textOf = (el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
    const roman = { I: 1, II: 2, III: 3, IV: 4, V: 5, VI: 6, VII: 7, VIII: 8, IX: 9, X: 10 };
    const chapterOf = (el) => {
      const h = [...headings].reverse().find((x) => x.start <= el.startIndex);
      if (!h) return null;
      const r = /^CHƯƠNG ([IVX]+)\b/.exec(h.text);
      if (r) return roman[r[1]] ?? null;
      const d = /^(\d+)\./.exec(h.text);
      return d ? Number(d[1]) : null;
    };
    const sectionOf = (el) => { const h = [...headings].reverse().find((x) => x.start <= el.startIndex); return h ? h.text.split(" ")[0] : "-"; };
    const inList = (el) => { const h = [...headings].reverse().find((x) => x.start <= el.startIndex); return h && /^DANH/.test(h.text); };
    const counters = new Map();
    const rows = [];
    const unplaced = [];
    for (const el of paras) {
      const m = /^(Hình|Bảng) (\d+)\.(\d+)\. (.+)$/.exec(textOf(el));
      if (!m || inList(el)) continue;
      const chapter = chapterOf(el);
      if (chapter == null) { unplaced.push(`${m[1]} ${m[2]}.${m[3]}  ${m[4].slice(0, 60)}`); continue; }
      const key = `${m[1]}|${chapter}`;
      const n = (counters.get(key) ?? 0) + 1;
      counters.set(key, n);
      rows.push({ el, kind: m[1], oldLabel: `${m[1]} ${m[2]}.${m[3]}`, newLabel: `${m[1]} ${chapter}.${n}`, title: m[4], section: sectionOf(el) });
    }
    const used = new Map();
    for (const r of rows) used.set(r.oldLabel, (used.get(r.oldLabel) ?? 0) + 1);
    const changed = rows.filter((r) => r.oldLabel !== r.newLabel);
    console.log(`${rows.length} captions in the body, ${changed.length} change, ${rows.length - changed.length} keep their number.`);
    for (const r of rows) console.log(`${r.oldLabel === r.newLabel ? "   " : " > "}${r.oldLabel.padEnd(10)} -> ${r.newLabel.padEnd(10)} ${r.section.padEnd(8)} ${r.title.slice(0, 70)}${used.get(r.oldLabel) > 1 ? "   [old label used twice]" : ""}`);
    for (const u of unplaced) console.log(`   NOT NUMBERED (no chapter heading above it): ${u}`);
    // In-text mentions.
    const captionEls = new Set(rows.map((r) => r.el));
    const byOld = new Map(rows.filter((r) => used.get(r.oldLabel) === 1).map((r) => [r.oldLabel, r.newLabel]));
    const refs = [];
    const ambiguous = [];
    for (const el of paras) {
      if (captionEls.has(el) || inList(el)) continue;
      for (const run of el.paragraph.elements ?? []) {
        const content = run.textRun?.content;
        if (!content) continue;
        for (const m of content.matchAll(/(Hình|Bảng) (\d+)\.(\d+)/g)) {
          const old = `${m[1]} ${m[2]}.${m[3]}`;
          if (used.get(old) > 1) { ambiguous.push(`${old}: "${content.slice(Math.max(0, m.index - 25), m.index + 30).replace(/\s+/g, " ")}"`); continue; }
          const next = byOld.get(old);
          if (next && next !== old) refs.push({ start: run.startIndex + m.index, length: old.length, text: next, old });
        }
      }
    }
    console.log(`\nIn-text mentions to update: ${refs.length}.`);
    for (const r of refs.slice(0, 40)) console.log(`   ${r.old} -> ${r.text}`);
    if (ambiguous.length) { console.log(`Mentions of a label that two captions use (left as they are, fix by hand): ${ambiguous.length}`); for (const a of ambiguous.slice(0, 40)) console.log(`   ${a}`); }
    const outDir = flag(args, "out-dir");
    if (outDir) {
      mkdirSync(outDir, { recursive: true });
      const lines = (kind) => rows.filter((r) => r.kind === kind).map((r) => `${r.newLabel}. ${r.title}`).join("\n") + "\n";
      writeFileSync(join(outDir, "danh-muc-bang.txt"), lines("Bảng"), "utf8");
      writeFileSync(join(outDir, "danh-muc-hinh.txt"), lines("Hình"), "utf8");
      const md = ["# Đối chiếu số hiệu hình và bảng", "", `Tạo từ Google Doc ngày ${new Date().toISOString().slice(0, 10)}. Số mới theo chương của mục chứa nó và thứ tự xuất hiện trong Doc.`, "", "| Số cũ | Số mới | Mục | Tên |", "|---|---|---|---|", ...rows.map((r) => `| ${r.oldLabel} | ${r.newLabel} | ${r.section} | ${r.title} |`), ""].join("\n");
      writeFileSync(join(outDir, "doi-chieu-so-hieu.md"), md, "utf8");
      console.log(`\nWrote danh-muc-bang.txt, danh-muc-hinh.txt and doi-chieu-so-hieu.md in ${outDir}.`);
    }
    if (!changed.length && !refs.length) return;
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written to the Doc. Add --yes to write."); return; }
    const edits = [
      ...changed.map((r) => ({ start: r.el.startIndex, length: r.oldLabel.length, text: r.newLabel })),
      ...refs,
    ].sort((a, b) => b.start - a.start);
    const requests = edits.flatMap((e) => [
      { deleteContentRange: { range: { startIndex: e.start, endIndex: e.start + e.length } } },
      { insertText: { location: { index: e.start }, text: e.text } },
    ]);
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log(`\nWritten: ${changed.length} caption(s) and ${refs.length} mention(s) renumbered.`);
    return;
  }
  if (cmd === "replace-lists") {
    // Replaces the lines of both lists in one write: the Bảng lines under the heading "DANH MỤC BẢNG BIỂU" and the Hình lines under the
    // plain paragraph "DANH MỤC HÌNH ẢNH" that sits in the same section. --tables and --figures are files with one caption line each
    // (written by renumber-captions --out-dir). Only caption lines of either kind (and empty paragraphs) are removed; anything else in those two
    // places stops the command with nothing changed. New lines get the same format as insert-after-heading --list.
    const tablesFile = flag(args, "tables");
    const figuresFile = flag(args, "figures");
    if (!tablesFile || !figuresFile) throw new Error("Give --tables <danh-muc-bang.txt> and --figures <danh-muc-hinh.txt>.");
    const lines = (f) => readFileSync(f, "utf8").split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
    const newTables = lines(tablesFile);
    const newFigures = lines(figuresFile);
    if (newTables.some((l) => !/^Bảng \d+\.\d+\. \S/.test(l)) || newFigures.some((l) => !/^Hình \d+\.\d+\. \S/.test(l))) throw new Error("Every line must be a caption such as \"Bảng 3.1. Tên\".");
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const h = pickHeading(headings, flag(args, "heading") ?? "DANH MỤC BẢNG BIỂU");
    const next = headings.find((x) => x.start > h.start);
    const end = next ? next.start : doc.body.content.at(-1).endIndex;
    const inside = doc.body.content.filter((el) => el.startIndex >= h.end && el.endIndex <= end);
    const textOf = (el) => (el.paragraph?.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "").trim();
    const labelText = flag(args, "figure-label") ?? "DANH MỤC HÌNH ẢNH";
    const labels = inside.filter((el) => el.paragraph && textOf(el) === labelText);
    if (labels.length !== 1) throw new Error(`Expected exactly one paragraph "${labelText}" under "${h.text}", found ${labels.length}. Nothing was changed.`);
    const label = labels[0];
    const tableOld = inside.filter((el) => el.endIndex <= label.startIndex);
    const figureOld = inside.filter((el) => el.startIndex >= label.endIndex);
    // Either kind of caption line may be in either place (Bảng lines have been pasted under the Hình label before); all of them are replaced.
    const isCaptionLine = (el) => el.paragraph && (!textOf(el) || /^(Hình|Bảng) \d+\.\d+\./.test(textOf(el)));
    const bad = [...tableOld, ...figureOld].filter((el) => !isCaptionLine(el));
    const count = (els, kind) => els.filter((e) => textOf(e).startsWith(kind)).length;
    console.log(`"${h.text}": now ${count(tableOld, "Bảng")} Bảng + ${count(tableOld, "Hình")} Hình line(s); new ${newTables.length} Bảng. "${labelText}": now ${count(figureOld, "Hình")} Hình + ${count(figureOld, "Bảng")} Bảng line(s); new ${newFigures.length} Hình.`);
    if (bad.length) throw new Error(`Refusing: ${bad.length} item(s) are not caption lines of the right kind, for example "${(bad[0].paragraph ? textOf(bad[0]) : "[table or other block]").slice(0, 70)}". Nothing was changed.`);
    for (const l of newTables.slice(0, 3)) console.log("  " + l);
    console.log("  ...");
    for (const l of newFigures.slice(0, 3)) console.log("  " + l);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was written. Add --yes to write."); return; }
    // Bottom to top: the Hình part first, so the indexes of the Bảng part above stay valid.
    const requests = [];
    if (figureOld.length) requests.push({ deleteContentRange: { range: { startIndex: figureOld[0].startIndex, endIndex: figureOld.at(-1).endIndex } } });
    requests.push(...buildPlan(newFigures.map((text) => ({ type: "paragraph", text })), label.endIndex - 1, true, true).requests);
    if (tableOld.length) requests.push({ deleteContentRange: { range: { startIndex: tableOld[0].startIndex, endIndex: tableOld.at(-1).endIndex } } });
    requests.push(...buildPlan(newTables.map((text) => ({ type: "paragraph", text })), h.end - 1, true, true).requests);
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten. Read the two lists back in the Doc (page numbers are filled by hand or by Word's table of figures).");
    return;
  }
  if (cmd === "insert-figures") {
    // Puts each diagram PNG directly above its caption "Hình x.y. <title>" (figure above, caption below). --map is a JSON file
    // { "<title without the label>": "<png path from the repo root>" }. The title is matched exactly, so renumbering the captions
    // never breaks the match. A caption that is missing, found twice, or already has an image above it is skipped and reported.
    // A note "[Chèn ảnh <file>.png tại đây]" directly above the caption is replaced by the image. Upload to Drive works like
    // insert-images (drive.file scope, shared by link only while Docs reads it, deleted afterwards). Dry run until --yes.
    const mapPath = flag(args, "map");
    if (!mapPath) throw new Error('Give --map <json file: {"<caption title>": "<png path>"}>.');
    const map = JSON.parse(readFileSync(mapPath, "utf8"));
    const width = Number(flag(args, "width") ?? 450);
    const batch = Number(flag(args, "batch") ?? 3);
    // --replace "<regex>": an image already above the caption is replaced when the caption title matches (e.g. "^Biểu đồ use case").
    const replaceRe = flag(args, "replace") ? new RegExp(flag(args, "replace")) : null;
    const done = new Set(); // titles handled in this run, so a replaced image is not replaced again
    const textOf = (el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("").replace(/\n$/, "");
    const norm = (t) => t.replace(/\s+/g, " ").trim().replace(/\.$/, "");
    // What can be inserted right now, read from the Doc as it is.
    const planFrom = (doc) => {
      const headings = findHeadings(doc);
      const paras = [...paragraphsOf(doc.body.content)];
      const inList = (el) => { const h = [...headings].reverse().find((x) => x.start <= el.startIndex); return h && /^DANH/.test(h.text); };
      const caps = [];
      paras.forEach((el, i) => {
        const m = /^Hình (\d+)\.(\d+)\. (.+)$/.exec(textOf(el));
        if (m && !inList(el)) caps.push({ el, i, label: `Hình ${m[1]}.${m[2]}`, title: norm(m[3]) });
      });
      const jobs = [];
      const skipped = [];
      for (const [title, file] of Object.entries(map)) {
        if (title.startsWith("_") || done.has(title)) continue;
        if (!existsSync(file)) { skipped.push(`no file      ${file}  (${title})`); continue; }
        const hits = caps.filter((c) => c.title === norm(title));
        if (hits.length === 0) { skipped.push(`not in Doc   ${title}`); continue; }
        if (hits.length > 1) { skipped.push(`DUPLICATE x${hits.length} ${hits.map((h) => h.label).join(", ")}  ${title}  (renumber first, then run again)`); continue; }
        const cap = hits[0];
        const prev = paras[cap.i - 1];
        const hasImage = prev && (prev.paragraph.elements ?? []).some((e) => e.inlineObjectElement);
        if (hasImage && !(replaceRe && replaceRe.test(title))) { skipped.push(`has image    ${cap.label}  ${title}`); continue; }
        const note = hasImage || (prev && /^\[Chèn ảnh .+ tại đây\]$/.test(textOf(prev))) ? prev : null;
        jobs.push({ file, label: cap.label, title, cap: cap.el, note, replaces: hasImage ? "image" : note ? "note" : null });
      }
      return { jobs, skipped };
    };
    const doc0 = await getDoc();
    const first = planFrom(doc0);
    console.log(`${first.jobs.length} image(s) ready to insert, ${first.skipped.length} skipped.`);
    for (const j of first.jobs) console.log(`  insert  ${j.label}  <-  ${j.file}${j.replaces ? `  (replaces the ${j.replaces})` : ""}`);
    for (const s of first.skipped) console.log(`  skip    ${s}`);
    if (!first.jobs.length) return;
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was uploaded or changed. Add --yes to write."); return; }
    const token = await accessToken();
    const drive = async (url, init = {}) => {
      const res = await fetch(url, { ...init, headers: { Authorization: `Bearer ${token}`, ...(init.headers ?? {}) } });
      if (res.status === 204) return {};
      const json = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(`Drive API ${res.status}: ${json.error?.message ?? "request failed"}`);
      return json;
    };
    // A few images per write: Docs fetches each image itself, so one write with every image can run too long and be dropped.
    // A write that is retried carries the same required revision, so it can never be applied twice.
    const send = async (requests, revisionId) => {
      for (let attempt = 1; ; attempt++) {
        try {
          return await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: revisionId } }) });
        } catch (e) {
          if (attempt >= 3 || !/fetch failed|ECONNRESET|ETIMEDOUT|socket/i.test(`${e.message} ${e.cause?.code ?? ""}`)) throw e;
          console.log(`  network error (${e.cause?.code ?? e.message}), retrying ${attempt}/2`);
          await new Promise((r) => setTimeout(r, 3000 * attempt));
        }
      }
    };
    let inserted = 0;
    try {
      for (let round = 1; ; round++) {
        if (round > 1) await new Promise((r) => setTimeout(r, 1500));
        const doc = round === 1 ? doc0 : await getDoc();
        const { jobs } = planFrom(doc);
        const chunk = jobs.slice(0, batch);
        if (!chunk.length) break;
        const uploaded = [];
        try {
          for (const j of chunk) {
            const data = readFileSync(j.file);
            const boundary = "b" + randomBytes(8).toString("hex");
            const meta = JSON.stringify({ name: `unipass-report-${j.file.split("/").pop()}`, mimeType: "image/png" });
            const body = Buffer.concat([
              Buffer.from(`--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${meta}\r\n--${boundary}\r\nContent-Type: image/png\r\n\r\n`),
              data, Buffer.from(`\r\n--${boundary}--`),
            ]);
            const file = await drive("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id", {
              method: "POST", headers: { "Content-Type": `multipart/related; boundary=${boundary}` }, body,
            });
            uploaded.push(file.id);
            await drive(`https://www.googleapis.com/drive/v3/files/${file.id}/permissions`, {
              method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ role: "reader", type: "anyone" }),
            });
            j.id = file.id;
            j.w = data.readUInt32BE(16); // PNG header: width and height are big-endian 32-bit numbers at bytes 16 and 20
            j.h = data.readUInt32BE(20);
          }
          // Docs changes the revision id of the Doc a moment after each write, so a write can be refused with "does not match the latest
          // revision". Then read the Doc again, work out the places again (the uploaded images are kept) and write once more.
          const build = (list) => {
            // Bottom to top, so the indexes of the places above stay valid.
            const at = (j) => (j.note ? j.note.startIndex : j.cap.startIndex);
            return [...list].sort((a, b) => at(b) - at(a)).flatMap((j) => {
              const start = at(j);
              const image = { insertInlineImage: { location: { index: start }, uri: `https://drive.google.com/uc?export=download&id=${j.id}`, objectSize: { width: pt(width), height: pt(Math.round((width * j.h) / j.w)) } } };
              const style = { updateParagraphStyle: { range: { startIndex: start, endIndex: start + 1 }, paragraphStyle: { alignment: "CENTER", indentFirstLine: pt(0), indentStart: pt(0), lineSpacing: 100 }, fields: "alignment,indentFirstLine,indentStart,lineSpacing" } };
              if (j.note) return [{ deleteContentRange: { range: { startIndex: start, endIndex: j.note.endIndex - 1 } } }, image, style];
              return [{ insertText: { location: { index: start }, text: "\n" } }, image, style];
            });
          };
          for (let attempt = 1; ; attempt++) {
            const d = attempt === 1 ? doc : await getDoc();
            const fresh = new Map(planFrom(d).jobs.map((j) => [j.title, j]));
            const current = chunk.map((j) => { const f = fresh.get(j.title); return f ? Object.assign(f, { id: j.id, w: j.w, h: j.h }) : null; }).filter(Boolean);
            if (!current.length) break; // already in place
            try { await send(build(current), d.revisionId); break; }
            catch (e) {
              if (attempt >= 4 || !/does not match the latest revision/.test(e.message)) throw e;
              console.log(`  the Doc moved on (revision changed), reading it again, try ${attempt + 1}/4`);
              await new Promise((r) => setTimeout(r, 2000 * attempt));
            }
          }
          inserted += chunk.length;
          for (const j of chunk) done.add(j.title);
          console.log(`inserted ${chunk.map((j) => j.label).join(", ")}  (${inserted} done)`);
        } finally {
          for (const id of uploaded) {
            try { await drive(`https://www.googleapis.com/drive/v3/files/${id}`, { method: "DELETE" }); }
            catch (e) { console.log(`Could not delete Drive file ${id}: ${e.message}. Delete it by hand (name starts with unipass-report-).`); }
          }
        }
      }
      console.log(`\nInserted ${inserted} image(s). Run the same command again to see what is left (images already in place are skipped).`);
    } catch (e) {
      console.log(`\nStopped after ${inserted} image(s): ${e.message}${e.cause ? ` (${e.cause.code ?? e.cause.message})` : ""}. Run the same command again: images already inserted are skipped.`);
      process.exitCode = 1;
    }
    return;
  }
  if (cmd === "save-figure") {
    // Read-only: saves the image that sits just above the caption --caption (e.g. "Hình 3.26.") to --out, so it can be looked at.
    const caption = flag(args, "caption");
    const out = flag(args, "out");
    if (!caption || !out) throw new Error('Give --caption "Hình 3.26." and --out <file.png>.');
    const doc = await getDoc();
    const paras = [...paragraphsOf(doc.body.content)];
    const textOf = (el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("");
    const hits = paras.map((el, i) => ({ el, i })).filter(({ el }) => textOf(el).startsWith(caption) && !textOf(el).startsWith("Hình") === false);
    const real = hits.filter(({ i }) => paras.slice(Math.max(0, i - 3), i).some((p) => p.paragraph.elements?.some((e) => e.inlineObjectElement)));
    if (real.length !== 1) throw new Error(`Found ${real.length} caption(s) with an image above (${hits.length} text matches). Nothing saved.`);
    const above = paras.slice(Math.max(0, real[0].i - 3), real[0].i).reverse().find((p) => p.paragraph.elements?.some((e) => e.inlineObjectElement));
    const id = above.paragraph.elements.find((e) => e.inlineObjectElement).inlineObjectElement.inlineObjectId;
    const uri = doc.inlineObjects?.[id]?.inlineObjectProperties?.embeddedObject?.imageProperties?.contentUri;
    if (!uri) throw new Error("The object above the caption has no image address.");
    const res = await fetch(uri);
    if (!res.ok) throw new Error(`Image download failed: ${res.status}`);
    writeFileSync(out, Buffer.from(await res.arrayBuffer()));
    console.log(`Saved ${out}`);
    return;
  }
  if (cmd === "replace-image") {
    // Replaces the image above a caption by a new png, keeping its width and its place (and the caption). --caption "Hình 3.28." --file new.png.
    // Same Drive route as insert-images: uploaded, shared by link only while Docs reads it, deleted afterwards. Dry run until --yes.
    const caption = flag(args, "caption");
    const file = flag(args, "file");
    if (!caption || !file) throw new Error('Give --caption "Hình 3.28." and --file <new.png>.');
    const doc = await getDoc();
    const paras = [...paragraphsOf(doc.body.content)];
    const textOf = (el) => (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("");
    const hits = paras.map((el, i) => ({ el, i })).filter(({ el, i }) => textOf(el).startsWith(caption) && paras.slice(Math.max(0, i - 3), i).some((q) => q.paragraph.elements?.some((e) => e.inlineObjectElement)));
    if (hits.length !== 1) throw new Error(`Found ${hits.length} caption(s) with an image above. Nothing changed.`);
    const above = paras.slice(Math.max(0, hits[0].i - 3), hits[0].i).reverse().find((q) => q.paragraph.elements?.some((e) => e.inlineObjectElement));
    const element = above.paragraph.elements.find((e) => e.inlineObjectElement);
    const object = doc.inlineObjects?.[element.inlineObjectElement.inlineObjectId]?.inlineObjectProperties?.embeddedObject;
    const width = object?.size?.width?.magnitude;
    if (!width) throw new Error("The old image has no size. Nothing changed.");
    const data = readFileSync(file);
    const height = Math.round((width * data.readUInt32BE(20)) / data.readUInt32BE(16));
    console.log(`${caption} : the image of the paragraph at ${element.startIndex} (width ${Math.round(width)} pt) becomes ${file} (height ${height} pt).`);
    if (!args.includes("--yes")) { console.log("\nDry run. Nothing was uploaded or changed. Add --yes to write."); return; }
    const token = await accessToken();
    const drive = async (url, init = {}) => {
      const res = await fetch(url, { ...init, headers: { Authorization: `Bearer ${token}`, ...(init.headers ?? {}) } });
      if (res.status === 204) return {};
      const json = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(`Drive API ${res.status}: ${json.error?.message ?? "request failed"}`);
      return json;
    };
    let id;
    try {
      const boundary = "b" + randomBytes(8).toString("hex");
      const meta = JSON.stringify({ name: "unipass-report-replace.png", mimeType: "image/png" });
      const body = Buffer.concat([Buffer.from(`--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${meta}\r\n--${boundary}\r\nContent-Type: image/png\r\n\r\n`), data, Buffer.from(`\r\n--${boundary}--`)]);
      id = (await drive("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id", { method: "POST", headers: { "Content-Type": `multipart/related; boundary=${boundary}` }, body })).id;
      await drive(`https://www.googleapis.com/drive/v3/files/${id}/permissions`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ role: "reader", type: "anyone" }) });
      const at = element.startIndex;
      await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests: [
        { deleteContentRange: { range: { startIndex: at, endIndex: at + 1 } } },
        { insertInlineImage: { location: { index: at }, uri: `https://drive.google.com/uc?export=download&id=${id}`, objectSize: { width: pt(width), height: pt(height) } } },
      ], writeControl: { requiredRevisionId: doc.revisionId } }) });
      console.log("\nReplaced.");
    } finally {
      if (id) {
        try { await drive(`https://www.googleapis.com/drive/v3/files/${id}`, { method: "DELETE" }); console.log("Removed the temporary Drive file."); }
        catch (e) { console.log(`Could not delete Drive file ${id}: ${e.message}. Delete it by hand (name unipass-report-replace.png).`); }
      }
    }
    return;
  }
  if (cmd === "clean-references") {
    // In the TÀI LIỆU THAM KHẢO list: removes "Truy cập ngày dd/mm/yyyy, " and turns each URL into a clickable link.
    // Dry run unless --yes. Safe to repeat: a paragraph with no phrase and an already linked URL adds nothing.
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const refs = pickHeading(headings, "TÀI LIỆU THAM KHẢO");
    const next = headings.find((h) => h.start > refs.start);
    const refsEnd = next ? next.start : Infinity;
    const links = [];
    const deletes = [];
    for (const el of paragraphsOf(doc.body.content)) {
      if (el.startIndex < refs.end || el.startIndex >= refsEnd) continue;
      let offset = 0;
      for (const e of el.paragraph.elements ?? []) {
        const content = e.textRun?.content ?? "";
        const base = e.startIndex;
        const phrase = content.match(/Truy cập ngày \d{1,2}\/\d{1,2}\/\d{4},\s+/);
        if (phrase) deletes.push({ startIndex: base + phrase.index, endIndex: base + phrase.index + phrase[0].length });
        const url = content.match(/https?:\/\/[^\s)]+/);
        if (url && !e.textRun.textStyle?.link) {
          const clean = url[0].replace(/[.,;]+$/, "");
          links.push({ startIndex: base + url.index, endIndex: base + url.index + clean.length, url: clean });
        }
        offset += content.length;
      }
    }
    console.log(`Phrases to remove: ${deletes.length}. URLs to link: ${links.length}.`);
    if (!args.includes("--yes")) { console.log("Dry run. Nothing was written. Add --yes to write."); return; }
    const requests = [
      ...links.map((l) => ({ updateTextStyle: { range: { startIndex: l.startIndex, endIndex: l.endIndex }, textStyle: { link: { url: l.url } }, fields: "link" } })),
      ...deletes.sort((a, b) => b.startIndex - a.startIndex).map((range) => ({ deleteContentRange: { range } })),
    ];
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "rewrite-references") {
    // Rewrites the TÀI LIỆU THAM KHẢO list from --file (same paragraph count, same positions) and renumbers every body marker
    // [n] with --map (JSON {old: new}), re-linking each marker. One atomic batch. Dry run unless --yes. A second run is refused
    // because the list already equals the file.
    const file = flag(args, "file");
    const mapFile = flag(args, "map");
    if (!file || !mapFile) throw new Error("Give --file <references.md> and --map <map.json>.");
    const map = JSON.parse(readFileSync(mapFile, "utf8"));
    const want = [];
    for (const line of readFileSync(file, "utf8").split("\n")) {
      if (!line.trim()) continue;
      const m = line.match(/^\[(\d+)\] (.*)$/);
      const link = line.match(/\[(https?:\/\/[^\]]+)\]\((https?:\/\/[^)]+)\)/);
      const text = link ? line.replace(link[0], link[2]) : line;
      const at = link ? text.indexOf(link[2]) : -1;
      want.push({ text, entry: m ? Number(m[1]) : 0, url: link ? link[2] : null, at });
    }
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const refs = pickHeading(headings, "TÀI LIỆU THAM KHẢO");
    const next = headings.find((h) => h.start > refs.start);
    const refsEnd = next ? next.start : Infinity;
    const paras = [];
    for (const el of paragraphsOf(doc.body.content)) {
      if (el.startIndex < refs.end || el.startIndex >= refsEnd) continue;
      const text = (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("");
      if (text.trim()) paras.push({ el, text: text.replace(/\n$/, "") });
    }
    if (paras.length !== want.length) throw new Error(`The Doc list has ${paras.length} paragraphs, the file ${want.length}. Nothing was changed.`);
    if (paras.every((p, i) => p.text === want[i].text)) { console.log("The list already equals the file. Nothing to do."); return; }
    const oldNums = paras.map((p) => p.text.match(/^\[(\d+)\] /)).filter(Boolean).map((m) => Number(m[1]));
    if (oldNums.some((n, i) => n !== i + 1)) throw new Error("The Doc list is not numbered 1..N in order. Nothing was changed.");
    const urlOf = new Map(want.filter((w) => w.entry).map((w) => [w.entry, w.url]));
    const ops = [];
    paras.forEach((p, i) => {
      const w = want[i];
      const start = p.el.startIndex;
      const oldLen = p.text.length;
      const range = { startIndex: start, endIndex: start + w.text.length };
      const reqs = [
        { insertText: { location: { index: start }, text: w.text } },
        { deleteContentRange: { range: { startIndex: start + w.text.length, endIndex: start + w.text.length + oldLen } } },
        { updateTextStyle: { range, textStyle: { bold: !w.entry, weightedFontFamily: { fontFamily: FORMAT.font }, fontSize: { magnitude: FORMAT.body, unit: "PT" } }, fields: "bold,link,underline,foregroundColor,weightedFontFamily,fontSize" } },
        { updateParagraphStyle: { range, paragraphStyle: { indentFirstLine: { magnitude: w.entry ? FORMAT.firstLine : 0, unit: "PT" } }, fields: "indentFirstLine" } },
      ];
      if (w.url) reqs.push({ updateTextStyle: { range: { startIndex: start + w.at, endIndex: start + w.at + w.url.length }, textStyle: { link: { url: w.url } }, fields: "link" } });
      ops.push({ pos: start, reqs });
    });
    let markers = 0;
    for (const el of paragraphsOf(doc.body.content)) {
      if (el.startIndex >= refs.start && el.startIndex < refsEnd) continue;
      for (const e of el.paragraph.elements ?? []) {
        const content = e.textRun?.content;
        if (!content) continue;
        for (const m of content.matchAll(/\[(\d+)\]/g)) {
          const nn = map[m[1]];
          if (!nn) continue;
          const start = e.startIndex + m.index;
          const newDigits = String(nn);
          const link = urlOf.get(nn) ? { url: urlOf.get(nn) } : { headingId: refs.id };
          ops.push({ pos: start, reqs: [
            { insertText: { location: { index: start + 1 }, text: newDigits } },
            { deleteContentRange: { range: { startIndex: start + 1 + newDigits.length, endIndex: start + 1 + newDigits.length + m[1].length } } },
            { updateTextStyle: { range: { startIndex: start, endIndex: start + 2 + newDigits.length }, textStyle: { link }, fields: "link" } },
          ] });
          markers++;
        }
      }
    }
    console.log(`List paragraphs rewritten: ${paras.length}. Body markers renumbered and re-linked: ${markers}.`);
    if (!args.includes("--yes")) { console.log("Dry run. Nothing was written. Add --yes to write."); return; }
    const requests = ops.sort((a, b) => b.pos - a.pos).flatMap((o) => o.reqs);
    await docsCall(":batchUpdate", { method: "POST", body: JSON.stringify({ requests, writeControl: { requiredRevisionId: doc.revisionId } }) });
    console.log("\nWritten.");
    return;
  }
  if (cmd === "dump-references") {
    // Read-only: prints the style of each paragraph in the reference list (debug).
    const doc = await getDoc();
    const headings = findHeadings(doc);
    const refs = pickHeading(headings, "TÀI LIỆU THAM KHẢO");
    const next = headings.find((h) => h.start > refs.start);
    const refsEnd = next ? next.start : Infinity;
    for (const el of paragraphsOf(doc.body.content)) {
      if (el.startIndex < refs.end || el.startIndex >= refsEnd) continue;
      const t = (el.paragraph.elements ?? []).map((e) => e.textRun?.content ?? "").join("");
      const first = el.paragraph.elements?.[0]?.textRun?.textStyle ?? {};
      console.log(JSON.stringify({ i: el.startIndex, len: t.length, named: el.paragraph.paragraphStyle?.namedStyleType, ind: el.paragraph.paragraphStyle?.indentFirstLine?.magnitude, b: first.bold, it: first.italic, fs: first.fontSize?.magnitude, t: t.slice(0, 30) }));
    }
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
