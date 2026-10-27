"use client"

import { useCallback, useEffect, useState } from "react"
import {
  Alert,
  Breadcrumb,
  Button,
  Card,
  Descriptions,
  Drawer,
  Input,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
} from "antd"
import { HomeOutlined, NodeIndexOutlined, SearchOutlined } from "@ant-design/icons"
import Link from "next/link"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { destinationFor } from "../../auth/lib/destination"
import { useAuthStore } from "../../../stores/authStore"
import {
  getRoute,
  getStop,
  listAfcDevices,
  listRoutes,
  listStops,
  listVariantStops,
} from "../../../services/networkService"
import { useDebouncedValue } from "../hooks/useDebouncedValue"
import { networkErrorMessage } from "../lib/networkErrorMessage"
import type {
  NetworkAfcDevice,
  NetworkRoute,
  NetworkStop,
  NetworkVariantStop,
} from "../../../types/network"

type DetailKind = "route" | "stop"
type CatalogTab = "routes" | "stops" | "devices" | "variant"

const SEARCH_DEBOUNCE_MS = 300
const DEFAULT_PAGE_SIZE = 10
const PAGE_SIZE_OPTIONS = ["10", "20", "50"] as const

/**
 * STAFF catalog with debounced search + server pagination (UNI-51); exact lookup drawer kept (Q6 a).
 */
