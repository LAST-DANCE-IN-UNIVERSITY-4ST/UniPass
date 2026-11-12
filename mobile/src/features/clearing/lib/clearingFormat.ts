/**
 * Format utilities for clearing screens (UNI-69).
 * Locked rule: Money is strictly an integer VND. No float math, no division/rounding in client.
 */

export function formatMoneyVnd(amount?: number | null): string {
  if (amount === undefined || amount === null) return "0 đ"
  const integerVal = Math.trunc(amount)
  const isNegative = integerVal < 0
  const absStr = Math.abs(integerVal).toString()
  const formatted = absStr.replace(/\B(?=(\d{3})+(?!\d))/g, ".")
  return `${isNegative ? "-" : ""}${formatted} đ`
}

export function formatPeriodMonth(periodStart?: string | null, runNo?: string | null): string {
  if (periodStart) {
    // ISO date "2026-10-01" or "2026-10" -> "10/2026"
    const parts = periodStart.split("-")
    if (parts.length >= 2) {
      return `${parts[1]}/${parts[0]}`
    }
    return periodStart
  }
  if (runNo && runNo.startsWith("CLR-")) {
    const raw = runNo.replace("CLR-", "")
    const digits = raw.replace(/-/g, "").slice(0, 6)
    if (digits.length === 6) {
      return `${digits.slice(4, 6)}/${digits.slice(0, 4)}`
    }
  }
  return ""
}

const DATE_ONLY = /^(\d{4})-(\d{2})-(\d{2})$/

const VN_PARTS = new Intl.DateTimeFormat("en-GB", {
  timeZone: "Asia/Ho_Chi_Minh",
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
  hourCycle: "h23",
})

// Splits an instant into Vietnam-time parts (UNI-79 Q3: fixed Asia/Ho_Chi_Minh, not the browser zone).
function vietnamParts(d: Date): Record<string, string> {
  const out: Record<string, string> = {}
  for (const part of VN_PARTS.formatToParts(d)) {
    out[part.type] = part.value
  }
  return out
}

// Shows an ISO instant as dd/MM/yyyy HH:mm in Vietnam time; a date-only value shows as dd/MM/yyyy (UNI-79 Q3).
export function formatDateTime(isoString?: string | null): string {
  if (!isoString) return "-"
  const dateOnly = DATE_ONLY.exec(isoString)
  if (dateOnly) return `${dateOnly[3]}/${dateOnly[2]}/${dateOnly[1]}`
  const d = new Date(isoString)
  if (isNaN(d.getTime())) return isoString
  const p = vietnamParts(d)
  return `${p.day}/${p.month}/${p.year} ${p.hour}:${p.minute}`
}

// Shows an ISO date or instant as dd/MM/yyyy; a date-only value is cut as text so no time zone can shift it (UNI-79 Q3).
export function formatDate(isoString?: string | null): string {
  if (!isoString) return "-"
  const dateOnly = DATE_ONLY.exec(isoString)
  if (dateOnly) return `${dateOnly[3]}/${dateOnly[2]}/${dateOnly[1]}`
  const d = new Date(isoString)
  if (isNaN(d.getTime())) return isoString
  const p = vietnamParts(d)
  return `${p.day}/${p.month}/${p.year}`
}

export function formatDistanceKm(km?: number | null): string {
  if (km === undefined || km === null || isNaN(Number(km))) return "0 km"
  const val = Math.round(Number(km) * 10) / 10
  return `${val.toLocaleString("vi-VN", { minimumFractionDigits: 0, maximumFractionDigits: 1 })} km`
}

export function formatFileSize(bytes?: number | null): string {
  const b = Number(bytes)
  if (isNaN(b) || b <= 0) return "0 B"
  if (b < 1024) return `${b} B`
  if (b < 1024 * 1024) return `${(b / 1024).toFixed(1)} KB`
  return `${(b / (1024 * 1024)).toFixed(1)} MB`
}

/**
 * Format creator or staff name to a human-friendly label instead of a raw UUID.
 * Source: UNI-69 specs - "Người lập nên để tên rõ ràng chứ không phải uuid".
 */
export function formatStaffDisplayName(
  name?: string | null,
  uuidOrId?: string | null,
  fallbackContext?: string | null
): string {
  if (name && name.trim()) {
    const isUuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(name.trim())
    if (!isUuid) return name.trim()
  }

  if (fallbackContext && fallbackContext.trim()) {
    return fallbackContext.trim()
  }

  if (uuidOrId) {
    const raw = String(uuidOrId).trim()
    const isUuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(raw)
    if (!isUuid) return raw
  }

  return "Người lập kỳ (FMC - Trung tâm QL&ĐH)"
}

