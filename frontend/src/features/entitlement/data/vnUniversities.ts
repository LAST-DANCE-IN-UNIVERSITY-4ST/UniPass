/** Demo province → university cascade for PRIORITY_STUDENT (UNI-102 Q4 a). Not a legal catalog. */

export type UniversityOption = { id: string; name: string }

export type ProvinceOption = { code: string; name: string; universities: UniversityOption[] }

export const VN_UNIVERSITY_PROVINCES: ProvinceOption[] = [
  {
    code: "HN",
    name: "Hà Nội",
    universities: [
      { id: "hn-uet", name: "Đại học Công nghệ — ĐHQGHN" },
      { id: "hn-neu", name: "Đại học Kinh tế Quốc dân" },
      { id: "hn-bachkhoa", name: "Đại học Bách khoa Hà Nội" },
    ],
  },
  {
    code: "HCM",
    name: "TP. Hồ Chí Minh",
    universities: [
      { id: "hcm-uit", name: "Đại học Công nghệ Thông tin — ĐHQG-HCM" },
      { id: "hcm-bk", name: "Đại học Bách khoa — ĐHQG-HCM" },
      { id: "hcm-ueh", name: "Đại học Kinh tế TP.HCM" },
    ],
  },
  {
    code: "DN",
    name: "Đà Nẵng",
    universities: [
      { id: "dn-dut", name: "Đại học Bách khoa Đà Nẵng" },
      { id: "dn-ued", name: "Đại học Sư phạm Đà Nẵng" },
    ],
  },
]
