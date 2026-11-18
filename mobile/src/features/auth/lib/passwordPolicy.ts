/** A condition of the password rule that a candidate does not meet (srs-01 UP-IAM-28; UNI-13 Q75). */
export type PasswordRule = "minLength" | "maxLength" | "maxBytes" | "upper" | "lower" | "digit" | "special"

export const PASSWORD_MIN_LENGTH = 8
export const PASSWORD_MAX_LENGTH = 64
export const PASSWORD_MAX_BYTES = 72

/** Every condition, in the order the hint lists them. */
export const PASSWORD_RULES: readonly PasswordRule[] = [
  "minLength",
  "maxLength",
  "maxBytes",
  "upper",
  "lower",
  "digit",
  "special",
]

/**
 * Lists the conditions the password misses: 8–64 characters, at most 72 UTF-8 bytes, an upper-case letter,
 * a lower-case letter, a digit and a special character. Empty means the form may send it; the server still
 * decides (UNI-14 SPECS §1.8 mục 30).
 */
export function checkPasswordPolicy(password: string): PasswordRule[] {
  const length = Array.from(password).length
  const failed: Record<PasswordRule, boolean> = {
    minLength: length < PASSWORD_MIN_LENGTH,
    maxLength: length > PASSWORD_MAX_LENGTH,
    maxBytes: new TextEncoder().encode(password).length > PASSWORD_MAX_BYTES,
    upper: !/\p{Lu}/u.test(password),
    lower: !/\p{Ll}/u.test(password),
    digit: !/\p{Nd}/u.test(password),
    // Special = neither a letter nor a decimal digit, as `PasswordValidator.java` on the server.
    special: !/[^\p{L}\p{Nd}]/u.test(password),
  }
  return PASSWORD_RULES.filter((rule) => failed[rule])
}
