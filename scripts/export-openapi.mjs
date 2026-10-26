#!/usr/bin/env node
// Exports the running API's OpenAPI document and writes readable Vietnamese API docs.
//   node scripts/export-openapi.mjs [baseUrl]        default http://localhost:8080 (or env UNIPASS_API_URL)
//   node scripts/export-openapi.mjs --check [baseUrl] exit 1 when docs/api is out of date
// Needs Node 18+ and a running server (docker compose up). No dependency to install.
import { existsSync, mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const args = process.argv.slice(2);
const check = args.includes("--check");
const base = (args.find((a) => !a.startsWith("--")) ?? process.env.UNIPASS_API_URL ?? "http://localhost:8080").replace(/\/$/, "");
const OUT = "docs/api";
const METHODS = ["get", "post", "put", "patch", "delete"];

async function getJson(path) {
  const res = await fetch(`${base}${path}`, { headers: { Accept: "application/json" } });
  if (!res.ok) throw new Error(`${path} -> HTTP ${res.status}`);
  return res.json();
}

const resolveRef = (doc, ref) => ref.replace(/^#\//, "").split("/").reduce((node, key) => node?.[key], doc);

// Flattens a schema into rows { name, type, required, note }.
function fields(doc, schema, prefix = "", seen = new Set()) {
  if (!schema) return [];
  if (schema.$ref) {
    if (seen.has(schema.$ref)) return [];
    return fields(doc, resolveRef(doc, schema.$ref), prefix, new Set([...seen, schema.$ref]));
  }
  if (schema.allOf) return schema.allOf.flatMap((s) => fields(doc, s, prefix, seen));
  if (schema.type === "array") return fields(doc, schema.items, `${prefix}[]`, seen);
  if (schema.type !== "object" && !schema.properties) return [];
  const required = new Set(schema.required ?? []);
  return Object.entries(schema.properties ?? {}).flatMap(([name, prop]) => {
    const path = prefix ? `${prefix}.${name}` : name;
    const target = prop.$ref ? resolveRef(doc, prop.$ref) : prop;
    const nested = target.type === "object" || target.properties || target.type === "array" || target.allOf;
    const row = { name: path, type: typeOf(doc, prop), required: required.has(name) ? "yes" : "", note: noteOf(target) };
    const children = nested ? fields(doc, prop, path, seen) : [];
    return [row, ...children];
  });
}

function typeOf(doc, schema) {
  if (schema.$ref) {
    const target = resolveRef(doc, schema.$ref);
    return target.enum ? `enum (${target.enum.join(", ")})` : schema.$ref.split("/").pop();
  }
  if (schema.enum) return `enum (${schema.enum.join(", ")})`;
  if (schema.type === "array") return `${typeOf(doc, schema.items ?? {})}[]`;
  return [schema.type ?? "object", schema.format].filter(Boolean).join(" ");
}

function noteOf(schema) {
  const parts = [];
  if (schema.description) parts.push(schema.description.replace(/\.\s*$/, ""));
  if (schema.minimum !== undefined) parts.push(`>= ${schema.minimum}`);
  if (schema.maximum !== undefined) parts.push(`<= ${schema.maximum}`);
  if (schema.minLength !== undefined) parts.push(`length >= ${schema.minLength}`);
  if (schema.maxLength !== undefined) parts.push(`length <= ${schema.maxLength}`);
  if (schema.pattern) parts.push(`pattern \`${schema.pattern}\``);
  if (schema.example !== undefined) parts.push(`example \`${JSON.stringify(schema.example)}\``);
  return parts.join(". ").replaceAll("|", "\\|").replaceAll("\n", " ");
}

const table = (rows) =>
  rows.length
    ? ["| Field | Type | Required | Notes |", "|---|---|---|---|", ...rows.map((r) => `| \`${r.name}\` | ${r.type} | ${r.required} | ${r.note} |`)].join("\n")
    : "None.";

function jsonSchemaOf(content) {
  return content?.["application/json"]?.schema ?? Object.values(content ?? {})[0]?.schema;
}

// Describes the security scheme named in the document: an HTTP scheme (bearer) or an API key in a header or cookie.
function authLine(doc, op) {
  if (Array.isArray(op.security) && op.security.length === 0) return "none (public)";
  const name = Object.keys((op.security ?? doc.security ?? [])[0] ?? {})[0];
  const scheme = doc.components?.securitySchemes?.[name];
  if (!scheme) return "required";
  if (scheme.type === "http") return `${scheme.scheme} token (\`${name}\`)`;
  if (scheme.type === "apiKey") return `${scheme.in} \`${scheme.name}\` (\`${name}\`)`;
  return `\`${name}\``;
}

function renderOperation(doc, path, method, op) {
  const lines = [`### ${method.toUpperCase()} \`${path}\``, ""];
  lines.push(`**${op.summary ?? op.operationId}**`, "");
  if (op.description) lines.push(op.description, "");
  lines.push(`Authentication: ${authLine(doc, op)}`, "");

  const params = (op.parameters ?? []).map((p) => ({
    name: `${p.name} (${p.in})`,
    type: typeOf(doc, p.schema ?? {}),
    required: p.required ? "yes" : "",
    note: noteOf({ ...(p.schema ?? {}), description: p.description }),
  }));
  if (params.length) lines.push("**Parameters**", "", table(params), "");

  const body = jsonSchemaOf(op.requestBody?.content);
  if (body) lines.push("**Body**", "", table(fields(doc, body)), "");

  lines.push("**Responses**", "", "| Status | Meaning |", "|---|---|");
  for (const [status, res] of Object.entries(op.responses ?? {}))
    lines.push(`| ${status} | ${(res.description ?? "").replaceAll("|", "\\|")} |`);
  lines.push("");

  const ok = Object.entries(op.responses ?? {}).find(([s]) => s.startsWith("2"));
  const okSchema = ok && jsonSchemaOf(ok[1].content);
  if (okSchema) lines.push(`**Response data (${ok[0]})**`, "", table(fields(doc, okSchema)), "");
  return lines.join("\n");
}

function renderDoc(doc, title) {
  const out = [`# ${title}`, "", "<!-- Generated by scripts/export-openapi.mjs. Edit the annotations in the controller and DTO, not this file. -->", ""];
  out.push(`${doc.info?.title ?? ""} ${doc.info?.version ?? ""}`.trim(), "");
  out.push("Every response uses the envelope `{ code, message, data }`. `code` equals the HTTP status. Money is an integer number of VND. Distance is an integer number of metres.", "");
  const byTag = new Map();
  for (const [path, item] of Object.entries(doc.paths ?? {}))
    for (const method of METHODS)
      if (item[method]) {
        const tag = item[method].tags?.[0] ?? "Other";
        byTag.set(tag, [...(byTag.get(tag) ?? []), { path, method, op: item[method] }]);
      }
  for (const [tag, ops] of [...byTag].sort(([a], [b]) => a.localeCompare(b))) {
    const desc = doc.tags?.find((t) => t.name === tag)?.description;
    out.push(`## ${tag}`, "", ...(desc ? [desc, ""] : []));
    out.push("| Method | Path | Summary |", "|---|---|---|");
    for (const { path, method, op } of ops) out.push(`| ${method.toUpperCase()} | \`${path}\` | ${op.summary ?? ""} |`);
    out.push("");
    for (const { path, method, op } of ops) out.push(renderOperation(doc, path, method, op));
  }
  return out.join("\n").replace(/\n{3,}/g, "\n\n").trimEnd() + "\n";
}

const slug = (group) => group.replace(/^\d+-/, "");

async function main() {
  const index = await getJson("/v3/api-docs/swagger-config");
  // springdoc lists { url: "/v3/api-docs/<group>", name: <displayName> }. The group id is the last path segment.
  const groups = (index.urls ?? []).map((u) => ({ id: decodeURIComponent(u.url.split("/").pop()), title: u.name, url: u.url }));
  const files = new Map();
  files.set("openapi.json", JSON.stringify(await getJson("/v3/api-docs"), null, 2) + "\n");
  for (const group of groups) {
    if (group.id.startsWith("0-")) continue;
    const doc = await getJson(group.url);
    if (!Object.keys(doc.paths ?? {}).length) continue;
    files.set(`${slug(group.id)}.md`, renderDoc(doc, `API ${group.title}`));
  }
  const names = [...files.keys()].filter((f) => f.endsWith(".md")).sort();
  files.set(
    "README.md",
    [
      "# API UniPass",
      "",
      "<!-- Generated by scripts/export-openapi.mjs. -->",
      "",
      "| Group | File |",
      "|---|---|",
      ...names.map((f) => `| ${f.replace(/\.md$/, "")} | [${f}](${f}) |`),
      "",
      "Machine-readable file: [openapi.json](openapi.json). Live page: `/swagger-ui.html` while the server runs.",
      "",
      "Regenerate after an API change: start the server (`docker compose up`), then run `node scripts/export-openapi.mjs`.",
      "",
    ].join("\n"),
  );

  if (check) {
    const stale = [...files].filter(([name, body]) => !existsSync(join(OUT, name)) || readFileSync(join(OUT, name), "utf8") !== body);
    if (stale.length) {
      console.error(`docs/api is out of date: ${stale.map(([n]) => n).join(", ")}`);
      process.exit(1);
    }
    console.log("docs/api is up to date");
    return;
  }
  mkdirSync(OUT, { recursive: true });
  for (const f of readdirSync(OUT)) if (!files.has(f)) rmSync(join(OUT, f));
  for (const [name, body] of files) writeFileSync(join(OUT, name), body);
  console.log(`wrote ${files.size} files to ${OUT}`);
}

main().catch((e) => {
  console.error(`export-openapi: ${e.message}. Is the server running at ${base}?`);
  process.exit(1);
});
