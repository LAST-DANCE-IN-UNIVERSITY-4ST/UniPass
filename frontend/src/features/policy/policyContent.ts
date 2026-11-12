export type PolicyTabKey = "system" | "fares" | "concessions" | "rules"

/** One block of a tab: a title, its sentences and the documents they come from (all i18n keys). */
export interface PolicyGroup {
  key: string
  titleKey: string
  itemKeys: readonly string[]
  sourceKey: string
  /** Shows the worked fare examples of UNI-49 SPECS B3 under the sentences. */
  showFareExamples?: boolean
}

/**
 * Public pages from docs/database/can-cu-qd-3316.md §1 "Nơi đọc". A source line is linked when it names the document
 * by its number or date, so the same rule works in both languages. Other documents have no URL recorded yet.
 */
const SOURCE_PAGES: readonly { match: RegExp; href: string }[] = [
  {
    match: /3316/,
    href: "https://vanban.hanoi.gov.vn/van-ban/ve-viec-ban-hanh-phuong-an-ve-lien-thong-da-phuong-thuc-cho-he-thong-van-tai-hanh-khach-cong-con-220707",
  },
  {
    match: /3553/,
    href: "https://ttpvhcc.hanoi.gov.vn/van-ban-chi-dao-dieu-hanh/ve-viec-dinh-chinh-noi-dung-tai-quyet-dinh-so-3316-qd-ubnd-ngay-27-6-2025-cua-ubnd-thanh-pho-ha--221406",
  },
  {
    match: /28\/08\/2026/,
    href: "https://soxaydung.hanoi.gov.vn/quan-ly-giao-thong-van-tai/thuc-hien-lien-thong-he-thong-ve-dien-tu-da-phuong-thuc-giao-thong-cong-cong-thanh-pho-ha-noi-2661260828171045134.htm",
  },
  {
    match: /07\/2019/,
    href: "https://thuvienphapluat.vn/van-ban/Giao-thong-Van-tai/Nghi-quyet-07-2019-NQ-HDND-ve-he-thong-van-tai-hanh-khach-cong-cong-khoi-luong-lon-Ha-Noi-419322.aspx",
  },
  {
    match: /5290/,
    href: "https://thuvienphapluat.vn/van-ban/Giao-thong-Van-tai/Quyet-dinh-5290-QD-UBND-2024-gia-ve-van-chuyen-hanh-khach-cong-cong-bang-xe-buyt-co-tro-gia-Ha-Noi-627126.aspx",
  },
  {
    match: /3680/,
    href: "https://luatvietnam.vn/giao-thong/quyet-dinh-3680-qd-ubnd-ha-noi-2024-quy-dinh-quan-ly-tieu-chuan-ky-thuat-he-thong-afc-360669-d2.html",
  },
  {
    match: /quy trình vé điện tử|ticket procedure/i,
    href: "https://transerco.com.vn/vi/tin-buyt/trien-khai-ve-dien-tu-lien-thong-doi-voi-toan-bo-he-thong-vthkcc-bang-xe-buyt-co-tro-gia-tu-ngay-2562026.html",
  },
  // Portals named in the legal group; the table of can-cu-qd-3316.md §1 gives vanban.hanoi.gov.vn as "Cổng thông tin UBND Hà Nội".
  { match: /Cổng thông tin|portal/, href: "https://vanban.hanoi.gov.vn" },
  { match: /Sở Giao thông Vận tải|Department of Transport/, href: "https://soxaydung.hanoi.gov.vn" },
]

/** Splits a group's source text into one line per document ("; " separates them). */
export function splitSourceLines(source: string): string[] {
  return source.split(/;\s*/).filter((line) => line.length > 0)
}

/** The public page of the document a source line names, or undefined when none is recorded. */
export function sourceHref(line: string): string | undefined {
  return SOURCE_PAGES.find((page) => page.match.test(line))?.href
}

export interface PolicyTab {
  key: PolicyTabKey
  labelKey: string
  groups: readonly PolicyGroup[]
}

/** Builds a group whose keys live under `policy.groups.<key>` in both dictionaries. */
function group(key: string, itemNames: readonly string[], showFareExamples = false): PolicyGroup {
  const base = `policy.groups.${key}`
  return {
    key,
    titleKey: `${base}.title`,
    itemKeys: itemNames.map((name) => `${base}.items.${name}`),
    sourceKey: `${base}.source`,
    showFareExamples,
  }
}

/** Rows of the worked fare example table, figures quoted from QĐ 3316 (UNI-49 SPECS B3, Q8). */
export const FARE_EXAMPLE_KEYS: readonly string[] = ["metro1to2", "metro1to12", "busElectronic1km", "busCash1km"]

/** True when a string (for example a URL hash) names one of the four tabs. */
export function isPolicyTabKey(value: string): value is PolicyTabKey {
  return POLICY_TABS.some((tab) => tab.key === value)
}

/** The four tabs of /policy and their content, in display order (UNI-49 SPECS §1.1 A–E, Q4, Q6, Q10). */
export const POLICY_TABS: readonly PolicyTab[] = [
  {
    key: "system",
    labelKey: "policy.tabs.system",
    groups: [
      group("network", ["modes", "coverage"]),
      group("card", ["oneAccount", "oneCard", "qrRefresh", "tapInOut"]),
      group("revenue", ["split"]),
    ],
  },
  {
    key: "fares",
    labelKey: "policy.tabs.fares",
    groups: [
      group("singleRide", ["payPerRide", "formula", "electronic", "cash"], true),
      group("busHold", ["hold", "release", "missedTapOut"]),
      group("passes", ["prices", "validity", "tap", "insurance"]),
    ],
  },
  {
    key: "concessions",
    labelKey: "policy.tabs.concessions",
    groups: [
      group("free", ["groups"]),
      group("priority", ["groups", "apply"]),
      group("ringOne", ["waiver"]),
    ],
  },
  {
    key: "rules",
    labelKey: "policy.tabs.rules",
    groups: [
      group("legal", ["qd3316", "nq07", "qd3680", "notice"]),
      group("account", ["password", "lockout", "session"]),
    ],
  },
]
