import type { Translate } from "../../../lib/i18n/i18nContext"

/** Vietnamese labels for `tblRole.RoleCode`. */
const ROLE_LABEL: Record<string, { key: string; fallback: string }> = {
  SYS_ADMIN: { key: "profile.roleSysAdmin", fallback: "Quản trị hệ thống" },
  PASSENGER: { key: "profile.rolePassenger", fallback: "Hành khách" },
  OPERATOR_STAFF: { key: "profile.roleOperatorStaff", fallback: "Nhân viên quầy / ga" },
  OPERATOR_MANAGER: { key: "profile.roleOperatorManager", fallback: "Quản lý vận hành" },
  OPERATOR_ACCOUNTANT: { key: "profile.roleOperatorAccountant", fallback: "Kế toán nhà vận hành" },
  CLEARING_OPERATOR: { key: "profile.roleClearingOperator", fallback: "Trung tâm điều hành — lập bù trừ" },
  CLEARING_APPROVER: { key: "profile.roleClearingApprover", fallback: "Trung tâm điều hành — duyệt bước 1" },
  REGULATOR_APPROVER: { key: "profile.roleRegulatorApprover", fallback: "Sở Xây dựng — duyệt bước 2" },
  FINANCE_VIEWER: { key: "profile.roleFinanceViewer", fallback: "Sở Tài chính" },
  SUPPORT_AGENT: { key: "profile.roleSupportAgent", fallback: "Chăm sóc khách hàng" },
  AUDITOR: { key: "profile.roleAuditor", fallback: "Kiểm toán" },
}

/** `tblPermission.PermissionCode` from `V17__iam_seed.sql`, `V23__security_share_open_ride.sql`, `V25__gate_tap_permission.sql`. */
const PERMISSION_LABEL: Record<string, { key: string; fallback: string }> = {
  "TICKET:PURCHASE": { key: "profile.permTicketPurchase", fallback: "Mua vé" },
  "TICKET:SELL_COUNTER": { key: "profile.permTicketSellCounter", fallback: "Bán vé tại quầy" },
  "WALLET:TOPUP": { key: "profile.permWalletTopup", fallback: "Nạp tiền vào ví" },
  "RIDE:READ_OWN": { key: "profile.permRideReadOwn", fallback: "Xem chuyến đi của mình" },
  "RIDE:READ": { key: "profile.permRideRead", fallback: "Xem chuyến đi và thống kê theo phân quyền" },
  "ENTITLEMENT:REVIEW": { key: "profile.permEntitlementReview", fallback: "Duyệt hồ sơ miễn giảm" },
  "IDENTITY:REVIEW": { key: "profile.permIdentityReview", fallback: "Duyệt xác thực danh tính" },
  "SETTLEMENT:RUN": { key: "profile.permSettlementRun", fallback: "Lập kỳ bù trừ" },
  "SETTLEMENT:READ": { key: "profile.permSettlementRead", fallback: "Xem bù trừ" },
  "STATEMENT:CONFIRM": { key: "profile.permStatementConfirm", fallback: "Xác nhận sao kê" },
  "SETTLEMENT:APPROVE": { key: "profile.permSettlementApprove", fallback: "Duyệt bù trừ" },
  "SETTLEMENT:VOID": { key: "profile.permSettlementVoid", fallback: "Hủy kỳ bù trừ" },
  "FAREPOLICY:MANAGE": { key: "profile.permFarepolicyManage", fallback: "Quản lý chính sách giá vé" },
  "DISPUTE:RESOLVE": { key: "profile.permDisputeResolve", fallback: "Xử lý khiếu nại" },
  "AUDIT:READ": { key: "profile.permAuditRead", fallback: "Xem nhật ký kiểm toán" },
  "STAFF:READ": { key: "profile.permStaffRead", fallback: "Xem danh sách nhân viên" },
  "STAFF:CREATE": { key: "profile.permStaffCreate", fallback: "Tạo tài khoản nhân viên" },
  "STAFF:UPDATE": { key: "profile.permStaffUpdate", fallback: "Cập nhật tài khoản nhân viên" },
  "USER_ROLE:ASSIGN": { key: "profile.permUserRoleAssign", fallback: "Gán vai trò người dùng" },
  "GATE:TAP": { key: "profile.permGateTap", fallback: "Quẹt thẻ tại cổng soát vé" },
  "FRAUD:VIEW": { key: "profile.permFraudView", fallback: "Xem cảnh báo gian lận" },
}

/** The friendly name of a role code, falling back to the raw code for one the dictionary does not list. */
export function roleLabel(t: Translate, roleCode: string): string {
  const label = ROLE_LABEL[roleCode]
  return label ? t(label.key, { fallback: label.fallback }) : roleCode
}

/** The friendly name of a permission code, falling back to the raw code for one the dictionary does not list. */
export function permissionLabel(t: Translate, permissionCode: string): string {
  const label = PERMISSION_LABEL[permissionCode]
  return label ? t(label.key, { fallback: label.fallback }) : permissionCode
}
