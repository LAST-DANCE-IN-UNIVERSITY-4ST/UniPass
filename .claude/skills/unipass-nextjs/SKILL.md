---
name: unipass-nextjs
description: Next.js App Router conventions and Vitest or Playwright tests for UniPass screens. Use when a plan names the web UI. Do not put fare math in components.
---

# Next.js

Read `.cursor/rules/unipass-nextjs.mdc` and follow it.

Screens from `TEST.md` become App Router routes under `frontend/src/app`. For Ant Design, Tailwind, Zustand, and strict TypeScript, also follow skill `unipass-frontend`. Synchronous UI tests use Vitest and Testing Library. `async` Server Components and screen journeys use Playwright. Both official guides are the setup source.

Do not add the npm dependencies until `PLAN.md` lists them and step 2 is approved.

## References

| Item | Source |
|---|---|
| Vitest | https://nextjs.org/docs/app/guides/testing/vitest |
| Example | https://github.com/vercel/next.js/tree/canary/examples/with-vitest |
| Playwright | https://nextjs.org/docs/app/guides/testing/playwright |
