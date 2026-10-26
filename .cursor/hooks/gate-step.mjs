#!/usr/bin/env node
// Gate hook shared by Claude Code (.claude/settings.json) and Cursor (.cursor/hooks.json).
// Plain Node (same runtime as frontend/), so it runs the same on Ubuntu, macOS and Windows.
// Reads the hook payload from stdin. Exit 0 = allow, exit 2 = deny (message on stderr).
// Missing or unreadable gate file = allow (no task open).
import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";

const raw = readFileSync(0, "utf8");

function allow() {
  process.stdout.write('{"permission":"allow"}\n');
  process.exit(0);
}

function deny(message) {
  process.stdout.write(
    JSON.stringify({ permission: "deny", user_message: message, agent_message: message }) + "\n",
  );
  process.stderr.write(message + "\n");
  process.exit(2);
}

let payload = {};
try {
  payload = raw.trim() ? JSON.parse(raw) : {};
} catch {
  payload = {};
}

const input = payload.tool_input ?? payload.input ?? {};
const toolName = String(payload.tool_name ?? payload.hook_event_name ?? "").toLowerCase();
const command = String(input.command ?? payload.command ?? "");
const filePath = String(input.file_path ?? input.path ?? input.target_file ?? "").replaceAll("\\", "/");
const root =
  process.env.CLAUDE_PROJECT_DIR ?? payload.cwd ?? payload.workspace_roots?.[0] ?? process.cwd();

const gatePath = join(root, ".cursor", "agent-gate.json");
if (!existsSync(gatePath)) allow();

let gate;
try {
  gate = JSON.parse(readFileSync(gatePath, "utf8"));
} catch (e) {
  process.stderr.write(`gate-step: cannot read ${gatePath}: ${e.message}\n`);
  allow();
}

const step = Number(gate.step) || 0;
const approved = Number(gate.approvedThrough) || 0;
const waiting = Boolean(gate.awaitingApproval);

const cmd = command.toLowerCase();
const CODE_DIR = /(^|\/)(src|test|tests|backend|frontend|app|web|api|server)\//i;
const isWriteTool = /write|edit|replace|patch/.test(toolName);
const isDoc = /\.mdx?$/i.test(filePath) || /(^|\/)(docs|\.vibe|\.claude|\.cursor)\//.test(filePath);
const bashWritesCode =
  /(^|\s)(>|>>|tee|sed\s+-i|apply_patch)\b/.test(cmd) && CODE_DIR.test(cmd.replaceAll("\\", "/"));
const isCodeWrite = (isWriteTool && CODE_DIR.test(filePath) && !isDoc) || bashWritesCode;
const isTest =
  /pytest|mvn(w)?(\.cmd)?\s+(\S+\s+)*test|gradle(w)?(\.bat)?\s+test|npm\s+(run\s+)?test|pnpm\s+(run\s+)?test|\byarn\s+test|jest|vitest|playwright|go\s+test|dotnet\s+test/.test(
    cmd,
  );
const isCommit = /git\s+(commit|push)/.test(cmd);
const isGitAdd = /git\s+add/.test(cmd);

if (isCommit) {
  deny("Do not commit or push. Give the human the message '<jira-key>: description' and leave the commit to them.");
}
if (isGitAdd && (waiting || approved < 4)) {
  deny("Step 4 (tests) is not accepted yet. Do not stage files.");
}
if (waiting && (isCodeWrite || isTest)) {
  deny(`Step ${step} is waiting for approval. Reply 'approve ${step}' or 'dong y buoc ${step}' before editing code or running tests.`);
}
if (isCodeWrite && approved < 2) {
  deny("Step 2 (plan and test cases) is not approved. Do not edit code.");
}
if (isTest && approved < 3) {
  deny("Step 3 (code review) is not approved. Do not run tests.");
}
allow();
