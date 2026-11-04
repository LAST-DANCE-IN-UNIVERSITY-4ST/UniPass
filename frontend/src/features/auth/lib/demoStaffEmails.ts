/** Local parts of the 16 seeded staff accounts, in the order of `StaffSeeder.java` (srs-01 §3.3; UNI-13 Q78). */
const SEED_STAFF_LOCAL_PARTS: readonly string[] = [
  "fmc.sys-admin",
  "fmc.org-admin",
  "fmc.clearing-operator",
  "fmc.clearing-approver",
  "fmc.support-agent",
  "fmc.auditor",
  "sgtvt.org-admin",
  "sgtvt.regulator-approver",
  "stc.org-admin",
  "stc.finance-viewer",
  "transerco.org-admin",
  "transerco.operator-accountant",
  "transerco.operator-staff",
  "metro.org-admin",
  "metro.operator-accountant",
  "metro.operator-staff",
]

/**
 * Seeded staff emails for the demo box on /login; an empty domain hides the box. Passwords stay in the
 * backend `.env` and are never listed (UNI-14 SPECS §1.2 mục 10, Q17).
 */
export function demoStaffEmails(domain: string | undefined): string[] {
  const trimmed = domain?.trim() ?? ""
  if (!trimmed) return []
  return SEED_STAFF_LOCAL_PARTS.map((localPart) => `${localPart}@${trimmed}`)
}
