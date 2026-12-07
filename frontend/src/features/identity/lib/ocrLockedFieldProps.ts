/** Input props for fields filled by OCR: silver background, not editable. */
export const OCR_LOCKED_INPUT_CLASS =
  "!cursor-not-allowed !border-border !bg-surface-muted !text-text shadow-none"

export function ocrLockedFieldProps(locked: boolean): { readOnly?: boolean; className?: string } {
  return locked ? { readOnly: true, className: OCR_LOCKED_INPUT_CLASS } : {}
}

export function collectOcrLockedKeys(
  values: Record<string, string | undefined | null>,
  keys: readonly string[],
): Set<string> {
  const next = new Set<string>()
  for (const key of keys) {
    const raw = values[key]
    if (raw != null && String(raw).trim() !== "") next.add(key)
  }
  return next
}