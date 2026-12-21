"use client"

import { HistoryOutlined } from "@ant-design/icons"
import { Tabs } from "antd"
import { useSearchParams } from "next/navigation"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { RideHistoryList } from "../../ride/components/RideHistoryList"
import { TripSearch } from "./TripSearch"

export type TripsTab = "history" | "search"

export function tripsTabOf(value: string | null): TripsTab {
  return value === "search" ? "search" : "history"
}

export function TripsScreen() {
  const { t } = useTranslation()
  const active = tripsTabOf(useSearchParams().get("tab"))

  function changeTab(key: string) {
    const url = new URL(window.location.href)
    url.searchParams.set("tab", key)
    window.history.pushState(null, "", url)
  }

  return (
    <div className="flex flex-col gap-4">
      <PageHero
        compact
        title={t("trips.title", { fallback: "Lịch sử chuyến đi" })}
        subtitle={t("trips.subtitle", { fallback: "Xem lại các chuyến đã đi hoặc tra cứu giờ chạy và bản đồ tuyến." })}
        icon={HistoryOutlined}
      />
      <Tabs
        activeKey={active}
        onChange={changeTab}
        items={[
          {
            key: "history",
            label: t("trips.tabHistory", { fallback: "Đã đi" }),
            children: <RideHistoryList active={active === "history"} />,
          },
          {
            key: "search",
            label: t("trips.tabSearch", { fallback: "Tìm chuyến" }),
            children: <TripSearch active={active === "search"} />,
          },
        ]}
      />
    </div>
  )
}
