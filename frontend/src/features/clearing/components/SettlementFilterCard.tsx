"use client"

import React, { useState } from "react"
import { Button, DatePicker, Input, Select } from "antd"
import {
  FilterOutlined,
  ReloadOutlined,
  SearchOutlined,
  UpOutlined,
  DownOutlined,
} from "@ant-design/icons"
import dayjs, { type Dayjs } from "dayjs"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export interface SettlementFilterState {
  year?: string
  month?: string
  status?: string
  subsidyType?: string
  keyword?: string
}

interface SettlementFilterCardProps {
  filters: SettlementFilterState
  onChange: (next: SettlementFilterState) => void
  onReset: () => void
}

export function SettlementFilterCard({
  filters,
  onChange,
  onReset,
}: SettlementFilterCardProps) {
  const { t } = useTranslation()
  const [collapsed, setCollapsed] = useState(false)

  const handleYearChange = (d: Dayjs | null) => {
    onChange({
      ...filters,
      year: d ? d.format("YYYY") : undefined,
      // khi chọn năm mới, xóa lọc tháng để tránh xung đột
      month: undefined,
    })
  }

  const handleMonthChange = (d: Dayjs | null) => {
    onChange({
      ...filters,
      month: d ? d.format("YYYY-MM") : undefined,
      // khi chọn tháng, đồng bộ năm theo
      year: d ? d.format("YYYY") : filters.year,
    })
  }

  const handleStatusChange = (val: string) => {
    onChange({
      ...filters,
      status: val === "ALL" ? undefined : val,
    })
  }

  const handleSubsidyChange = (val: string) => {
    onChange({
      ...filters,
      subsidyType: val === "ALL" ? undefined : val,
    })
  }

  const handleKeywordChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    onChange({
      ...filters,
      keyword: e.target.value.trim() ? e.target.value : undefined,
    })
  }

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm mb-5">
      <div
        className="flex items-center justify-between cursor-pointer select-none"
        onClick={() => setCollapsed((c) => !c)}
      >
        <div className="flex items-center gap-2">
          <FilterOutlined className="text-base text-primary" />
          <h3 className="text-sm font-bold text-text m-0">
            {t("clearing.filter", { fallback: "Bộ lọc tìm kiếm" })}
          </h3>
        </div>
        <button
          type="button"
          className="text-text-muted hover:text-text bg-transparent border-none p-1 cursor-pointer"
        >
          {collapsed ? <DownOutlined className="text-xs" /> : <UpOutlined className="text-xs" />}
        </button>
      </div>

      {!collapsed && (
        <div className="mt-4 pt-3 border-t border-border/60">
          <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-3">
            {/* Năm */}
            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                {t("history.year", { fallback: "Năm" })}
              </label>
              <DatePicker
                picker="year"
                format="YYYY"
                placeholder={t("history.year", { fallback: "Chọn năm" })}
                value={filters.year ? dayjs(filters.year, "YYYY") : null}
                onChange={handleYearChange}
                className="w-full"
              />
            </div>

            {/* Tháng */}
            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                {t("history.month", { fallback: "Tháng" })}
              </label>
              <DatePicker
                picker="month"
                format="MM/YYYY"
                placeholder={t("history.month", { fallback: "Chọn tháng" })}
                value={filters.month ? dayjs(filters.month, "YYYY-MM") : null}
                onChange={handleMonthChange}
                className="w-full"
              />
            </div>

            {/* Trạng thái kỳ */}
            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                {t("history.status", { fallback: "Trạng thái kỳ" })}
              </label>
              <Select
                value={filters.status ?? "ALL"}
                onChange={handleStatusChange}
                className="w-full"
                options={[
                  { value: "ALL", label: "Tất cả" },
                  { value: "APPROVED", label: "Đã phê duyệt" },
                  { value: "LEVEL_1_APPROVED", label: "Đã duyệt cấp 1" },
                  { value: "PENDING_APPROVAL", label: "Chờ duyệt" },
                  { value: "CALCULATED", label: "Đã tính toán" },
                  { value: "DRAFT", label: "Bản nháp" },
                  { value: "REJECTED", label: "Bị từ chối" },
                ]}
              />
            </div>

            {/* Loại kỳ */}
            <div>
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                Loại kỳ
              </label>
              <Select
                value={filters.subsidyType ?? "ALL"}
                onChange={handleSubsidyChange}
                className="w-full"
                options={[
                  { value: "ALL", label: "Tất cả" },
                  { value: "SUBSIDIZED", label: "Có trợ giá" },
                  { value: "NON_SUBSIDIZED", label: "Không trợ giá" },
                ]}
              />
            </div>

            {/* Tìm theo mã kỳ */}
            <div className="lg:col-span-2">
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                {t("clearing.filter", { fallback: "Tìm kiếm" })}
              </label>
              <Input
                prefix={<SearchOutlined className="text-text-muted" />}
                placeholder={t("clearing.searchPlaceholder", { fallback: "Tìm theo mã kỳ (VD: CLR-2026-10)..." })}
                value={filters.keyword ?? ""}
                onChange={handleKeywordChange}
                allowClear
                className="w-full"
              />
            </div>
          </div>

          <div className="flex justify-end gap-2 mt-3.5">
            <Button
              icon={<ReloadOutlined />}
              onClick={onReset}
              className="!border-border hover:!border-primary !text-text-muted hover:!text-text"
            >
              {t("clearing.reset", { fallback: "Đặt lại" })}
            </Button>
            <Button
              type="primary"
              icon={<FilterOutlined />}
              className="!bg-primary hover:!bg-primary-dark"
            >
              {t("clearing.filter", { fallback: "Lọc" })}
            </Button>
          </div>
        </div>
      )}
    </div>
  )
}

