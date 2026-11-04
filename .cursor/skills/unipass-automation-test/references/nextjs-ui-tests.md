# Next.js UI scenario tests (Vitest)

Default for **Kind `screen`** T-rows when the spec does not require a real browser.

Official Vitest setup: https://nextjs.org/docs/app/guides/testing/vitest

## Layout

The repo uses a **`frontend/tests/`** tree (task plans may name subpaths):

```text
frontend/tests/
  unit/…           # stores, hooks, API client — often U-ids
  components/…     # screen T-rows (Testing Library)
  support/
    fakeApi.ts     # stub fetch by method + path
    setup.ts       # afterEach cleanup, matchMedia, etc.
  e2e/README.md    # manual steps when Playwright excluded
```

Some tasks colocate `*.test.tsx` next to components — follow **`PLAN.md`** for the task at hand.

## Pattern

1. Import component under test and providers (`I18nProvider`, etc.).
2. `vi.mock('next/navigation', …)` when testing redirects.
3. `installFakeApi({ 'POST /api/v1/…': ok(payload) })` before render.
4. Act with `fireEvent` or `userEvent` on roles/labels (see [locator-strategy.md](locator-strategy.md)).
5. Assert router calls, store state, and visible text from Expected — cite spec in comment.

```typescript
it("T7 passenger login starts session and navigates to /tickets", async () => {
  setCsrfCookie();
  installFakeApi({ "POST /api/v1/auth/login": ok({ otpRequired: false, user: aUser({ userType: "PASSENGER" }) }) });
  render(<LoginForm />);

  fillLogin("passenger@unipass.test", "Password@123");

  await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/tickets"));
  expect(useAuthStore.getState().status).toBe("authenticated");
});
```

## Rules

- **No live backend** in Vitest screen tests unless an explicit T-row requires integrated e2e (then use Playwright or manual README).
- Do not compute fares in the test; pass API integers into props or fake responses.
- Reset modules/stores in `setup.ts` so order of tests does not leak state.
- Package script: `npm test` → `vitest run` (single run for agent gate).

## async Server Components

Vitest does not cover `async` Server Components. Those T-rows go to **Playwright** (if approved) or manual e2e documentation.

## i18n

Default locale is Vietnamese. Queries must use the same strings users see (`getByRole('button', { name: 'Đăng nhập' })`). When adding keys, follow `unipass-frontend` and run i18n check if dictionaries change.
