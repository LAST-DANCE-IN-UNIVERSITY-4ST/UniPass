/**
 * Gợi ý ngành phổ biến cho PRIORITY_STUDENT (autocomplete).
 * Chỉ là danh sách gợi ý — vẫn cho nhập tay / OCR điền giá trị ngoài danh sách.
 */
export const VN_MAJORS: readonly string[] = [
  "Công nghệ thông tin",
  "Khoa học máy tính",
  "Kỹ thuật phần mềm",
  "Hệ thống thông tin",
  "An toàn thông tin",
  "Trí tuệ nhân tạo",
  "Kỹ thuật điện",
  "Kỹ thuật điện tử - viễn thông",
  "Kỹ thuật cơ khí",
  "Kỹ thuật ô tô",
  "Kỹ thuật xây dựng",
  "Kiến trúc",
  "Quy hoạch vùng và đô thị",
  "Kỹ thuật giao thông",
  "Logistics và quản lý chuỗi cung ứng",
  "Kinh tế",
  "Kinh tế phát triển",
  "Tài chính - Ngân hàng",
  "Kế toán",
  "Kiểm toán",
  "Quản trị kinh doanh",
  "Marketing",
  "Thương mại điện tử",
  "Quản trị nhân lực",
  "Luật",
  "Luật kinh tế",
  "Ngôn ngữ Anh",
  "Ngôn ngữ Trung Quốc",
  "Ngôn ngữ Nhật",
  "Quan hệ quốc tế",
  "Báo chí",
  "Truyền thông đa phương tiện",
  "Tâm lý học",
  "Xã hội học",
  "Công tác xã hội",
  "Y khoa",
  "Dược học",
  "Điều dưỡng",
  "Y tế công cộng",
  "Sư phạm Toán",
  "Sư phạm Tiếng Anh",
  "Giáo dục mầm non",
  "Giáo dục tiểu học",
  "Nông nghiệp",
  "Công nghệ thực phẩm",
  "Môi trường",
  "Du lịch",
  "Quản trị khách sạn",
  "Thiết kế đồ họa",
  "Thiết kế thời trang",
] as const

export function majorSuggestions(query: string): string[] {
  const q = query.trim().toLowerCase()
  if (!q) return [...VN_MAJORS]
  return VN_MAJORS.filter((m) => m.toLowerCase().includes(q))
}
