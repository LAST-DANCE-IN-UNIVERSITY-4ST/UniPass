"use client"

import React, { useEffect, useRef, useState } from "react"
import Image from "next/image"
import Link from "next/link"
import { Table, Tabs } from "antd"
import type { TableColumnsType, TabsProps } from "antd"
import { ArrowLeftOutlined, FileTextOutlined, LinkOutlined } from "@ant-design/icons"
import { Footer } from "../../../components/common/Footer"
import { LanguageSwitcher } from "../../../components/LanguageSwitcher"
import { useTranslation, type Translate } from "../../../lib/i18n/i18nContext"
import { FARE_EXAMPLE_KEYS, POLICY_TABS, isPolicyTabKey, sourceHref, splitSourceLines, type PolicyGroup, type PolicyTabKey } from "../policyContent"

interface FareExampleRow {
  key: string
  trip: string
  amount: string
}

/** Worked fares quoted from QĐ 3316; the amounts are text from the dictionary, never computed here (UNI-49 SPECS B3, Q5, Q8). */
function FareExamplesTable({ t }: { t: Translate }) {
  const rows: FareExampleRow[] = FARE_EXAMPLE_KEYS.map((key) => ({
    key,
    trip: t(`policy.fareExamples.rows.${key}.trip`),
    amount: t(`policy.fareExamples.rows.${key}.amount`),
  }))
  const columns: TableColumnsType<FareExampleRow> = [
    { title: t("policy.fareExamples.tripHeader", { fallback: "Chuyến đi" }), dataIndex: "trip", key: "trip" },
    {
      title: t("policy.fareExamples.amountHeader", { fallback: "Giá vé" }),
      dataIndex: "amount",
      key: "amount",
      align: "right",
      className: "whitespace-nowrap font-semibold",
    },
  ]
  return (
    <div className="mt-3">
      <p className="text-sm font-semibold text-text mb-2">
        {t("policy.fareExamples.title", { fallback: "Ví dụ theo bảng giá của QĐ 3316" })}
      </p>
      <Table<FareExampleRow> columns={columns} dataSource={rows} pagination={false} size="small" bordered />
    </div>
  )
}

/** One block of a tab: title, sentences, optional fare examples, then the source line (UNI-49 SPECS Q10). */
function PolicyGroupSection({ group, t }: { group: PolicyGroup; t: Translate }) {
  return (
    <section aria-labelledby={`policy-${group.key}`} className="rounded-md border border-border bg-surface p-4 sm:p-5 shadow-card">
      <h2 id={`policy-${group.key}`} className="text-base sm:text-lg font-semibold text-primary-dark mt-0 mb-3">
        {t(group.titleKey)}
      </h2>
      <ul className="m-0 pl-5 space-y-2 text-sm sm:text-base text-text leading-relaxed">
        {group.itemKeys.map((itemKey) => (
          <li key={itemKey}>{t(itemKey)}</li>
        ))}
      </ul>
      {group.showFareExamples && <FareExamplesTable t={t} />}
      <div className="text-xs sm:text-sm text-text-muted mt-3">
        <p className="flex items-center gap-1.5 font-medium m-0">
          <FileTextOutlined className="shrink-0" aria-hidden />
          {t("policy.sourceLabel", { fallback: "Nguồn:" })}
        </p>
        <div>
          <ul className="list-none p-0 m-0 mt-1.5 space-y-1.5">
            {splitSourceLines(t(group.sourceKey)).map((line) => {
              const href = sourceHref(line)
              return (
                <li key={line}>
                  {href ? (
                    <a
                      href={href}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 rounded-md border border-border px-2.5 py-1 font-medium text-primary hover:text-primary-hover hover:underline"
                    >
                      {line}
                      <LinkOutlined aria-hidden />
                    </a>
                  ) : (
                    <span className="inline-block rounded-md border border-border px-2.5 py-1">{line}</span>
                  )}
                </li>
              )
            })}
          </ul>
        </div>
      </div>
    </section>
  )
}

