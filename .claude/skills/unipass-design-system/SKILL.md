---
name: unipass-design-system
description: The one UniPass visual standard, a green Vietnamese public-sector style, for every screen under frontend/. It covers the color tokens, the app shell (header, sidebar, content), typography, KPI cards, charts, filters, tables, badges, and responsive layout. Use when coding, styling, or reviewing any UniPass web screen, layout, or component, and whenever a plan names the web UI.
---

# Skill: UniPass design system (green admin dashboard UI)

## 0. How this applies in UniPass

Every screen under `frontend/` follows this skill. Do not invent another palette, shell, or spacing scale per screen. Stack rules (Next.js App Router, Ant Design, Tailwind CSS v4, Zustand, i18n) stay in `.cursor/rules/unipass-frontend.mdc`. This skill decides how the screens look.

### Tokens: one source, two consumers

The tokens in section 3 are the single source of colors, radii, and shadows. They live in exactly two files. Change both files in the same diff:

| File | Role |
|---|---|
| `frontend/src/styles/tokens.css` | CSS variables inside Tailwind `@theme`, so `bg-primary`, `text-text-muted`, `border-border`, `rounded-md`, and `shadow-card` exist. `globals.css` imports it after `@import "tailwindcss"`. |
| `frontend/src/lib/theme/antd-theme.ts` | The Ant Design `ThemeConfig` passed to the single root `ConfigProvider`, built from the same values. |

```css
/* frontend/src/styles/tokens.css — values copied from section 3 */
@theme {
  --color-primary: #07965f;
  --color-primary-dark: #006b45;
  --color-page: #f6f9f8;
  --color-metro: #07965f;
  --color-bus: #ffbf3f;
  /* …every --color-*, --radius-*, --shadow-* token from section 3 */
}
```

```ts
// frontend/src/lib/theme/antd-theme.ts — check token names against the installed antd version
import type { ThemeConfig } from "antd"

export const antdTheme: ThemeConfig = {
  token: {
    colorPrimary: "#07965f",
    colorSuccess: "#159957",
    colorWarning: "#e99a16",
    colorError: "#d64545",
    colorInfo: "#1686d9",
    colorBgLayout: "#f6f9f8",
    colorBgContainer: "#ffffff",
    colorBorder: "#e4ebe8",
    colorBorderSecondary: "#e4ebe8",
    colorText: "#233b3b",
    colorTextSecondary: "#718582",
    borderRadius: 8,
    borderRadiusLG: 12,
    controlHeight: 40,
  },
  components: {
    Layout: { headerBg: "#006b45", siderBg: "#006b45", bodyBg: "#f6f9f8" },
    Menu: { darkItemBg: "#006b45", darkSubMenuItemBg: "#006b45" },
  },
}
```

Spacing uses the Tailwind scale, which is 4 px per unit and matches `--space-*`: `p-4` is 16 px, `gap-5` is 20 px, and `p-6` is 24 px. Do not add a second spacing system.

### Hard rules

- No raw color literals in components or feature CSS. That means no `#hex`, `rgb()`, or `hsl()`, no Tailwind arbitrary colors such as `bg-[#07965f]`, and no Tailwind default palette classes such as `bg-green-600` or `text-red-500`. Use the token classes or the Ant Design theme. The only exceptions are the two token files.
- Bus is always `bus` (amber) and Metro is always `metro` (green): in charts, legends, icons, badges, and tables.
- Build the shell once in `frontend/src/components/layout/` (`AppShell`, `AppHeader`, `SidebarNavigation`). Every route group reuses it through its `layout.tsx`, and pages never rebuild a header or sidebar.
- Desktop admin and operator screens (≥ 1024 px) use the full header and sidebar shell. Passenger mobile screens (360–440 px, see `unipass-responsive-ui`) keep the same tokens, typography, buttons, and badges but use the compact header and drawer from section 7 instead of a fixed sidebar.
- Vietnamese labels in this skill (such as "Tổng quan", "Tìm kiếm", and "Đã bù trừ") are examples of copy. On screen they still go through `t('namespace.key', { fallback })` with keys in `en`, `vi`, and `id`.
- Money values are integers in VND that the API returns. This skill formats them. It never computes fare, hold, release, or DTi.
- A chart library is a new package. Name it in `PLAN.md` and get step 2 approved before installing it.

### Check

Run this from the repository root once the human has approved the screens (`approve ui`, `docs/agent/orchestrator.md` §Step 3a), and again before `approve 4`. Do not run it during the UI review. It must print `OK`:

```bash
node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs
```

