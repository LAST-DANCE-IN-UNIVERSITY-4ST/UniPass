import type { Metadata } from "next"
import { LogViewer } from "../../features/logs/components/LogViewer"

export const metadata: Metadata = {
  title: "Nhật ký hệ thống — UniPass",
  description: "Xem nhật ký tblSystemLog theo tính năng, mức và thời gian",
}

export default function LogsPage() {
  return <LogViewer />
}