/**
 * Public, read-only page on how the interconnected ticket works, how fares are charged, concessions and the rules
 * (UNI-49 SPECS §1.1 A–E; Q2 A, Q4 B). Everyone can open it, logged in or not; it calls no API (Q5 A).
 */
export function PolicyPage() {
  const { t } = useTranslation()
  const [activeKey, setActiveKey] = useState<PolicyTabKey>(POLICY_TABS[0].key)
  const tabsRef = useRef<HTMLDivElement>(null)

  // A link such as /policy#rules (the footer's document list) opens that tab, also when the hash changes on this page.
  useEffect(() => {
    const openTabFromHash = () => {
      const key = window.location.hash.slice(1)
      if (!isPolicyTabKey(key)) return
      setActiveKey(key)
      tabsRef.current?.scrollIntoView({ behavior: "smooth", block: "start" })
    }
    openTabFromHash()
    window.addEventListener("hashchange", openTabFromHash)
    return () => window.removeEventListener("hashchange", openTabFromHash)
  }, [])

  const items: TabsProps["items"] = POLICY_TABS.map((tab) => ({
    key: tab.key,
    label: t(tab.labelKey),
    children: (
      <div className="flex flex-col gap-4">
        {tab.groups.map((group) => (
          <PolicyGroupSection key={group.key} group={group} t={t} />
        ))}
      </div>
    ),
  }))

  return (
    <div className="min-h-dvh w-full flex flex-col bg-page">
      <header className="text-text-inverse pt-[env(safe-area-inset-top)]" style={{ background: "var(--gradient-hero)" }}>
        <div className="max-w-4xl mx-auto flex items-center justify-between gap-3 px-4 sm:px-6 py-3">
          <div className="flex items-center gap-3 min-w-0">
            <Image
              src="/images/fmc-logo.svg"
              alt={t("auth.banner.logoAlt", { fallback: "Biểu trưng Trung tâm Quản lý và Điều hành giao thông Thành phố" })}
              width={40}
              height={40}
              className="w-9 h-9 sm:w-10 sm:h-10 shrink-0"
              priority
            />
            <div className="min-w-0">
              <div className="font-bold text-sm sm:text-base leading-tight">UniPass</div>
              <div className="text-xs text-text-inverse/80 leading-tight truncate">
                {t("auth.banner.center", { fallback: "Trung tâm Quản lý và Điều hành giao thông Thành phố" })}
              </div>
            </div>
          </div>
          <LanguageSwitcher variant="header" />
        </div>
      </header>

      <main className="flex-1 w-full max-w-4xl mx-auto px-4 sm:px-6 py-5 sm:py-8">
        <Link href="/login" className="inline-flex items-center gap-1.5 min-h-12 text-sm font-medium text-primary hover:text-primary-hover">
          <ArrowLeftOutlined aria-hidden />
          {t("common.backToLogin", { fallback: "Quay lại đăng nhập" })}
        </Link>

        <div className="mb-4">
          <h1 className="text-2xl sm:text-3xl font-bold text-primary tracking-tight m-0">
            {t("policy.title", { fallback: "Chính sách và quy định" })}
          </h1>
          <p className="text-sm sm:text-base text-text-muted mt-1.5 mb-1">
            {t("policy.subtitle", {
              fallback: "Cách vé liên thông xe buýt – metro hoạt động, cách tính tiền, chính sách miễn giảm và các quy định áp dụng.",
            })}
          </p>
          <p className="text-xs sm:text-sm text-text-muted m-0">{t("policy.updated", { fallback: "Cập nhật 29/10/2026" })}</p>
        </div>

        <div ref={tabsRef} className="scroll-mt-4">
          <Tabs
            activeKey={activeKey}
            onChange={(key) => {
              if (isPolicyTabKey(key)) setActiveKey(key)
            }}
            items={items}
            size="large"
          />
        </div>
      </main>

      <Footer />
    </div>
  )
}