It flags raw color literals and Tailwind default palette classes in `frontend/src`, except in the two token files. If a line truly needs a literal (for example an SVG asset), end it with the comment `design-tokens-ignore` and give the reason in `PLAN.md`.

## 1. Goal

Implement a production-quality administrative dashboard inspired by the provided Bus–Metro revenue reconciliation reference. The result should feel like a Vietnamese public-sector operations platform: trustworthy, structured, calm, data-dense, and easy to scan.

Use the reference image as a visual guide, not as a literal screenshot to trace. Preserve its visual hierarchy and design language while adapting labels and content to the real product.

## 2. Non-negotiable visual direction

- **Primary theme:** green government-style interface.
- **Canvas:** near-white / very light cool gray.
- **Header and sidebar:** deep-to-medium green with subtle tonal gradients or restrained decorative line art.
- **Accent colors:** green for primary actions and positive/reconciled states; blue and amber for distinct transport categories; red only for destructive actions, errors, or exceptional states.
- **Overall appearance:** modern enterprise dashboard, clean spacing, restrained shadows, thin borders, rounded cards, clear typography.
- **Avoid:** dominant red theme, neon greens, heavy glassmorphism, excessive gradients, giant headings, oversized empty areas, random colorful cards, unnecessary animation, and decorative elements that compete with data.

## 3. Suggested design tokens

Define these as CSS variables or the project's equivalent tokens. Adjust only when an existing design system requires it.

```css
:root {
  --color-primary: #07965f;
  --color-primary-hover: #067d50;
  --color-primary-dark: #006b45;
  --color-primary-soft: #e8f7ef;
  --color-primary-border: #ccebd9;

  --color-page: #f6f9f8;
  --color-surface: #ffffff;
  --color-surface-muted: #f2f6f5;
  --color-border: #e4ebe8;

  --color-text: #233b3b;
  --color-text-muted: #718582;
  --color-text-inverse: #ffffff;

  --color-metro: #07965f;
  --color-bus: #ffbf3f;
  --color-info: #1686d9;
  --color-success: #159957;
  --color-success-soft: #e1f6eb;
  --color-warning: #e99a16;
  --color-warning-soft: #fff3d8;
  --color-danger: #d64545;
  --color-danger-soft: #fdeaea;

  --radius-sm: 8px;
  --radius-md: 12px;
  --radius-lg: 16px;

  --shadow-card: 0 2px 12px rgb(28 68 54 / 5%);
  --shadow-popover: 0 8px 24px rgb(28 68 54 / 12%);

  --space-1: 4px;
  --space-2: 8px;
  --space-3: 12px;
  --space-4: 16px;
  --space-5: 20px;
  --space-6: 24px;
  --space-8: 32px;
}
```

### Color usage rules

- Use `--color-primary` for primary buttons, active navigation accents, links that represent the main action, and selected chart series.
- Use `--color-primary-dark` for the header/sidebar background. A subtle gradient is allowed, for example `linear-gradient(120deg, #087b50, #07965f)`.
- Use pale green only as a background tint for selected items, success states, or relevant KPI cards.
- Keep the main content background close to white. Do not fill the entire page with saturated green.
- Keep Bus consistently amber (`--color-bus`) and Metro consistently green (`--color-metro`) across charts, legends, icons, and tables.
- Do not communicate status by color alone; pair status colors with readable text.
- Check text contrast, especially white text on green and muted labels on pale backgrounds.

## 4. Page layout

Use a stable application shell:

1. **Top header**
   - Full width, approximately 88–108 px high on desktop.
   - Green background with subtle local-pattern/transport illustration if assets already exist.
   - Left: government/product mark and organization name.
   - Center or next column: page/system title and optional subtitle.
   - Right: notifications, user avatar, user name/role, and account menu.
   - Keep header content aligned vertically and avoid wrapping at common desktop widths.
   - Do not fabricate official logos or imply government endorsement if the real project does not provide approved assets. Use a neutral product mark when needed.

2. **Left navigation**
   - Desktop width approximately 220–240 px.
   - Deep green background, full-height below the header.
   - Icon + Vietnamese label per item.
   - Active item: pale green or softly translucent light surface, rounded corners, strong readable text.
   - Keep spacing and icon sizes consistent.
   - Suggested items for this domain: Tổng quan, Doanh thu vé, Bù trừ doanh thu, Đơn vị vận hành, Lịch sử giao dịch, Báo cáo, Cài đặt.
   - On tablet/mobile, collapse to an icon rail or drawer. Do not let the sidebar squeeze the main content into an unusable width.

