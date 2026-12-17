import type { PdfContent, PdfContentNode } from "pdfmake/build/pdfmake"
import type { Translate } from "../../../lib/i18n/i18nContext"
import type { ReportBranding } from "./reportDocs"

// The opening block of every report: legal basis, formulas and data source. Every sentence below is taken from a repository
// document; nothing here is computed (UNI-78 Q20).
//   Legal basis and the single-ride formula: docs/database/can-cu-qd-3316.md §1, §2.3, §2.5.
//   DTi formula and the largest-remainder rule: docs/database/08-revenue-clearing.md (tblPassAllocation, tblPassAllocationLine).
//   Two approval levels, maker cannot approve: docs/specs/kien/srs-08-bu-tru.md UP-CLR-06, UP-CLR-15.
//   Decree 3680 date: docs/overview/chuong-1-co-so/kien/uni-13-dang-nhap.md. Laws: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §2.1.

export type ReportKind = "statement" | "run"

interface BasisItem {
  key: string
  fallback: string
}

const LEGAL_BASIS: BasisItem[] = [
  {
    key: "report.legal1",
    fallback:
      "Quyết định số 3316/QĐ-UBND ngày 27/06/2025 của UBND thành phố Hà Nội ban hành phương án vé liên thông đa phương thức; được đính chính bởi Quyết định số 3553/QĐ-UBND ngày 30/06/2025.",
  },
  {
    key: "report.legal2",
    fallback:
      "Quyết định số 3680/QĐ-UBND ngày 16/07/2024 của UBND thành phố Hà Nội về hệ thống thu soát vé tự động liên thông.",
  },
  {
    key: "report.legal3",
    fallback: "Nghị quyết số 07/2019/NQ-HĐND ngày 10/07/2019 của HĐND thành phố Hà Nội về miễn, giảm giá vé.",
  },
  {
    key: "report.legal4",
    fallback: "Luật Giao dịch điện tử số 20/2023/QH15; Luật Kế toán số 88/2015/QH13.",
  },
]

const FORMULAS: BasisItem[] = [
  {
    key: "report.formulaFare",
    fallback:
      "Vé lượt: Giá vé = Giá mở cửa + Cự ly × Giá 1 km. Xe buýt: 3.000 đ + 450 đ/km. Đường sắt đô thị: 8.000 đ + 850 đ/km. Thanh toán điện tử không làm tròn; tiền mặt làm tròn lên hàng nghìn gần nhất. (QĐ 3316, Phụ lục I mục 3.2.1)",
  },
  {
    key: "report.formulaDti",
    fallback:
      "Vé thời gian (DTi): DTi = (a_i × Giá mở cửa + b_i × Giá 1 km) ÷ Σ(a_j × Giá mở cửa + b_j × Giá 1 km) × Giá vé, trong đó a_i là số lần lên xe và b_i là cự ly trên tuyến i, theo đơn giá của phương thức tuyến đó. Phần dư được chia theo quy tắc phần dư lớn nhất để tổng các dòng bằng giá vé. (QĐ 3316, Phụ lục I mục 3.4)",
  },
]

const APPROVAL_RULE: BasisItem = {
  key: "report.ruleApproval",
  fallback:
    "Kỳ đối soát phải qua hai cấp duyệt: cấp 1 Trung tâm Quản lý và Điều hành giao thông công cộng; cấp 2 Sở Giao thông Vận tải (kỳ có trợ giá cần thêm Sở Tài chính). Người duyệt phải khác nhau và khác người lập kỳ. (Đặc tả UP-CLR-06, UP-CLR-15)",
}

const SOURCE: BasisItem = {
  key: "report.sourceData",
  fallback:
    "Nguồn số liệu: số lượt lên xe và cự ly ghi nhận tại cửa thu soát vé tự động (AFC); số tiền do hệ thống UniPass tính trong kỳ đối soát. Báo cáo chỉ trình bày số liệu hệ thống trả về, không tính lại.",
}

function list(items: BasisItem[], t: Translate, color: string): PdfContentNode {
  return {
    stack: items.map((item, index) => ({
      text: `${index + 1}. ${t(item.key, { fallback: item.fallback })}`,
      fontSize: 8,
      color,
      margin: [0, 0, 0, 2],
    })),
  }
}

/** Legal basis, formulas and data source printed under the title (UNI-78 Q20). The run kind adds the approval rule. */
export function basisSection(kind: ReportKind, t: Translate, branding: ReportBranding): PdfContent[] {
  const formulas = kind === "run" ? [...FORMULAS, APPROVAL_RULE] : FORMULAS
  return [
    { text: t("report.legalBasis", { fallback: "Căn cứ pháp lý" }), style: "section" },
    list(LEGAL_BASIS, t, branding.muted),
    { text: t("report.formulas", { fallback: "Công thức áp dụng" }), style: "section" },
    list(formulas, t, branding.muted),
    { text: t(SOURCE.key, { fallback: SOURCE.fallback }), fontSize: 8, italics: true, margin: [0, 4, 0, 8] },
  ]
}
