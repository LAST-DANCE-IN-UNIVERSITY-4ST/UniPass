import type { Metadata } from "next"
import { PolicyPage } from "../../../features/policy/components/PolicyPage"

export const metadata: Metadata = {
  title: "Chính sách và quy định — UniPass Hà Nội",
  description: "Cách vé liên thông xe buýt và metro Hà Nội hoạt động, cách tính tiền, miễn giảm và các quy định áp dụng",
}

/** Public policy page, no session gate: anyone may read it (UNI-49 SPECS Q2 A, Q3, Q11). */
export default function PolicyRoute() {
  return <PolicyPage />
}