export function NetworkCatalogView() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const homeHref = user ? destinationFor(user) : "/"

  const [activeTab, setActiveTab] = useState<CatalogTab>("routes")

  const [routeSearch, setRouteSearch] = useState("")
  const [stopSearch, setStopSearch] = useState("")
  const [deviceSearch, setDeviceSearch] = useState("")
  const [variantSearch, setVariantSearch] = useState("")
  const debouncedRouteQ = useDebouncedValue(routeSearch, SEARCH_DEBOUNCE_MS)
  const debouncedStopQ = useDebouncedValue(stopSearch, SEARCH_DEBOUNCE_MS)
  const debouncedDeviceQ = useDebouncedValue(deviceSearch, SEARCH_DEBOUNCE_MS)
  const debouncedVariantQ = useDebouncedValue(variantSearch, SEARCH_DEBOUNCE_MS)

  const [routePage, setRoutePage] = useState(1)
  const [routeSize, setRouteSize] = useState(DEFAULT_PAGE_SIZE)
  const [stopPage, setStopPage] = useState(1)
  const [stopSize, setStopSize] = useState(DEFAULT_PAGE_SIZE)
  const [devicePage, setDevicePage] = useState(1)
  const [deviceSize, setDeviceSize] = useState(DEFAULT_PAGE_SIZE)
  const [variantPage, setVariantPage] = useState(1)
  const [variantSize, setVariantSize] = useState(DEFAULT_PAGE_SIZE)

  const [routes, setRoutes] = useState<NetworkRoute[]>([])
  const [routeTotal, setRouteTotal] = useState(0)
  const [stops, setStops] = useState<NetworkStop[]>([])
  const [stopTotal, setStopTotal] = useState(0)
  const [devices, setDevices] = useState<NetworkAfcDevice[]>([])
  const [deviceTotal, setDeviceTotal] = useState(0)
  const [variantStops, setVariantStops] = useState<NetworkVariantStop[]>([])
  const [variantTotal, setVariantTotal] = useState(0)
  const [selectedRouteCode, setSelectedRouteCode] = useState<string | undefined>()
  const [routeOptions, setRouteOptions] = useState<NetworkRoute[]>([])

  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const [drawerOpen, setDrawerOpen] = useState(false)
  const [detailKind, setDetailKind] = useState<DetailKind>("route")
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)
  const [routeDetail, setRouteDetail] = useState<NetworkRoute | null>(null)
  const [stopDetail, setStopDetail] = useState<NetworkStop | null>(null)
  const [lookupCode, setLookupCode] = useState("")

  useEffect(() => {
    setRoutePage(1)
  }, [debouncedRouteQ])
  useEffect(() => {
    setStopPage(1)
  }, [debouncedStopQ])
  useEffect(() => {
    setDevicePage(1)
  }, [debouncedDeviceQ])
  useEffect(() => {
    setVariantPage(1)
  }, [debouncedVariantQ])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const page = await listRoutes({ page: 1, size: 50 })
        if (!cancelled) setRouteOptions(page.items)
      } catch {
        /* select options best-effort */
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (activeTab !== "routes") return
    let cancelled = false
    ;(async () => {
      setLoading(true)
      setError(null)
      try {
        const page = await listRoutes({ q: debouncedRouteQ, page: routePage, size: routeSize })
        if (cancelled) return
        setRoutes(page.items)
        setRouteTotal(page.totalElements)
      } catch (err) {
        if (!cancelled) setError(networkErrorMessage(err, t))
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [activeTab, debouncedRouteQ, routePage, routeSize, t])

  useEffect(() => {
    if (activeTab !== "stops") return
    let cancelled = false
    ;(async () => {
      setLoading(true)
      setError(null)
      try {
        const page = await listStops({ q: debouncedStopQ, page: stopPage, size: stopSize })
        if (cancelled) return
        setStops(page.items)
        setStopTotal(page.totalElements)
      } catch (err) {
        if (!cancelled) setError(networkErrorMessage(err, t))
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [activeTab, debouncedStopQ, stopPage, stopSize, t])

  useEffect(() => {
    if (activeTab !== "devices") return
    let cancelled = false
    ;(async () => {
      setLoading(true)
      setError(null)
      try {
        const page = await listAfcDevices({ q: debouncedDeviceQ, page: devicePage, size: deviceSize })
        if (cancelled) return
        setDevices(page.items)
        setDeviceTotal(page.totalElements)
      } catch (err) {
        if (!cancelled) setError(networkErrorMessage(err, t))
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [activeTab, debouncedDeviceQ, devicePage, deviceSize, t])

  useEffect(() => {
    if (activeTab !== "variant" || !selectedRouteCode) {
      if (!selectedRouteCode) {
        setVariantStops([])
        setVariantTotal(0)
      }
      return
    }
    let cancelled = false
    ;(async () => {
      setLoading(true)
      setError(null)
      try {
        const page = await listVariantStops(selectedRouteCode, "OUT", {
          q: debouncedVariantQ,
          page: variantPage,
          size: variantSize,
        })
        if (cancelled) return
        setVariantStops(page.items)
        setVariantTotal(page.totalElements)
      } catch (err) {
        if (!cancelled) {
          setVariantStops([])
          setVariantTotal(0)
          setError(networkErrorMessage(err, t))
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [activeTab, selectedRouteCode, debouncedVariantQ, variantPage, variantSize, t])

  const openRouteDetail = useCallback(
    async (routeCode: string) => {
      setDetailKind("route")
      setDrawerOpen(true)
      setDetailLoading(true)
      setDetailError(null)
      setRouteDetail(null)
      setStopDetail(null)
      try {
        setRouteDetail(await getRoute(routeCode))
      } catch (err) {
        setDetailError(networkErrorMessage(err, t))
      } finally {
        setDetailLoading(false)
      }
    },
    [t],
  )

  const openStopDetail = useCallback(
    async (stopCode: string) => {
      setDetailKind("stop")
      setDrawerOpen(true)
      setDetailLoading(true)
      setDetailError(null)
      setRouteDetail(null)
      setStopDetail(null)
      try {
        setStopDetail(await getStop(stopCode))
      } catch (err) {
        setDetailError(networkErrorMessage(err, t))
      } finally {
        setDetailLoading(false)
      }
    },
    [t],
  )

  function runLookup() {
    const code = lookupCode.trim()
    if (!code) return
    if (detailKind === "route") void openRouteDetail(code)
    else void openStopDetail(code)
  }

  function searchBar(
    value: string,
    onChange: (v: string) => void,
    placeholder: string,
  ) {
    return (
      <Input
        allowClear
        className="max-w-md mb-4"
        prefix={<SearchOutlined aria-hidden />}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        aria-label={placeholder}
      />
    )
  }

  const paginationOf = (
    page: number,
    size: number,
    total: number,
    onChange: (p: number, s: number) => void,
  ) => ({
    current: page,
    pageSize: size,
    total,
    showSizeChanger: true,
    pageSizeOptions: [...PAGE_SIZE_OPTIONS],
    onChange: (nextPage: number, nextSize: number) => {
      if (nextSize !== size) {
        onChange(1, nextSize)
      } else {
        onChange(nextPage, nextSize)
      }
    },
  })

  return (
    <div className="flex flex-col gap-6 w-full">
      <Breadcrumb
        items={[
          {
            title: (
              <Link href={homeHref} className="flex items-center gap-1.5 text-text-muted hover:text-primary">
                <HomeOutlined aria-hidden />
                <span>{t("layout.breadcrumbHome", { fallback: "Trang chủ" })}</span>
              </Link>
            ),
          },
          {
            title: (
              <span className="font-medium text-text">
                {t("nav.network", { fallback: "Mạng lưới" })}
              </span>
            ),
          },
        ]}
      />

      <div className="flex items-center gap-3">
        <div className="w-10 h-10 rounded-xl bg-primary-soft flex items-center justify-center text-primary">
          <NodeIndexOutlined aria-hidden />
        </div>
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-text m-0">
            {t("network.catalogTitle", { fallback: "Danh mục mạng lưới" })}
          </h1>
          <p className="text-sm text-text-muted m-0">
            {t("network.catalogHintPaged", {
              fallback: "Tìm kiếm debounce 300ms; đổi trang / perPage gọi API ngay.",
            })}
          </p>
        </div>
      </div>

      {error ? <Alert type="error" showIcon message={error} /> : null}

      <Card className="border-border shadow-card max-w-2xl" size="small">
        <p className="text-sm text-text-muted mb-3">
          {t("network.lookupHint", {
            fallback: "Tra cứu theo mã (gọi GET /routes/{code} hoặc GET /stops/{code}; mã sai → 404).",
          })}
        </p>
        <Space.Compact className="w-full max-w-lg">
          <Select
            value={detailKind}
            onChange={(value: DetailKind) => setDetailKind(value)}
            options={[
              { value: "route", label: t("network.lookupRoute", { fallback: "Tuyến" }) },
              { value: "stop", label: t("network.lookupStop", { fallback: "Điểm" }) },
            ]}
            aria-label={t("network.lookupKind", { fallback: "Loại tra cứu" })}
            className="w-28"
          />
          <Input
            value={lookupCode}
            onChange={(e) => setLookupCode(e.target.value)}
            placeholder={t("network.lookupPlaceholder", { fallback: "Nhập mã, ví dụ METRO_2A" })}
            aria-label={t("network.lookupPlaceholder", { fallback: "Nhập mã, ví dụ METRO_2A" })}
            onPressEnter={runLookup}
          />
          <Button type="primary" onClick={runLookup}>
            {t("network.lookupSubmit", { fallback: "Tra cứu" })}
          </Button>
        </Space.Compact>
      </Card>

      <Tabs
        activeKey={activeTab}
        onChange={(key) => setActiveTab(key as CatalogTab)}
        items={[
          {
            key: "routes",
            label: t("network.tabRoutes", { fallback: "Tuyến" }),
            children: (
              <>
                {searchBar(
                  routeSearch,
                  setRouteSearch,
                  t("network.searchRoutes", { fallback: "Tìm mã hoặc tên tuyến" }),
                )}
                <Table<NetworkRoute>
                  rowKey="routeCode"
                  loading={loading}
                  dataSource={routes}
                  pagination={paginationOf(routePage, routeSize, routeTotal, (p, s) => {
                    setRoutePage(p)
                    setRouteSize(s)
                  })}
                  onRow={(record) => ({
                    onClick: () => void openRouteDetail(record.routeCode),
                    className: "cursor-pointer",
                  })}
                  columns={[
                    {
                      title: t("network.colRouteCode", { fallback: "Mã tuyến" }),
                      dataIndex: "routeCode",
                    },
                    {
                      title: t("network.colRouteName", { fallback: "Tên tuyến" }),
                      dataIndex: "routeName",
                    },
                    {
                      title: t("network.colMode", { fallback: "Mode" }),
                      dataIndex: "modeId",
                      render: (modeId: number) =>
                        modeId === 2
                          ? t("network.modeMetro", { fallback: "Metro" })
                          : t("network.modeBus", { fallback: "Buýt" }),
                    },
                    {
                      title: t("network.colOrg", { fallback: "Tổ chức" }),
                      dataIndex: "organizationCode",
                    },
                    {
                      title: t("network.colStatus", { fallback: "Trạng thái" }),
                      dataIndex: "status",
                    },
                  ]}
                />
              </>
            ),
          },
          {
            key: "stops",
            label: t("network.tabStops", { fallback: "Điểm dừng" }),
            children: (
              <>
                {searchBar(
                  stopSearch,
                  setStopSearch,
                  t("network.searchStops", { fallback: "Tìm mã hoặc tên điểm" }),
                )}
                <Table<NetworkStop>
                  rowKey="stopCode"
                  loading={loading}
                  dataSource={stops}
                  pagination={paginationOf(stopPage, stopSize, stopTotal, (p, s) => {
                    setStopPage(p)
                    setStopSize(s)
                  })}
                  onRow={(record) => ({
                    onClick: () => void openStopDetail(record.stopCode),
                    className: "cursor-pointer",
                  })}
                  columns={[
                    {
                      title: t("network.colStopCode", { fallback: "Mã điểm" }),
                      dataIndex: "stopCode",
                    },
                    {
                      title: t("network.colStopName", { fallback: "Tên điểm" }),
                      dataIndex: "stopName",
                    },
                    {
                      title: t("network.colZone", { fallback: "Vùng" }),
                      dataIndex: "zoneCode",
                      render: (zone: string) => (
                        <Tag color={zone === "RING1" ? "success" : "default"}>{zone}</Tag>
                      ),
                    },
                    {
                      title: t("network.colStatus", { fallback: "Trạng thái" }),
                      dataIndex: "status",
                    },
                  ]}
                />
              </>
            ),
          },
          {
            key: "devices",
            label: t("network.tabDevices", { fallback: "Thiết bị AFC" }),
            children: (
              <>
                {searchBar(
                  deviceSearch,
                  setDeviceSearch,
                  t("network.searchDevices", { fallback: "Tìm serial thiết bị" }),
                )}
                <Table<NetworkAfcDevice>
                  rowKey="deviceSerial"
                  loading={loading}
                  dataSource={devices}
                  pagination={paginationOf(devicePage, deviceSize, deviceTotal, (p, s) => {
                    setDevicePage(p)
                    setDeviceSize(s)
                  })}
                  columns={[
                    {
                      title: t("network.colDeviceSerial", { fallback: "Serial" }),
                      dataIndex: "deviceSerial",
                    },
                    {
                      title: t("network.colDeviceType", { fallback: "Loại" }),
                      dataIndex: "deviceType",
                    },
                    {
                      title: t("network.colOrg", { fallback: "Tổ chức" }),
                      dataIndex: "organizationCode",
                    },
                    {
                      title: t("network.colStopCode", { fallback: "Mã điểm" }),
                      dataIndex: "stopCode",
                      render: (code: string | null) => code ?? "—",
                    },
                    {
                      title: t("network.colStatus", { fallback: "Trạng thái" }),
                      dataIndex: "status",
                    },
                  ]}
                />
              </>
            ),
          },
          {
            key: "variant",
            label: t("network.tabVariant", { fallback: "Điểm theo tuyến" }),
            children: (
              <Card className="border-border shadow-card" styles={{ body: { padding: 16 } }}>
                <div className="flex flex-col gap-4">
                  <Select
                    className="max-w-md"
                    placeholder={t("network.selectRoute", { fallback: "Chọn tuyến" })}
                    allowClear
                    value={selectedRouteCode}
                    onChange={(value: string | undefined) => {
                      setSelectedRouteCode(value)
                      setVariantPage(1)
                    }}
                    options={routeOptions.map((route) => ({
                      value: route.routeCode,
                      label: `${route.routeCode} — ${route.routeName}`,
                    }))}
                    aria-label={t("network.selectRoute", { fallback: "Chọn tuyến" })}
                  />
                  {searchBar(
                    variantSearch,
                    setVariantSearch,
                    t("network.searchVariantStops", { fallback: "Tìm mã hoặc tên điểm trên tuyến" }),
                  )}
                  <Table<NetworkVariantStop>
                    rowKey={(row) => `${row.seqNo}-${row.stopCode}`}
                    loading={loading}
                    dataSource={variantStops}
                    pagination={paginationOf(variantPage, variantSize, variantTotal, (p, s) => {
                      setVariantPage(p)
                      setVariantSize(s)
                    })}
                    columns={[
                      {
                        title: t("network.colSeq", { fallback: "Seq" }),
                        dataIndex: "seqNo",
                      },
                      {
                        title: t("network.colStopCode", { fallback: "Mã điểm" }),
                        dataIndex: "stopCode",
                      },
                      {
                        title: t("network.colStopName", { fallback: "Tên điểm" }),
                        dataIndex: "stopName",
                      },
                      {
                        title: t("network.colCumM", { fallback: "Cự ly tích lũy (m)" }),
                        dataIndex: "cumulativeDistanceM",
                      },
                      {
                        title: t("network.colZone", { fallback: "Vùng" }),
                        dataIndex: "zoneCode",
                        render: (zone: string) => (
                          <Tag color={zone === "RING1" ? "success" : "default"}>{zone}</Tag>
                        ),
                      },
                    ]}
                  />
                </div>
              </Card>
            ),
          },
        ]}
      />

      <Drawer
        title={
          detailKind === "route"
            ? t("network.detailRouteTitle", { fallback: "Chi tiết tuyến" })
            : t("network.detailStopTitle", { fallback: "Chi tiết điểm dừng" })
        }
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        width={400}
        destroyOnClose
      >
        {detailLoading ? (
          <p className="text-text-muted">{t("common.loading", { fallback: "Đang tải..." })}</p>
        ) : null}
        {detailError ? <Alert type="error" showIcon message={detailError} className="mb-4" /> : null}
        {routeDetail ? (
          <Descriptions column={1} size="small" bordered>
            <Descriptions.Item label={t("network.colRouteCode", { fallback: "Mã tuyến" })}>
              {routeDetail.routeCode}
            </Descriptions.Item>
            <Descriptions.Item label={t("network.colRouteName", { fallback: "Tên tuyến" })}>
              {routeDetail.routeName}
            </Descriptions.Item>
            <Descriptions.Item label={t("network.colOrg", { fallback: "Tổ chức" })}>
              {routeDetail.organizationCode} (id {routeDetail.organizationId})
            </Descriptions.Item>
            <Descriptions.Item label={t("network.colMode", { fallback: "Mode" })}>
              {routeDetail.modeId}
            </Descriptions.Item>
            <Descriptions.Item label={t("network.colSubsidized", { fallback: "Trợ giá" })}>
              {routeDetail.isSubsidized
                ? t("network.subsidizedYes", { fallback: "Có" })
                : t("network.subsidizedNo", { fallback: "Không" })}
            </Descriptions.Item>
            <Descriptions.Item label={t("network.colStatus", { fallback: "Trạng thái" })}>
              {routeDetail.status}
            </Descriptions.Item>
          </Descriptions>
        ) : null}
        {stopDetail ? (
          <Descriptions column={1} size="small" bordered>
            <Descriptions.Item label={t("network.colStopCode", { fallback: "Mã điểm" })}>
              {stopDetail.stopCode}
            </Descriptions.Item>
            <Descriptions.Item label={t("network.colStopName", { fallback: "Tên điểm" })}>
              {stopDetail.stopName}
            </Descriptions.Item>
            <Descriptions.Item label={t("network.colZone", { fallback: "Vùng" })}>
              <Tag color={stopDetail.zoneCode === "RING1" ? "success" : "default"}>
                {stopDetail.zoneCode}
              </Tag>
            </Descriptions.Item>
            <Descriptions.Item label={t("network.colStatus", { fallback: "Trạng thái" })}>
              {stopDetail.status}
            </Descriptions.Item>
          </Descriptions>
        ) : null}
      </Drawer>
    </div>
  )
}