3. **Main content**
   - Light canvas with approximately 22–24 px desktop padding.
   - Use a consistent vertical rhythm between filter bar, KPI cards, charts, and tables.
   - Prefer grid/flex layouts over absolute positioning.
   - The main content should be the focus; decoration remains secondary.

Suggested desktop hierarchy:

```text
┌─────────────────────────────────────────────────────────────────┐
│ Header: brand / page title / notifications / user               │
├────────────┬────────────────────────────────────────────────────┤
│ Sidebar    │ Filters: date range / operator / route / search     │
│            ├────────────────────────────────────────────────────┤
│            │ KPI cards: total / Metro / Bus / reconciled amount  │
│            ├─────────────────────────────┬───────────────────────┤
│            │ Revenue + reconciliation    │ Revenue share chart   │
│            │ trend chart                 │                       │
│            ├─────────────────────────────┴───────────────────────┤
│            │ Recent reconciliation transactions table            │
└────────────┴────────────────────────────────────────────────────┘
```

## 5. Component rules

### Filter bar

- Place filters in a single aligned surface near the top of the main content.
- Typical filters: date range, operating company, route, and a primary “Tìm kiếm” action.
- Use consistent heights (about 40–44 px), subtle borders, 8–10 px corner radius, and visible labels.
- On narrower screens, wrap into two columns or stack vertically.
- Search and reset actions must work; do not render decorative, non-functional controls.

### KPI cards

- Desktop: four cards in one row when there is sufficient width.
- Example metrics:
  - Tổng doanh thu vé liên thông
  - Doanh thu Metro
  - Doanh thu Bus
  - Tổng số tiền bù trừ
- Each card includes a clear label, prominent formatted value, category icon, and optional comparison with the previous period.
- Use restrained tinted backgrounds: pale green for overall/reconciled, pale blue for information, pale amber for Bus.
- Values should be the strongest text element in each card, but must not overflow.
- Use real data when available. Never invent metrics and present them as real; use clearly marked mock data during prototyping.

### Charts

- Revenue trend chart: compare Metro and Bus by date and show the reconciliation amount as a line only when the data supports it.
- Revenue-share chart: donut/pie with total in the center and a concise legend with amounts and percentages.
- Legends must use the same category colors as the rest of the application.
- Provide chart titles, readable axes, tooltips, empty states, and accessible labels where supported.
- Avoid 3D charts, excessive grid lines, decorative gradients inside charts, and unlabeled color-only meanings.
- If there is no charting library in the project, check the current stack before adding a dependency. Prefer an existing library.

### Transaction table

- Use a white surface with a clear title row and a “Xem tất cả” link/action.
- Typical columns: Thời gian, Mã giao dịch, Đơn vị vận hành, Tuyến, Loại phương tiện, Số tiền bù trừ, Trạng thái, Thao tác.
- Align monetary values consistently; use tabular numerals if available.
- Use compact but comfortable row heights, subtle separators, and a lightly tinted table header.
- Status examples:
  - “Đã bù trừ” → pale green badge
  - “Đang xử lý” → pale amber badge
  - “Thất bại” → pale red badge
- Provide loading, empty, error, and pagination states as appropriate.
- On mobile, use a responsive table strategy: horizontal scrolling, selected columns, or a stacked row/card view. Do not silently hide important financial information.

### Buttons, inputs, and badges

- Primary button: green fill, white text, visible hover/focus state.
- Secondary button: white or muted surface with a thin border.
- Destructive button: red only when the action is destructive.
- Inputs: clear labels, consistent height, visible focus ring, and meaningful placeholder text.
- Badges: pale background + readable foreground; use short labels and never rely on color alone.
- Icons: use the icon library already installed. Keep icons consistent in stroke, size, and alignment.

## 6. Typography and spacing

- Use the existing project font if it supports Vietnamese well. Otherwise use a modern sans-serif such as Inter with a Vietnamese-capable fallback.
- Use a clear hierarchy:
  - Page/system title: 22–28 px, semibold/bold.
  - Section title: 15–18 px, semibold.
  - KPI value: 20–24 px, semibold/bold.
  - Body/table: 13–15 px.
  - Secondary metadata: 12–13 px, while preserving readability.
- Use sentence case for Vietnamese labels; avoid ALL CAPS except short identifiers.
- Keep labels and values aligned to a consistent grid.
- Prefer 16–24 px card padding and 16–20 px gaps between major sections.
- Avoid arbitrary one-off margins. Reuse spacing tokens.

## 7. Responsive behavior

