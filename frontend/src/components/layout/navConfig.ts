import type { ComponentType } from "react"
import {
  DashboardOutlined,
  CalculatorOutlined,
  FileTextOutlined,
  CheckCircleOutlined,
  TeamOutlined,
  ScanOutlined,
  AlertOutlined,
  ScheduleOutlined,
  HomeOutlined,
  HistoryOutlined,
  NodeIndexOutlined,
  WalletOutlined,
  UserOutlined,
  SafetyCertificateOutlined,
  RobotOutlined,
} from "@ant-design/icons"
import type { CurrentUser, UserType } from "../../types/auth"

export interface NavItem {
  key: string
  href: string
  labelKey: string
  fallbackLabel: string
  icon: ComponentType<{ className?: string }>
  /** Permission required to view/access the route */
  permission?: string
  /** Allowed roles (matched against CurrentUser.roles) */
  roles?: readonly string[]
  /**
   * Roles whose holders still reach the route but do not see it in the sidebar. A user whose matching roles are all listed here gets
   * no menu entry (UNI-99-ui SPECS §1D); a user who also holds another matching role keeps it.
   */
  menuExcludedRoles?: readonly string[]
  /** A user holding any of these roles never sees the item, whatever else they hold (UNI-97: AI accounts see only their own pages) */
  excludeRoles?: readonly string[]
  /** Hide the route for this role alone, while retaining access granted by a second role. */
  excludeSoleRole?: string
  /** When true, omit from the sidebar and block direct URL access */
  hidden?: boolean
}

/** The two AI accounts (UNI-97 Q39 a): they work on the model screen and need no card or revenue overview. */
export const AI_ONLY_ROLES: readonly string[] = ["AI_TRAINER", "AI_APPROVER"]

export const STAFF_NAV_ITEMS: readonly NavItem[] = [
  {
    key: "dashboard",
    href: "/dashboard",
    labelKey: "nav.dashboard",
    fallbackLabel: "Tổng quan",
    icon: DashboardOutlined,
    excludeRoles: AI_ONLY_ROLES,
    excludeSoleRole: "OPERATOR_STAFF",
  },
  {
    key: "settlement",
    href: "/settlement",
    labelKey: "nav.settlement",
    fallbackLabel: "Chốt kỳ bù trừ",
    icon: CalculatorOutlined,
    permission: "SETTLEMENT:RUN",
    roles: ["CLEARING_OPERATOR"],
  },
  {
    key: "statements",
    href: "/statements",
    labelKey: "nav.statements",
    fallbackLabel: "Sao kê đơn vị",
    icon: FileTextOutlined,
    permission: "SETTLEMENT:READ",
    roles: [
      "OPERATOR_ACCOUNTANT",
      "CLEARING_OPERATOR",
      "CLEARING_APPROVER",
      "REGULATOR_APPROVER",
      "FINANCE_APPROVER",
      "FINANCE_VIEWER",
      "AUDITOR",
    ],
    // The three approvers open a statement from the approval screens, not from the menu (UNI-99-ui SPECS §1D)
    menuExcludedRoles: ["CLEARING_APPROVER", "REGULATOR_APPROVER", "FINANCE_APPROVER"],
  },
  {
    key: "approvals",
    href: "/approvals",
    labelKey: "nav.approvals",
    fallbackLabel: "Duyệt bù trừ",
    icon: CheckCircleOutlined,
    permission: "SETTLEMENT:APPROVE",
    roles: ["CLEARING_APPROVER", "REGULATOR_APPROVER", "FINANCE_APPROVER"],
  },
  {
    key: "staff",
    href: "/staff",
    labelKey: "nav.staff",
    fallbackLabel: "Quản lý nhân viên",
    icon: TeamOutlined,
    permission: "STAFF:READ",
    roles: ["SYS_ADMIN", "ORG_ADMIN"],
    menuExcludedRoles: ["SYS_ADMIN"],
  },
  {
    key: "ai-models",
    href: "/ai-models",
    labelKey: "nav.aiModels",
    fallbackLabel: "Mô hình AI",
    icon: RobotOutlined,
    permission: "AI:READ",
    roles: ["SYS_ADMIN", "AI_TRAINER", "AI_APPROVER"],
  },
  {
    key: "gate",
    href: "/gate",
    labelKey: "nav.gate",
    fallbackLabel: "Cổng soát vé",
    icon: ScanOutlined,
    permission: "GATE:TAP",
    roles: ["OPERATOR_STAFF"],
    // Older sessions may still include the manager's previous GATE:TAP grant.
    excludeSoleRole: "OPERATOR_MANAGER",
  },
  {
    key: "fraud-alerts",
    href: "/fraud-alerts",
    labelKey: "nav.fraudAlerts",
    fallbackLabel: "Cảnh báo gian lận",
    icon: AlertOutlined,
    permission: "FRAUD:VIEW",
    roles: ["CLEARING_APPROVER", "REGULATOR_APPROVER", "SUPPORT_AGENT", "AUDITOR"],
    hidden: true,
  },
  {
    key: "fraud-review",
    href: "/fraud-alerts",
    labelKey: "nav.fraudAlerts",
    fallbackLabel: "Cảnh báo gian lận",
    icon: AlertOutlined,
    permission: "AI:FRAUD_REVIEW",
    roles: ["OPERATOR_STAFF", "OPERATOR_MANAGER"],
  },
  {
    key: "entitlement-review",
    href: "/entitlements/review",
    labelKey: "nav.entitlementReview",
    fallbackLabel: "Duyệt miễn giảm",
    icon: SafetyCertificateOutlined,
    permission: "ENTITLEMENT:REVIEW",
    roles: ["SUPPORT_AGENT"],
  },
]

