/** Demo province → university cascade for PRIORITY_STUDENT. Not a legal catalog. */

export type UniversityOption = { id: string; name: string }

export type ProvinceOption = { code: string; name: string; universities: UniversityOption[] }

const hn: UniversityOption[] = [
  { id: "hn-uet", name: "Đại học Công nghệ — ĐHQGHN" },
  { id: "hn-ussh", name: "Đại học Khoa học Xã hội và Nhân văn — ĐHQGHN" },
  { id: "hn-hus", name: "Đại học Khoa học Tự nhiên — ĐHQGHN" },
  { id: "hn-ulie", name: "Đại học Ngoại ngữ — ĐHQGHN" },
  { id: "hn-ueb", name: "Đại học Kinh tế — ĐHQGHN" },
  { id: "hn-neu", name: "Đại học Kinh tế Quốc dân" },
  { id: "hn-bachkhoa", name: "Đại học Bách khoa Hà Nội" },
  { id: "hn-ftu", name: "Đại học Ngoại thương" },
  { id: "hn-hvnh", name: "Học viện Ngân hàng" },
  { id: "hn-hvtc", name: "Học viện Tài chính" },
  { id: "hn-hnue", name: "Đại học Sư phạm Hà Nội" },
  { id: "hn-hnmu", name: "Đại học Y Hà Nội" },
  { id: "hn-hmu", name: "Đại học Dược Hà Nội" },
  { id: "hn-tmu", name: "Đại học Thương mại" },
  { id: "hn-hau", name: "Đại học Kiến trúc Hà Nội" },
  { id: "hn-nuce", name: "Đại học Xây dựng Hà Nội" },
  { id: "hn-utc", name: "Đại học Giao thông Vận tải" },
  { id: "hn-hlu", name: "Đại học Luật Hà Nội" },
  { id: "hn-vnu-is", name: "Khoa Quốc tế — ĐHQGHN" },
  { id: "hn-phenikaa", name: "Đại học Phenikaa" },
  { id: "hn-thanglong", name: "Đại học Thăng Long" },
  { id: "hn-fptu", name: "Đại học FPT Hà Nội" },
]

const hcm: UniversityOption[] = [
  { id: "hcm-uit", name: "Đại học Công nghệ Thông tin — ĐHQG-HCM" },
  { id: "hcm-bk", name: "Đại học Bách khoa — ĐHQG-HCM" },
  { id: "hcm-ussh", name: "Đại học Khoa học Xã hội và Nhân văn — ĐHQG-HCM" },
  { id: "hcm-hcmus", name: "Đại học Khoa học Tự nhiên — ĐHQG-HCM" },
  { id: "hcm-uel", name: "Đại học Kinh tế — Luật — ĐHQG-HCM" },
  { id: "hcm-iu", name: "Đại học Quốc tế — ĐHQG-HCM" },
  { id: "hcm-ueh", name: "Đại học Kinh tế TP.HCM" },
  { id: "hcm-ftu2", name: "Đại học Ngoại thương — cơ sở phía Nam" },
  { id: "hcm-hcmut", name: "Đại học Sư phạm Kỹ thuật TP.HCM" },
  { id: "hcm-hcmue", name: "Đại học Sư phạm TP.HCM" },
  { id: "hcm-ump", name: "Đại học Y Dược TP.HCM" },
  { id: "hcm-hou", name: "Đại học Mở TP.HCM" },
  { id: "hcm-tdtu", name: "Đại học Tôn Đức Thắng" },
  { id: "hcm-vlu", name: "Đại học Văn Lang" },
  { id: "hcm-hutech", name: "Đại học Công nghệ TP.HCM (HUTECH)" },
  { id: "hcm-nctu", name: "Đại học Nguyễn Tất Thành" },
  { id: "hcm-uit-fpt", name: "Đại học FPT TP.HCM" },
  { id: "hcm-rmit", name: "Đại học RMIT Việt Nam" },
  { id: "hcm-saigon", name: "Đại học Sài Gòn" },
  { id: "hcm-industrial", name: "Đại học Công nghiệp TP.HCM" },
  { id: "hcm-banking", name: "Đại học Ngân hàng TP.HCM" },
]

const dn: UniversityOption[] = [
  { id: "dn-dut", name: "Đại học Bách khoa Đà Nẵng" },
  { id: "dn-ued", name: "Đại học Sư phạm Đà Nẵng" },
  { id: "dn-due", name: "Đại học Kinh tế Đà Nẵng" },
  { id: "dn-ufl", name: "Đại học Ngoại ngữ Đà Nẵng" },
  { id: "dn-duy-tan", name: "Đại học Duy Tân" },
  { id: "dn-fpt", name: "Đại học FPT Đà Nẵng" },
  { id: "dn-vku", name: "Đại học CNTT và Truyền thông Việt — Hàn" },
  { id: "dn-ute", name: "Đại học Sư phạm Kỹ thuật" },
  { id: "dn-medical", name: "Đại học Kỹ thuật Y — Dược Đà Nẵng" },
  { id: "dn-architecture", name: "Đại học Kiến trúc Đà Nẵng" },
  { id: "dn-law", name: "Phân hiệu Đại học Luật Hà Nội tại Đà Nẵng" },
  { id: "dn-open", name: "Đại học Mở Hà Nội — cơ sở Đà Nẵng" },
  { id: "dn-trade", name: "Đại học Thương mại — cơ sở Đà Nẵng" },
  { id: "dn-tourism", name: "Đại học Đông Á" },
  { id: "dn-phenikaa", name: "Đại học Phenikaa — cơ sở miền Trung" },
  { id: "dn-vanlang", name: "Đại học Văn Lang — cơ sở Đà Nẵng" },
  { id: "dn-industrial", name: "Đại học Công nghiệp" },
  { id: "dn-art", name: "Đại học Nghệ thuật Đà Nẵng" },
  { id: "dn-sport", name: "Đại học Thể dục Thể thao Đà Nẵng" },
  { id: "dn-agriculture", name: "Phân hiệu Học viện Nông nghiệp Việt Nam" },
  { id: "dn-marine", name: "Đại học Hàng hải Việt Nam — cơ sở Đà Nẵng" },
]

export const VN_UNIVERSITY_PROVINCES: ProvinceOption[] = [
  { code: "HN", name: "Hà Nội", universities: hn },
  { code: "HCM", name: "TP. Hồ Chí Minh", universities: hcm },
  { code: "DN", name: "Đà Nẵng", universities: dn },
]
