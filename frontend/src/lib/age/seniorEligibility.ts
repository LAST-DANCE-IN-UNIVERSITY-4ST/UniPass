/** FREE_ELDERLY: from 60 years old (inclusive), not “above 60” — docs/database/03-passenger-identity-entitlement.md */

const DOB_PATTERNS: { re: RegExp; parse: (m: RegExpMatchArray) => Date | null }[] = [
  {
    re: /^(\d{2})\/(\d{2})\/(\d{4})$/,
    parse: (m) => {
      const d = Number(m[1])
      const mo = Number(m[2]) - 1
      const y = Number(m[3])
      const dt = new Date(y, mo, d)
      return dt.getFullYear() === y && dt.getMonth() === mo && dt.getDate() === d ? dt : null
    },
  },
  {
    re: /^(\d{4})-(\d{2})-(\d{2})/,
    parse: (m) => {
      const y = Number(m[1])
      const mo = Number(m[2]) - 1
      const d = Number(m[3])
      const dt = new Date(y, mo, d)
      return dt.getFullYear() === y && dt.getMonth() === mo && dt.getDate() === d ? dt : null
    },
  },
]

export function parseDateOfBirth(value: string | null | undefined): Date | null {
  const trimmed = value?.trim()
  if (!trimmed) return null
  for (const { re, parse } of DOB_PATTERNS) {
    const m = trimmed.match(re)
    if (m) {
      const dt = parse(m)
      if (dt) return dt
    }
  }
  const fallback = new Date(trimmed)
  return Number.isNaN(fallback.getTime()) ? null : fallback
}

export function ageInYears(dob: Date, at: Date = new Date()): number {
  let age = at.getFullYear() - dob.getFullYear()
  const monthDiff = at.getMonth() - dob.getMonth()
  if (monthDiff < 0 || (monthDiff === 0 && at.getDate() < dob.getDate())) {
    age -= 1
  }
  return age
}

/** True when the person has reached 60 (inclusive). */
export function isSeniorEligibleFromDob(dobInput: string | null | undefined, at: Date = new Date()): boolean {
  const dob = parseDateOfBirth(dobInput)
  if (!dob) return false
  return ageInYears(dob, at) >= 60
}