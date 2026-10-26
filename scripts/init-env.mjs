#!/usr/bin/env node
// Creates or completes .env for local development. Run from the repo root: node scripts/init-env.mjs [directory]
// - Copies .env.example to .env when .env is missing.
// - Adds every missing or empty key: fixed defaults for non-secret settings, random values for secrets.
// - Probes Docker once: when the host refuses `no-new-privileges` (snap Docker with AppArmor: "exec ...: operation not permitted"),
//   sets SERVER_NO_NEW_PRIVILEGES=false so the API container can start.
// - Never overwrites a value that is already set. Never prints a value, only key names.
// - Adds missing keys (secrets left empty) to .env.example so a fresh clone sees the full list.
// Works the same on Ubuntu, macOS and Windows. Needs Node 18+.
import { execFileSync } from "node:child_process";
import { randomBytes } from "node:crypto";
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const DIR = process.argv[2] ?? ".";
const ENV = join(DIR, ".env");
const EXAMPLE = join(DIR, ".env.example");

// key, default value (a number = size in bytes of a random secret), comment
const KEYS = [
  ["POSTGRES_DB", "unipass", "Database name"],
  ["POSTGRES_USER", "unipass", "Table owner, used by Flyway"],
  ["POSTGRES_PASSWORD", 24, "Password of POSTGRES_USER"],
  ["POSTGRES_APP_USER", "unipass_app", "Application role. Keep unipass_app"],
  ["POSTGRES_APP_PASSWORD", 24, "Password of the application role. Different from POSTGRES_PASSWORD"],
  ["POSTGRES_PORT", "5432", "Host port of Postgres"],
  ["SERVER_PORT", "8080", "Host port of the API"],
  ["API_BASE_PATH", "/api/v1", "Prefix of every controller path. Starts with /, no trailing /"],
  ["JWT_SECRET_KEY", 64, "Token signing key, at least 64 characters"],
  ["JWT_ACCESS_TOKEN_EXPIRATION", "3600000", "Milliseconds (1 hour)"],
  ["JWT_REFRESH_TOKEN_EXPIRATION", "604800000", "Milliseconds (7 days)"],
];

// True when this Docker host cannot exec any process under no-new-privileges. False when it can, or when Docker is unavailable.
function dockerBlocksNoNewPrivileges() {
  try {
    execFileSync("docker", ["run", "--rm", "--security-opt", "no-new-privileges:true", "alpine", "true"], { stdio: "pipe", timeout: 180000 });
    return false;
  } catch (error) {
    return /operation not permitted/i.test(`${error.stderr ?? ""}${error.stdout ?? ""}`);
  }
}

const read = (path) => (existsSync(path) ? readFileSync(path, "utf8") : "");
const newline = (text) => (text.includes("\r\n") ? "\r\n" : "\n");

function parse(text) {
  const values = new Map();
  for (const line of text.split(/\r?\n/)) {
    const match = /^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$/.exec(line);
    if (match) values.set(match[1], match[2].trim());
  }
  return values;
}

// Sets KEY=value on the existing line, or appends it. Keeps every other line as is.
function upsert(text, key, value, comment) {
  const eol = newline(text);
  const pattern = new RegExp(`^(\\s*${key}\\s*=).*$`, "m");
  if (pattern.test(text)) return text.replace(pattern, `$1${value}`);
  const head = text && !text.endsWith("\n") ? text + eol : text;
  return `${head}# ${comment}${eol}${key}=${value}${eol}`;
}

const example = read(EXAMPLE);
let envText = existsSync(ENV) ? read(ENV) : example;
const created = !existsSync(ENV);
const have = parse(envText);
const added = [];
const generated = [];

for (const [key, spec, comment] of KEYS) {
  if (have.get(key)) continue;
  const secret = typeof spec === "number";
  const value = secret ? randomBytes(spec).toString("hex") : spec;
  envText = upsert(envText, key, value, comment);
  (secret ? generated : added).push(key);
}
if (!have.get("SERVER_NO_NEW_PRIVILEGES") && dockerBlocksNoNewPrivileges()) {
  envText = upsert(envText, "SERVER_NO_NEW_PRIVILEGES", "false", "This Docker host refuses no-new-privileges. Dev only");
  added.push("SERVER_NO_NEW_PRIVILEGES");
}
writeFileSync(ENV, envText);

// .env.example lists every key. Secrets stay empty there.
let exampleText = example;
const inExample = parse(example);
const addedToExample = [];
for (const [key, spec, comment] of KEYS) {
  if (inExample.has(key)) continue;
  exampleText = upsert(exampleText, key, typeof spec === "number" ? "" : spec, comment);
  addedToExample.push(key);
}
if (addedToExample.length) writeFileSync(EXAMPLE, exampleText);

console.log(created ? `Created ${ENV}.` : `Updated ${ENV}.`);
console.log(`Defaults set: ${added.length ? added.join(", ") : "none"}`);
console.log(`Random secrets generated: ${generated.length ? generated.join(", ") : "none"}`);
if (addedToExample.length) console.log(`Added to ${EXAMPLE} (secrets empty): ${addedToExample.join(", ")}`);
console.log("Existing values were kept. Do not commit .env.");
