<!-- BEGIN:nextjs-agent-rules -->

## This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->

## UniPass UI standard

Every screen follows `../.cursor/skills/unipass-design-system/SKILL.md` (green theme, one app shell, shared tokens) and `../.cursor/rules/unipass-frontend.mdc`. Before handing back UI work, run this from the repository root:

```bash
node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs
```