- **Large desktop (≥ 1280 px):** fixed sidebar, full header, four KPI cards, two chart panels, full table.
- **Tablet (768–1279 px):** allow sidebar collapse; KPI cards use two columns; chart panels may stack.
- **Mobile (< 768 px):** drawer navigation, compact header, one-column KPI cards or two columns only if legible, stacked filters, charts full width, table scroll/alternative layout.
- Prevent horizontal overflow at the page level.
- Use `min-width: 0` on grid/flex children where needed.
- Long Vietnamese labels, large currency values, and transaction IDs must wrap or truncate intentionally without overlapping adjacent content.

## 8. Interaction and accessibility

- All buttons, filters, menu items, tabs, and table actions must have real behavior or be clearly marked as placeholders.
- Provide hover, active, focus-visible, disabled, loading, success, and error states as relevant.
- Support keyboard navigation and visible focus indicators.
- Use semantic landmarks and real buttons/links rather than clickable generic containers.
- Inputs must have associated labels. Icons that are decorative should be hidden from assistive technology; icon-only controls need accessible names.
- Charts should have an adjacent text summary or accessible table where practical.
- Respect reduced-motion preferences. Animations should be subtle and never required to understand state.

## 9. Engineering rules for the coding agent

1. Inspect the repository before coding: identify framework, routing, styling method, component library, icon library, chart library, existing layout, and design tokens.
2. Reuse existing dependencies and components. Do not replace the project's architecture or install a new UI library without a clear need.
3. Separate reusable components when they have clear responsibilities, for example:
   - `AppHeader`
   - `SidebarNavigation`
   - `DashboardFilters`
   - `KpiCard`
   - `RevenueTrendChart`
   - `RevenueShareChart`
   - `ReconciliationTransactionsTable`
4. Keep data separate from presentation. Use typed interfaces/types for KPI metrics, chart series, filters, and transactions where the stack supports it.
5. Preserve existing API contracts and business logic. Do not change backend behavior merely to match mock data.
6. Avoid monolithic components, duplicated CSS, magic numbers, and broad global styles that break other pages.
7. Use the project's naming conventions and formatting/lint rules.
8. Do not use absolute positioning for the overall page layout. Reserve it for small decorative details or overlays.
9. Never expose secrets, tokens, or private configuration in frontend code.
10. Do not claim that filters, pagination, downloads, or actions work unless they are actually wired up.
11. Use mock data only when API data is unavailable or when building a clearly identified prototype. Keep mock data in a separate fixture/module.
12. Do not modify unrelated files.

## 10. Implementation workflow

Before editing:
- Inspect the app structure and current page.
- Identify what can be reused.
- Summarize the intended component breakdown and files to change.
- Identify missing data/API requirements. Do not invent backend contracts.

Then implement:
- Build the application shell first: header, sidebar, and main content container.
- Add the filter bar and KPI row.
- Add chart panels and the transaction table.
- Wire real data and interactions where APIs exist.
- Add loading, empty, error, and responsive states.
- Keep styling consistent through tokens rather than local ad hoc values.

After implementation (in a task step, follow `docs/agent/orchestrator.md` §Step 3a):
- Run only the type-check (`npx tsc --noEmit`). Then ask the human to check the screens with `npm run dev` at the widths below, and fix what they ask before anything else.
- After `approve ui`: run lint and the token and i18n checks. Tests come at step 4 and `next build` once at its end.
- Fix regressions caused by the changes.
- Check the page at desktop, tablet, and mobile widths.
- Verify no clipping, overflow, unreadable contrast, broken navigation, or inconsistent Bus/Metro colors.
- Report which files changed, what was implemented, what was tested, and any remaining limitations.

## 11. Acceptance checklist

- [ ] Header and sidebar follow the green visual system.
- [ ] Main canvas is light, with white cards and subtle borders/shadows.
- [ ] Primary actions and active navigation use green.
- [ ] Bus is consistently amber and Metro is consistently green.
- [ ] KPI cards have consistent height, padding, typography, and alignment.
- [ ] Charts have titles, legends, readable labels, and responsive containers.
- [ ] Table includes clear headers, readable financial values, and text-based status badges.
- [ ] Vietnamese text and currency values do not overlap or clip.
- [ ] Loading, empty, and error states are considered.
- [ ] Layout works on desktop, tablet, and mobile.
- [ ] Controls work and are keyboard accessible.
- [ ] Existing project conventions and business logic are preserved.
- [ ] The human approved the screens (`approve ui`) before lint and tests ran.
- [ ] Lint/type-check/build have been run where available.

## 12. Default instruction to the agent

When asked to build or modify a dashboard, follow this skill as the visual and implementation baseline. First inspect the existing repository and adapt the design to its stack. Prioritize fidelity to the green reference, clear information hierarchy, reusable components, real functionality, and responsive behavior over decorative effects.
