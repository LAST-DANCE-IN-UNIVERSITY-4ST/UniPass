---
paths:
  - "frontend/**/*.{ts,tsx,css}"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# Frontend (`frontend/`)

Stack locked for this app: **Next.js App Router** + **Ant Design** + **Tailwind CSS** + **Zustand**. TypeScript is strict. The UI shows integers the API returns. It does not compute fare, hold, release, or DTi.

User-visible copy: follow `.cursor/rules/unipass-frontend-i18n.mdc` (locales `en`, `vi`).

## Layout

```text
frontend/
  src/
    app/                 # App Router only — no pages/
    components/          # shared UI
    features/<name>/     # screen-scoped modules
    stores/              # Zustand stores
    types/               # shared domain/API types
    lib/                 # fetch clients, formatters, i18n (no fare math)
      i18n/
        i18nContext.tsx
        dictionaries/{vi,en}.json
  e2e/
```

- `"use client"` only when the file handles browser events, Ant Design interactivity, Zustand, or `useTranslation()`.
- Money fields stay `number` integers (VND). Never format from a float fare formula.
- Every user-visible string uses `t('namespace.key', { fallback: 'English text' })`. See `unipass-frontend-i18n`.

## TypeScript (strict, no `any`)

- Keep `strict: true`. Do not use `any`, `as any`, or `@ts-ignore` / `@ts-expect-error` to silence real errors.
- Prefer `unknown` + type guards over casts. Prefer `satisfies` over loose assertions.
- Every component props shape is an explicit `type` or `interface`. Event handlers name the payload type.
- API responses have typed DTOs under `src/types/`. Parse/narrow before use; do not pass `Record<string, unknown>` through the tree.
- Avoid `eslint-disable` for `@typescript-eslint/no-explicit-any`.

```tsx
// ❌ BAD
const onFinish = (values: any) => { ... }

// ✅ GOOD
type TopUpFormValues = { amountVnd: number }
const onFinish = (values: TopUpFormValues) => { ... }
```

## Ant Design

- Wrap the root once: `AntdRegistry` → `StyleProvider layer` → `ConfigProvider` (official App Router path: https://ant.design/docs/react/use-with-next).
- Use Ant Design for interactive controls (Form, Table, Modal, Button, Input, Select, message/notification).
- Do not restyle Ant Design internals with long Tailwind class stacks; theme via `ConfigProvider` tokens.
- Align Ant Design `ConfigProvider` `locale` with the active i18n locale (`en` / `vi`).

## Tailwind CSS

- Tailwind owns layout, spacing, and page shells (`flex`, `grid`, `gap`, `min-h-dvh`, breakpoints).
- Coexist with Ant Design via layered CSS (https://ant.design/docs/react/compatible-style):

```css
@layer theme, base, antd, components, utilities;
@import "tailwindcss";
```

- Prefer `min-h-dvh` over `min-h-screen`. Follow `unipass-responsive-ui` for safe-area and touch targets.

## Design system (layout and color)

Every screen follows skill `unipass-design-system`: green public-sector theme, one app shell, and the same tokens everywhere.

- Colors, radii, and shadows come only from `src/styles/tokens.css` (Tailwind `@theme`) and `src/lib/theme/antd-theme.ts` (root `ConfigProvider` theme). Change both in the same diff.
- No `#hex`, `rgb()`, `hsl()`, arbitrary colors such as `bg-[#…]`, or default palette classes such as `bg-green-600` outside those two files.
- Bus = `bus` (amber), Metro = `metro` (green), everywhere.
- Header and sidebar are built once in `src/components/layout/` and reused through route-group `layout.tsx`. Pages do not rebuild them.
- `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs` passes. Run it after the human approves the screens (`approve ui`, `docs/agent/orchestrator.md` §Step 3a), not after every edit.

## Zustand

- Client state only under `src/stores/`. Server Component data stays props/fetch — do not hydrate a store just to pass one value.
- Typed curried create (https://zustand.docs.pmnd.rs/guides/typescript):

```ts
import { create } from "zustand"

type SessionState = {
  accessToken: string | null
  setAccessToken: (token: string | null) => void
}

export const useSessionStore = create<SessionState>()((set) => ({
  accessToken: null,
  setAccessToken: (accessToken) => set({ accessToken }),
}))
```

- Components subscribe with selectors: `useSessionStore((s) => s.accessToken)`. Do not destructure the whole store.
- Persist only when the spec requires it (`persist` middleware + typed partial state). No secrets in `localStorage` beyond what the approved plan names.

## Do not

- Recompute fare / DTi / hold-release in the browser.
- Add Redux, MobX, Jotai, or a second UI kit unless a task References row re-approves.
- Import domain formula modules into components or stores.

## References

| Item | Source |
|---|---|
| Ant Design + Next.js | https://ant.design/docs/react/use-with-next |
| Ant Design CSS layers | https://ant.design/docs/react/compatible-style |
| Zustand TypeScript | https://zustand.docs.pmnd.rs/guides/typescript |
| Tailwind CSS | https://tailwindcss.com/docs |
| Next.js tests | `.cursor/rules/unipass-nextjs.mdc` |
| i18n (en / vi) | `.cursor/rules/unipass-frontend-i18n.mdc` |
| Layout and color | skill `unipass-design-system` |