/** Passenger menu (UNI-80 Q2): home, tickets, wallet, trips, profile. One icon per feature (Q14). */
export const PASSENGER_NAV_ITEMS: readonly NavItem[] = [
  {
    key: "home",
    href: "/home",
    labelKey: "nav.home",
    fallbackLabel: "Trang chủ",
    icon: HomeOutlined,
  },
  {
    key: "directions",
    href: "/journey",
    labelKey: "nav.directions",
    fallbackLabel: "Tìm đường",
    icon: NodeIndexOutlined,
  },
  {
    key: "tickets",
    href: "/tickets",
    labelKey: "nav.tickets",
    fallbackLabel: "Vé của tôi",
    icon: ScheduleOutlined,
  },
  {
    key: "wallet",
    href: "/wallet",
    labelKey: "nav.wallet",
    fallbackLabel: "Nạp tiền vé",
    icon: WalletOutlined,
  },
  {
    key: "trips",
    href: "/trips",
    labelKey: "nav.trips",
    fallbackLabel: "Lịch sử chuyến đi",
    icon: HistoryOutlined,
  },
  {
    key: "profile",
    href: "/profile",
    labelKey: "nav.profile",
    fallbackLabel: "Hồ sơ cá nhân",
    icon: UserOutlined,
  },
  {
    key: "verify-identity",
    href: "/verify-identity",
    labelKey: "nav.verifyIdentity",
    fallbackLabel: "Xác thực căn cước",
    icon: SafetyCertificateOutlined,
    hidden: true,
  },
]

export function getNavItemsForUserType(userType: UserType): readonly NavItem[] {
  return userType === "STAFF" ? STAFF_NAV_ITEMS : PASSENGER_NAV_ITEMS
}

