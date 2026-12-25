import type { Translate } from "../../../lib/i18n/i18nContext"

// The login names in StaffSeeder.java follow <organization>.<role>@<domain>.
const ROLE_LABELS = {
  "sys-admin": "Quản trị hệ thống",
  "clearing-operator": "Vận hành quyết toán",
  "clearing-approver": "Duyệt quyết toán",
  "support-agent": "Hỗ trợ viên",
  auditor: "Kiểm toán viên",
  "ai-trainer": "Người huấn luyện AI",
  "ai-approver": "Người duyệt model AI",
  "regulator-approver": "Duyệt quyết toán",
  "finance-viewer": "Xem trợ giá",
  "finance-approver": "Người duyệt trợ giá STC",
  "operator-accountant": "Kế toán",
  "operator-staff": "Nhân viên",
  "operator-manager": "Quản lý vận hành",
}

const OPERATOR_ROLES = ["operator-accountant", "operator-staff", "operator-manager"] as const
const SEED_STAFF_GROUPS = [
  {
    org: "FMC",
    prefix: "fmc",
    roles: ["sys-admin", "clearing-operator", "clearing-approver", "support-agent", "auditor", "ai-trainer", "ai-approver"],
  },
  { org: "Sở GTVT", prefix: "sgtvt", roles: ["regulator-approver"] },
  { org: "Sở Tài chính", prefix: "stc", roles: ["finance-viewer", "finance-approver"] },
  { org: "Transerco", prefix: "transerco", roles: OPERATOR_ROLES },
  { org: "Metro Hà Nội", prefix: "metro", roles: OPERATOR_ROLES },
] as const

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

/** An empty domain hides the demo accounts on /login. */
export function demoStaffGroups(domain: string | undefined, t?: Translate): DemoStaffGroup[] {
  const trimmed = domain?.trim() ?? ""
  if (!trimmed) return []
  return SEED_STAFF_GROUPS.map(({ org, prefix, roles }) => ({
    org,
    accounts: roles.map((role) => ({
      email: `${prefix}.${role}@${trimmed}`,
      role: t?.(`auth.login.demoStaff.${role}`, { fallback: ROLE_LABELS[role] }) ?? ROLE_LABELS[role],
      org,
    })),
  }))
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
