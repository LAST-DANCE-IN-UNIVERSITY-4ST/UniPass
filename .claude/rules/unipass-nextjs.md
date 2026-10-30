---
paths:
  - "**/*.{ts,tsx}"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# Next.js

The product web UI lives in `frontend/` (App Router under `frontend/src/app`). App Router only. Do not add a `pages/` router. Stack details (Ant Design, Tailwind, Zustand, strict TypeScript) are in `.cursor/rules/unipass-frontend.mdc` and skill `unipass-frontend`.

The UI collects input and shows integers from the API. Fare, hold, release, and DTi are not computed here.

## Layout

```text
frontend/
  src/app/
    <route>/page.tsx
    <route>/loading.tsx
    <route>/error.tsx
  src/components/
  e2e/
  vitest.config.ts
  playwright.config.ts
```


- A route segment maps to a screen named in `TEST.md`.
- Server Components are the default. Add `"use client"` only on a component that handles a browser event.
- A Client Component receives plain props. It does not import a domain formula module.
- Route handlers (`route.ts`) proxy or validate input. They do not own a fare rule.
- `NEXT_PUBLIC_` variables are names the browser may see. Tokens and database URLs are server-only. Do not print secret values.

## Names

- Components: `SellMonthlyTicketForm`.
- Event handlers: `submitPhysicalCardRequest`.
- No `utils.ts` that hides a fare calculation.

## Vitest

Official setup: https://nextjs.org/docs/app/guides/testing/vitest

- `vitest` and React Testing Library.
- `vitest.config.ts` uses the React plugin, `vite-tsconfig-paths`, and `environment: 'jsdom'`.
- Colocate `Component.test.tsx` next to the component. Playwright stays in `e2e/`.
- Vitest covers synchronous Server Components, Client Components, and hooks. It does not cover `async` Server Components. Those screens go to Playwright.
- Query with `getByRole`. Assert the integer the spec names, not a screenshot and not a class name.
- `frontend` package script `test` runs Vitest once (`vitest run`), not the watch loop, so the agent gate can finish.


## Playwright

Official setup: https://nextjs.org/docs/app/guides/testing/playwright

- One `e2e/<screen>.spec.ts` per screen case in `TEST.md`.
- `baseURL` comes from `playwright.config.ts`. Use `page.goto("/path")`.
- Assert the URL and the accessible text the spec describes.
- Run against `next build` and `next start` when the plan says the case is a release check. The config may use `webServer` for a local run.
- Do not start this browser run at step 3. Step 4 runs it after `approve 3`.

## UI review before checks and tests

After coding the screens, run only `npx tsc --noEmit`, then let the human check them with `npm run dev` and send `approve ui` (`docs/agent/orchestrator.md` §Step 3a). Lint, `check-i18n`, `check-design-tokens`, Vitest, Playwright, and `next build` wait for that phrase. `next build` runs once, at the end of step 4. After a later UI change, rerun only `npx eslint <changed files>` and `npx vitest related --run <changed files>`; the full `npm test` runs once before `approve 4`.

## Do not add

A second UI kit, a second state library, or a second test runner beyond what `unipass-frontend` already locks (`antd`, `zustand`, Tailwind), unless that task's References row re-approves.

## References

| Item | Source |
|---|---|
| Vitest guide | https://nextjs.org/docs/app/guides/testing/vitest |
| Vitest example | https://github.com/vercel/next.js/tree/canary/examples/with-vitest |
| Playwright guide | https://nextjs.org/docs/app/guides/testing/playwright |
| Testing index | https://nextjs.org/docs/app/guides/testing |
