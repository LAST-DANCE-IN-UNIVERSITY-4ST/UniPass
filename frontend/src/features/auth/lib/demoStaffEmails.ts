/** Local parts of the 18 seeded staff accounts, in the order of `StaffSeeder.java` (srs-01 §3.3; UNI-13 Q78). */
interface DemoStaffEntry {
  localPart: string
  role: string
  org: string
  /** When true the entry is hidden from the demo box (commented out). */
  hidden?: boolean
}

const SEED_STAFF_ENTRIES: readonly DemoStaffEntry[] = [
  { localPart: "fmc.sys-admin", role: "Quản trị hệ thống", org: "FMC", hidden: false },
  // { localPart: "fmc.org-admin", role: "Quản trị", org: "FMC", hidden: true },
  { localPart: "fmc.clearing-operator", role: "Vận hành quyết toán", org: "FMC" },
  { localPart: "fmc.clearing-approver", role: "Duyệt quyết toán", org: "FMC" },
  { localPart: "fmc.support-agent", role: "Hỗ trợ viên", org: "FMC", hidden: false },
  { localPart: "fmc.ai-trainer", role: "Người huấn luyện AI", org: "FMC" },
  { localPart: "fmc.ai-approver", role: "Người duyệt model AI", org: "FMC" },
  // { localPart: "fmc.auditor", role: "Kiểm toán viên", org: "FMC", hidden: true },
  // { localPart: "sgtvt.org-admin", role: "Quản trị", org: "Sở GTVT", hidden: true },
  { localPart: "sgtvt.regulator-approver", role: "Duyệt quyết toán", org: "Sở GTVT" },
  // { localPart: "stc.org-admin", role: "Quản trị", org: "Sở Tài chính", hidden: true },
//   { localPart: "stc.finance-viewer", role: "Kế toán sở tài chính", org: "Sở Tài chính" },
  { localPart: "stc.finance-approver", role: "Người duyệt trợ giá STC", org: "Sở Tài chính" },
  // { localPart: "transerco.org-admin", role: "Quản trị", org: "Transerco", hidden: true },
  { localPart: "transerco.operator-accountant", role: "Kế toán", org: "Transerco" },
  { localPart: "transerco.operator-staff", role: "Nhân viên", org: "Transerco" },
  // { localPart: "metro.org-admin", role: "Quản trị", org: "Metro Hà Nội", hidden: true },
  { localPart: "metro.operator-accountant", role: "Kế toán", org: "Metro Hà Nội" },
  { localPart: "metro.operator-staff", role: "Nhân viên", org: "Metro Hà Nội" },
]

export interface DemoStaffAccount {
  email: string
  role: string
  org: string
}

/** A group of demo accounts belonging to the same organisation, for the login demo box. */
export interface DemoStaffGroup {
  org: string
  accounts: DemoStaffAccount[]
}

/**
 * Seeded staff accounts for the demo box on /login, grouped by organisation; an empty domain hides the box.
 * Passwords stay in the backend `.env` and are never listed (UNI-14 SPECS §1.2 mục 10, Q17).
 *
 * Hidden entries (org-admin, auditor, finance-viewer) are commented out in the array above; sys-admin is shown again for the AI model screen (UNI-91 part 3).
 */
export function demoStaffGroups(domain: string | undefined): DemoStaffGroup[] {
  const trimmed = domain?.trim() ?? ""
  if (!trimmed) return []
  const groups: DemoStaffGroup[] = []
  for (const entry of SEED_STAFF_ENTRIES) {
    if (entry.hidden) continue
    const account: DemoStaffAccount = { email: `${entry.localPart}@${trimmed}`, role: entry.role, org: entry.org }
    const last = groups[groups.length - 1]
    if (last && last.org === entry.org) {
      last.accounts.push(account)
    } else {
      groups.push({ org: entry.org, accounts: [account] })
    }
  }
  return groups
}

/**
 * @deprecated Use `demoStaffGroups` instead. Kept for backward compatibility.
 */
export function demoStaffAccounts(domain: string | undefined): DemoStaffAccount[] {
  return demoStaffGroups(domain).flatMap((g) => g.accounts)
}

/**
 * @deprecated Use `demoStaffGroups` instead. Kept for backward compatibility.
 */
export function demoStaffEmails(domain: string | undefined): string[] {
  return demoStaffAccounts(domain).map((a) => a.email)
}
