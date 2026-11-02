---
name: unipass-frontend
description: Next.js App Router, Ant Design, Tailwind CSS, Zustand, and i18n (vi/en, default vi) conventions for the UniPass frontend/ app with strict TypeScript (no any). Use when coding or reviewing screens under frontend/, adding Ant Design, Zustand, or translations, or when a plan names the web UI stack.
---

# UniPass frontend

Read and follow `.cursor/rules/unipass-frontend.mdc` and `.cursor/rules/unipass-frontend-i18n.mdc`. For layout, colors, and components read `unipass-design-system` before the first line of UI code. For viewport/safe-area patterns also read `unipass-responsive-ui`. For Vitest/Playwright setup read `unipass-nextjs`.

## When implementing

1. Put routes under `frontend/src/app` (App Router only).
2. Ant Design for interactive controls; Tailwind for layout; Zustand only for client state in `src/stores/`.
3. Keep TypeScript strict: no `any`, typed props, typed store state, typed API DTOs.
4. User-visible strings: `useTranslation()` + `t('namespace.key', { fallback: 'Văn bản tiếng Việt' })`; add the key to `vi.json` (default) and `en.json`.
5. Display API integers only — never compute fare, hold, release, or DTi in the browser.
6. Do not add npm packages until `PLAN.md` lists them and step 2 is approved. Stack names already approved for this app: `antd`, `@ant-design/nextjs-registry`, `@ant-design/cssinjs`, `zustand`, `tailwindcss`.

## UI review first

In a task step, show the screens before any check (`docs/agent/orchestrator.md` §Step 3a). After coding every screen in `PLAN.md`, run only `npx tsc --noEmit` in `frontend/`, then send the human one row per screen (route, role, viewport, states to check) and let them run `npm run dev`. Fix what they ask, rerun only `tsc`, and ask again. Run the Quick checks below once, after `approve ui` / `đồng ý giao diện`. After a later UI change, rerun only `npx eslint <changed files>` (and `npx vitest related --run <changed files>` at step 4).

## Quick checks

Run after `approve ui`, not after every edit.

- [ ] `npm run lint` passes
- [ ] No `any` / `as any` in the diff
- [ ] One root `AntdRegistry` + `StyleProvider layer` + `ConfigProvider`
- [ ] `@layer theme, base, antd, components, utilities` before Tailwind import
- [ ] Zustand uses `create<State>()((set) => ...)` and selector hooks
- [ ] Touched user-visible strings use `t(..., { fallback })` and exist in both dictionaries (`vi.json`, `en.json`)
- [ ] `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs` passes after dictionary edits
- [ ] Money shown as integer VND from the API
- [ ] Screen uses the shared shell and design tokens; `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs` passes

## References

| Item | Source |
|---|---|
| Rule | `.cursor/rules/unipass-frontend.mdc` |
| i18n rule | `.cursor/rules/unipass-frontend-i18n.mdc` |
| i18n check | `.cursor/skills/unipass-frontend/scripts/check-i18n.mjs` |
| Layout and color | skill `unipass-design-system` |
| Token check | `.cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs` |
| UI review step | `docs/agent/orchestrator.md` §Step 3a |
| Ant Design + Next.js | https://ant.design/docs/react/use-with-next |
| Zustand TypeScript | https://zustand.docs.pmnd.rs/guides/typescript |