/** Check if pathname is allowed for this user type (Q2, UNI-44 SPECS §1.5). */
export function isAllowedRoute(pathname: string, userType: UserType): boolean {
  // Shared account routes accessible by both Staff and Passenger
  if (
    pathname === "/profile" ||
    pathname.startsWith("/profile/") ||
    pathname === "/change-password" ||
    pathname.startsWith("/change-password/")
  ) {
    return true
  }

  // The inbox is for every account; the channel settings exist for passengers only (UNI-81 Q10, Q16).
  if (pathname === "/notifications/settings" || pathname.startsWith("/notifications/settings/")) {
    return userType === "PASSENGER"
  }
  if (pathname === "/notifications" || pathname.startsWith("/notifications/")) {
    return true
  }

  if (userType === "STAFF") {
    // Staff should not access passenger-exclusive destinations
    const isPassengerOnly = PASSENGER_NAV_ITEMS.some(
      (item) => item.href !== "/profile" && (pathname === item.href || pathname.startsWith(item.href + "/"))
    )
    return !isPassengerOnly
  }
  // Passenger should not access staff destinations
  const isStaffOnly = STAFF_NAV_ITEMS.some(
    (item) => pathname === item.href || pathname.startsWith(item.href + "/")
  )
  return !isStaffOnly
}

export type NavUser = Pick<CurrentUser, "userType"> &
  Partial<Pick<CurrentUser, "permissions" | "roles">>

export function holds(user: NavUser, item: NavItem): boolean {
  if (item.excludeSoleRole && user.roles?.length === 1 && user.roles[0] === item.excludeSoleRole) {
    return false
  }
  if (item.excludeRoles && user.roles && item.excludeRoles.some((r) => user.roles?.includes(r))) {
    return false
  }
  // If neither permission nor roles is specified, all users of this userType can see it
  if (!item.permission && (!item.roles || item.roles.length === 0)) {
    return true
  }

  // Check permission
  if (item.permission && user.permissions && user.permissions.includes(item.permission)) {
    return true
  }

  // Check roles
  if (item.roles && user.roles && item.roles.some((r) => user.roles?.includes(r))) {
    return true
  }

  return false
}

// True when every role that gives the user this item is one the item keeps out of the menu (UNI-99-ui SPECS §1D).
function isExcludedFromMenu(user: NavUser, item: NavItem): boolean {
  if (!item.menuExcludedRoles || !item.roles || !user.roles) {
    return false
  }
  const grantingRoles = item.roles.filter((role) => user.roles?.includes(role))
  return (
    grantingRoles.length > 0 &&
    grantingRoles.every((role) => item.menuExcludedRoles?.includes(role))
  )
}

/** Menu items of the user type that the user's role and permissions reach and the menu shows. */
export function getNavItemsForUser(user: NavUser): readonly NavItem[] {
  return getNavItemsForUserType(user.userType).filter(
    (item) => !item.hidden && holds(user, item) && !isExcludedFromMenu(user, item)
  )
}

/** The `userType` rule of `isAllowedRoute`, then the permission and role of the page the path belongs to. */
export function canAccessRoute(pathname: string, user: NavUser): boolean {
  if (pathname.startsWith("/print/")) {
    return (
      user.userType === "STAFF" &&
      holds(user, {
        key: "print",
        href: "/print",
        labelKey: "nav.print",
        fallbackLabel: "In",
        icon: DashboardOutlined,
        permission: "SETTLEMENT:READ",
        roles: [
          "CLEARING_OPERATOR",
          "CLEARING_APPROVER",
          "REGULATOR_APPROVER",
          "FINANCE_APPROVER",
          "OPERATOR_ACCOUNTANT",
          "FINANCE_VIEWER",
          "AUDITOR",
        ],
      })
    )
  }

  if (!isAllowedRoute(pathname, user.userType)) {
    return false
  }

  if (user.userType === "STAFF") {
    // Several items may share one href (UNI-97: the hidden FRAUD:VIEW entry and the operator review entry on /fraud-alerts);
    // the route opens when a visible one is held.
    const pages = STAFF_NAV_ITEMS.filter(
      (item) => pathname === item.href || pathname.startsWith(item.href + "/")
    )
    if (pages.length === 0) {
      return true
    }
    return pages.some((page) => !page.hidden && holds(user, page))
  }

  return true
}
