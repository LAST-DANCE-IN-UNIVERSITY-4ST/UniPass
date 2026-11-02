---
paths:
  - "frontend/src/app/**/*.tsx"
  - "frontend/src/lib/i18n/**/*"
---
<!-- Generated from .cursor/rules by scripts/sync-claude-rules.mjs. Edit the .mdc file, not this one. -->

# i18n rules

Every user-visible string in the UniPass web UI goes through i18n with **2 locales: `vi`, `en` (default: `vi`)**.

Paths (under `frontend/`):

```text
frontend/src/lib/i18n/i18nContext.tsx
frontend/src/lib/i18n/dictionaries/vi.json
frontend/src/lib/i18n/dictionaries/en.json
```

## Usage

- Get `t` from `useTranslation()` (`frontend/src/lib/i18n/i18nContext.tsx`).
- Always call `t('namespace.key', { fallback: 'Văn bản tiếng Việt' })`. The fallback is what shows if a key is missing. Without it the user sees the raw last segment of the key (`saveChanges`).
- Interpolation: `t('x.count', { count: n, fallback: '{{count}} mục' })`. Placeholders are `{{name}}`.

```tsx
// ❌ BAD — hard-coded user-visible text
<Button>Lưu thay đổi</Button>

// ❌ BAD — no fallback
t('common.saveChanges')

// ✅ GOOD (default locale is vi)
const { t } = useTranslation()
<Button>{t('common.saveChanges', { fallback: 'Lưu thay đổi' })}</Button>
```

## Dictionaries

Add every new key to **both** dictionaries, with the **same nesting**:

| File | Role |
|---|---|
| `frontend/src/lib/i18n/dictionaries/vi.json` | Vietnamese (Default locale, source of truth) |
| `frontend/src/lib/i18n/dictionaries/en.json` | English |

- If you can't produce a good translation, put the Vietnamese text in `en` and say so in your summary. **Never leave a key out of a file.**
- Keep JSON valid: no trailing commas, and keep the 2-space indentation.
- After editing dictionaries, run the check below. In a task with screens, run it once the human has approved the screens (`approve ui`, `docs/agent/orchestrator.md` §Step 3a), not during the UI review:

```bash
node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs
```

## Namespaces

- Use an existing top-level namespace that matches the view (`common`, `nav`, `auth`, `wallet`, `ticket`, `ride`, `gate`, `clearing`, …). Only create a new namespace for a new view.
- Reuse generic labels from `common.*` (`save`, `cancel`, `delete`, …) instead of duplicating them.
- Nav labels: when a screen maps labels to keys (e.g. `TAB_LABEL_KEYS` / `CATEGORY_LABEL_KEYS`), update **both** the map and the `nav.*` entries in both dictionaries.

## Do not translate

- Strings that aren't user-visible (logs, analytics ids, backend enums) are not translated.
- Hard-coded strings already exist in places. **Translate only what you touch.**

## Ant Design

Align `ConfigProvider` `locale` with the active i18n locale (`vi` / `en`, default `vi`). Do not put Ant Design built-in chrome strings into the JSON dictionaries when the Ant locale pack (`vi_VN`, `en_US`) already covers them.
