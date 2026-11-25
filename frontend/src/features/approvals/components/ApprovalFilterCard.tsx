"use client"

import React, { useState } from "react"
import { Button, DatePicker, Input, Select } from "antd"
import { DownOutlined, FilterOutlined, ReloadOutlined, SearchOutlined, UpOutlined } from "@ant-design/icons"
import dayjs, { type Dayjs } from "dayjs"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/** What the approver filters the runs by. Every field is optional; an empty field filters nothing. Source: UNI-98 SPECS 5d, Q22. */
export interface ApprovalFilterState {
  year?: string
  month?: string
  /** `MY_TURN` or a run status. */
  status?: string
  version?: string
  /** `SUBSIDIZED` or `NON_SUBSIDIZED`. */
  subsidyType?: string
  /** `HAS_DISPUTE` or `NO_DISPUTE`. */
  disputeType?: string
  keyword?: string
}

interface ApprovalFilterCardProps {
  filters: ApprovalFilterState
  onChange: (next: ApprovalFilterState) => void
  onReset: () => void
  onReload: () => void
  versionOptions: { value: string; label: string }[]
}

/** The filter bar of the approvals list for the level 1 and level 2 approvers, in the same layout as the clearing list. */
export function ApprovalFilterCard({ filters, onChange, onReset, onReload, versionOptions }: ApprovalFilterCardProps) {
  const { t } = useTranslation()
  const [collapsed, setCollapsed] = useState(false)

  // Picking a year clears the month so the two never disagree; picking a month sets its year.
  const handleYearChange = (d: Dayjs | null) => onChange({ ...filters, year: d ? d.format("YYYY") : undefined, month: undefined })
  const handleMonthChange = (d: Dayjs | null) =>
    onChange({ ...filters, month: d ? d.format("YYYY-MM") : undefined, year: d ? d.format("YYYY") : filters.year })
  const pick = (key: keyof ApprovalFilterState) => (val: string) => onChange({ ...filters, [key]: val === "ALL" ? undefined : val })

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
      <div className="flex items-center justify-between cursor-pointer select-none" onClick={() => setCollapsed((c) => !c)}>
        <div className="flex items-center gap-2">
          <FilterOutlined className="text-base text-primary" />
          <h3 className="text-sm font-bold text-text m-0">{t("clearing.filter", { fallback: "Bộ lọc tìm kiếm" })}</h3>
        </div>
        <button type="button" className="text-text-muted hover:text-text bg-transparent border-none p-1 cursor-pointer">
          {collapsed ? <DownOutlined className="text-xs" /> : <UpOutlined className="text-xs" />}
        </button>
      </div>

      {!collapsed && (
        <div className="mt-4 pt-3 border-t border-border/60">
          <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-3">
            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">{t("history.year", { fallback: "Năm" })}</label>
              <DatePicker
                picker="year"
                format="YYYY"
                placeholder={t("history.year", { fallback: "Chọn năm" })}
                value={filters.year ? dayjs(filters.year, "YYYY") : null}
                onChange={handleYearChange}
                className="w-full"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">{t("history.month", { fallback: "Tháng" })}</label>
              <DatePicker
                picker="month"
                format="MM/YYYY"
                placeholder={t("history.month", { fallback: "Chọn tháng" })}
                value={filters.month ? dayjs(filters.month, "YYYY-MM") : null}
                onChange={handleMonthChange}
                className="w-full"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">Trạng thái và cấp duyệt</label>
              <Select
                value={filters.status ?? "ALL"}
                onChange={pick("status")}
                className="w-full"
                options={[
                  { value: "ALL", label: "Tất cả kỳ" },
                  { value: "MY_TURN", label: "★ Kỳ đang chờ bạn duyệt" },
                  { value: "PENDING_APPROVAL", label: "Chờ duyệt Cấp 1" },
                  { value: "LEVEL_1_APPROVED", label: "Chờ duyệt Cấp 2" },
                  { value: "APPROVED", label: "Đã phê duyệt hoàn tất" },
                  { value: "REJECTED", label: "Bị từ chối" },
                ]}
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">Phiên bản</label>
              <Select
                value={filters.version ?? "ALL"}
                onChange={pick("version")}
                className="w-full"
                options={[{ value: "ALL", label: "Tất cả" }, ...versionOptions]}
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">Loại kỳ</label>
              <Select
                value={filters.subsidyType ?? "ALL"}
                onChange={pick("subsidyType")}
                className="w-full"
                options={[
                  { value: "ALL", label: "Tất cả" },
                  { value: "SUBSIDIZED", label: "Có trợ giá" },
                  { value: "NON_SUBSIDIZED", label: "Không trợ giá" },
                ]}
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">Tranh chấp sao kê</label>
              <Select
                value={filters.disputeType ?? "ALL"}
                onChange={pick("disputeType")}
                className="w-full"
                options={[
                  { value: "ALL", label: "Tất cả" },
                  { value: "HAS_DISPUTE", label: "Có sao kê bị khiếu nại" },
                  { value: "NO_DISPUTE", label: "Không có khiếu nại" },
                ]}
              />
            </div>

            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-text-muted mb-1.5">{t("clearing.filter", { fallback: "Tìm kiếm" })}</label>
              <Input
                prefix={<SearchOutlined className="text-text-muted" />}
                placeholder="Tìm theo mã kỳ hoặc tháng đối soát..."
                value={filters.keyword ?? ""}
                onChange={(e) => onChange({ ...filters, keyword: e.target.value.trim() ? e.target.value : undefined })}
                allowClear
              />
            </div>
          </div>

          <div className="flex justify-end gap-2 mt-3.5">
            <Button icon={<ReloadOutlined />} onClick={onReload} title="Tải lại dữ liệu" className="!border-border hover:!border-primary">
              Tải lại
            </Button>
            <Button onClick={onReset} className="!border-border hover:!border-primary !text-text-muted hover:!text-text">
              {t("clearing.reset", { fallback: "Đặt lại" })}
            </Button>
          </div>
        </div>
      )}
    </div>
  )
}
