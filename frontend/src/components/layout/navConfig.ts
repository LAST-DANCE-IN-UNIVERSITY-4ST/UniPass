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
  QrcodeOutlined,
  WalletOutlined,
  HistoryOutlined,
  UserOutlined,
  BulbOutlined,
  SafetyCertificateOutlined,
} from "@ant-design/icons"
import type { UserType } from "../../types/auth"

export interface NavItem {
  key: string
  href: string
  labelKey: string
  fallbackLabel: string
  icon: ComponentType<{ className?: string }>
}

export const STAFF_NAV_ITEMS: readonly NavItem[] = [
  {
    key: "dashboard",
    href: "/dashboard",
    labelKey: "nav.dashboard",
    fallbackLabel: "Tổng quan",
    icon: DashboardOutlined,
  },
  {
    key: "settlement",
    href: "/settlement",
    labelKey: "nav.settlement",
    fallbackLabel: "Chốt kỳ bù trừ",
    icon: CalculatorOutlined,
  },
  {
    key: "statements",
    href: "/statements",
    labelKey: "nav.statements",
    fallbackLabel: "Sao kê đơn vị",
    icon: FileTextOutlined,
  },
  {
    key: "approvals",
    href: "/approvals",
    labelKey: "nav.approvals",
    fallbackLabel: "Duyệt bù trừ",
    icon: CheckCircleOutlined,
  },
  {
    key: "staff",
    href: "/staff",
    labelKey: "nav.staff",
    fallbackLabel: "Quản lý nhân viên",
    icon: TeamOutlined,
  },
  {
    key: "gate",
    href: "/gate",
    labelKey: "nav.gate",
    fallbackLabel: "Cổng soát vé",
    icon: ScanOutlined,
  },
  {
    key: "fraud-alerts",
    href: "/fraud-alerts",
    labelKey: "nav.fraudAlerts",
    fallbackLabel: "Cảnh báo gian lận",
    icon: AlertOutlined,
  },
  {
    key: "entitlement-review",
    href: "/entitlements/review",
    labelKey: "nav.entitlementReview",
    fallbackLabel: "Duyệt miễn giảm",
    icon: SafetyCertificateOutlined,
  },
]

export const PASSENGER_NAV_ITEMS: readonly NavItem[] = [
  {
    key: "tickets",
    href: "/tickets",
    labelKey: "nav.tickets",
    fallbackLabel: "Vé của tôi",
    icon: ScheduleOutlined,
  },
  {
    key: "card",
    href: "/card",
    labelKey: "nav.myCard",
    fallbackLabel: "Thẻ của tôi & QR",
    icon: QrcodeOutlined,
  },
  {
    key: "wallet",
    href: "/wallet",
    labelKey: "nav.wallet",
    fallbackLabel: "Ví điện tử",
    icon: WalletOutlined,
  },
  {
    key: "history",
    href: "/history",
    labelKey: "nav.history",
    fallbackLabel: "Lịch sử chuyến đi",
    icon: HistoryOutlined,
  },
  {
    key: "recommendations",
    href: "/recommendations",
    labelKey: "nav.recommendations",
    fallbackLabel: "Gợi ý vé",
    icon: BulbOutlined,
  },
  {
    key: "profile",
    href: "/profile",
    labelKey: "nav.profile",
    fallbackLabel: "Hồ sơ cá nhân",
    icon: UserOutlined,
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