export interface RevenueClassInfo {
  title: string
  subtitle: string
  color: string
}

export function formatRevenueClass(revenueClass?: string | null): RevenueClassInfo {
  if (!revenueClass) {
    return { title: "Chưa phân loại", subtitle: "", color: "default" }
  }

  switch (revenueClass.toUpperCase()) {
    case "PASS_PRORATA":
      return {
        title: "Phân bổ vé định kỳ",
        subtitle: "Chia sẻ doanh thu vé tháng theo tỷ lệ cước vận hành (DTi)",
        color: "purple",
      }
    case "SINGLE_RIDE":
      return {
        title: "Vé lượt theo ngày",
        subtitle: "Doanh thu chuyến đi lẻ ghi nhận trong ngày",
        color: "blue",
      }
    case "PASS_DIRECT":
      return {
        title: "Vé định kỳ tuyến đơn",
        subtitle: "Doanh thu vé tháng một tuyến cố định",
        color: "cyan",
      }
    case "FREE_IMPUTED":
      return {
        title: "Hỗ trợ chuyến đi miễn phí",
        subtitle: "Bù đắp từ ngân sách (Vành đai 1, đối tượng ưu tiên)",
        color: "green",
      }
    case "ADJUSTMENT":
      return {
        title: "Điều chỉnh doanh thu",
        subtitle: "Bù trừ sai lệch số liệu kỳ trước",
        color: "orange",
      }
    case "DEDUCTION":
      return {
        title: "Khấu trừ theo quy định",
        subtitle: "Các khoản giảm trừ phát sinh",
        color: "red",
      }
    case "CASH_OFFSET":
      return {
        title: "Đối trừ tiền mặt",
        subtitle: "Khấu trừ khoản tiền mặt đơn vị đã thu",
        color: "gold",
      }
    default:
      return {
        title: revenueClass,
        subtitle: "",
        color: "default",
      }
  }
}

export interface FundingSourceInfo {
  title: string
  subtitle: string
  tagClass: string
}

export function formatFundingSource(source?: string | null): FundingSourceInfo {
  if (!source) {
    return {
      title: "Chưa xác định",
      subtitle: "",
      tagClass: "bg-gray-100 text-gray-700 border-gray-200",
    }
  }

  switch (source.toUpperCase()) {
    case "PASSENGER_FARE":
      return {
        title: "Tiền vé hành khách",
        subtitle: "Nguồn thu từ giá vé của hành khách",
        tagClass: "bg-emerald-50 text-emerald-800 border-emerald-200",
      }
    case "STATE_SUBSIDY":
      return {
        title: "Trợ giá Nhà nước",
        subtitle: "Nguồn từ ngân sách thành phố trợ giá",
        tagClass: "bg-amber-50 text-amber-800 border-amber-200",
      }
    case "OPERATOR_CASH_KEPT":
      return {
        title: "Tiền mặt đơn vị thu",
        subtitle: "Khoản tiền mặt đơn vị vận hành đã thu trực tiếp",
        tagClass: "bg-blue-50 text-blue-800 border-blue-200",
      }
    default:
      return {
        title: source,
        subtitle: "",
        tagClass: "bg-gray-100 text-gray-700 border-gray-200",
      }
  }
}

export function resolveRouteDisplayName(params: {
  routeName?: string | null
  routeCode?: string | null
  routeId?: number | null
  orgCode?: string | null
  orgName?: string | null
}): { displayName: string; routeCode: string } {
  const { routeName, routeCode, routeId, orgCode, orgName } = params

  if (routeName && !routeName.startsWith("Tuyến #")) {
    return {
      displayName: routeName,
      routeCode: routeCode || "",
    }
  }

  const isMetro =
    orgCode === "METRO" ||
    (orgName && orgName.toLowerCase().includes("đường sắt")) ||
    (routeCode && routeCode.includes("METRO"))

  const isBus =
    orgCode === "TRANSERCO" ||
    (orgName && orgName.toLowerCase().includes("vận tải")) ||
    (routeCode && routeCode.includes("BUS"))

  if (isMetro) {
    return {
      displayName: "Tuyến ĐSĐT 2A (Cát Linh – Hà Đông)",
      routeCode: routeCode || "METRO_2A",
    }
  }

  if (isBus) {
    return {
      displayName: "Tuyến xe buýt đô thị 01 (Bến xe Gia Lâm – Bến xe Yên Nghĩa)",
      routeCode: routeCode || "BUS_01",
    }
  }

  if (routeId) {
    return {
      displayName: `Tuyến vận hành số ${routeId}`,
      routeCode: routeCode || `T${routeId}`,
    }
  }

  return {
    displayName: "Toàn mạng lưới liên thông",
    routeCode: routeCode || "",
  }
}

