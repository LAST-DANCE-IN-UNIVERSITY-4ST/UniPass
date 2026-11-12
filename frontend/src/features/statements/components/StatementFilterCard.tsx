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

export interface StatementFilterState {
  year?: string
  month?: string
  organization?: string
  status?: string
  version?: string
  keyword?: string
}

interface StatementFilterCardProps {
  filters: StatementFilterState
  onChange: (next: StatementFilterState) => void
  onReset: () => void
  onFilter?: () => void
  orgOptions: { value: string; label: string }[]
  versionOptions: { value: string; label: string }[]
}

export function StatementFilterCard({
  filters,
  onChange,
  onReset,
  onFilter,
  orgOptions,
  versionOptions,
}: StatementFilterCardProps) {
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

  const handleOrgChange = (val: string) => {
    onChange({
      ...filters,
      organization: val === "ALL" ? undefined : val,
    })
  }

  const handleStatusChange = (val: string) => {
    onChange({
      ...filters,
      status: val === "ALL" ? undefined : val,
    })
  }

  const handleVersionChange = (val: string) => {
    onChange({
      ...filters,
      version: val === "ALL" ? undefined : val,
    })
  }

  const handleKeywordChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    onChange({
      ...filters,
      keyword: e.target.value ? e.target.value : undefined,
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
          <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-12 gap-3">
            {/* 1. Năm */}
            <div className="lg:col-span-2">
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

            {/* 2. Tháng */}
            <div className="lg:col-span-2">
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

            {/* 3. Đơn vị */}
            <div className="lg:col-span-2">
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                {t("statements.operator", { fallback: "Đơn vị vận hành" })}
              </label>
              <Select
                value={filters.organization ?? "ALL"}
                onChange={handleOrgChange}
                className="w-full"
                options={[{ value: "ALL", label: "Tất cả đơn vị" }, ...orgOptions]}
              />
            </div>

            {/* 4. Trạng thái */}
            <div className="lg:col-span-2">
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                {t("history.status", { fallback: "Trạng thái" })}
              </label>
              <Select
                value={filters.status ?? "ALL"}
                onChange={handleStatusChange}
                className="w-full"
                options={[
                  { value: "ALL", label: "Tất cả trạng thái" },
                  { value: "DRAFT", label: "Chờ xác nhận" },
                  { value: "CONFIRMED", label: "Đã xác nhận" },
                  { value: "AUTO_CONFIRMED", label: "Hệ thống tự xác nhận" },
                  { value: "DISPUTED", label: "Khiếu nại / Tranh chấp" },
                  { value: "SUPERSEDED", label: "Đã thay thế" },
                ]}
              />
            </div>

            {/* 5. Phiên bản */}
            <div className="lg:col-span-1">
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                {t("statements.version", { fallback: "Phiên bản" })}
              </label>
              <Select
                value={filters.version ?? "ALL"}
                onChange={handleVersionChange}
                className="w-full"
                options={[{ value: "ALL", label: "Tất cả phiên bản" }, ...versionOptions]}
              />
            </div>

            {/* 6. Tìm kiếm */}
            <div className="lg:col-span-3">
              <label className="block text-xs font-semibold text-text-muted mb-1.5">
                {t("clearing.filter", { fallback: "Tìm kiếm" })}
              </label>
              <Input
                prefix={<SearchOutlined className="text-text-muted" />}
                placeholder="Tìm theo số sao kê, mã kỳ hoặc tên đơn vị..."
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
              onClick={onFilter}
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

