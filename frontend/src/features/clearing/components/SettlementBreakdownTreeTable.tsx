"use client";

import React, { useState, useMemo } from "react";
import { Table, Tag, Input, Select, Button, Empty } from "antd";
import type { TableColumnsType } from "antd";
import {
  SearchOutlined,
  ReloadOutlined,
  FilterOutlined,
} from "@ant-design/icons";
import type { SettlementLine } from "../../../types/clearing";
import {
  formatMoneyVnd,
  formatDistanceKm,
  resolveRouteDisplayName,
} from "../lib/clearingFormat";
import {
  lineDistanceKm,
  riderSummary,
  mergeRiders,
  sumKnown,
  lineDistanceM,
  kmFromMetres,
} from "../lib/lineMetrics";
import type { RiderSummary } from "../lib/lineMetrics";
import { PrintReportButton } from "./PrintReportButton";
import { buildBreakdownReportDoc } from "../lib/runReportDocs";
import { useTranslation } from "../../../lib/i18n/i18nContext";

const PAGE_SIZE_OPTIONS = ["5", "10", "20", "50", "100"];
const DEFAULT_PAGE_SIZE = 5;
const MIN_PAGE_SIZE = Number(PAGE_SIZE_OPTIONS[0]);
const MAX_OWNER_NAMES = 3; // names listed on a ticket row before "and N others"

// A line belongs to the scoped organization (all lines when the table is not scoped). Shared by the table and the ticket count.
function isLineInScope(
  line: SettlementLine,
  isScoped: boolean,
  normalizedScopedOrg: string,
): boolean {
  if (!isScoped) return true;
  const lineOrg = (line.organizationCode || "").toUpperCase();
  if (lineOrg && lineOrg === normalizedScopedOrg) return true;

  const isMetroScope = normalizedScopedOrg.includes("METRO");
  if (isMetroScope) {
    return (
      lineOrg === "METRO" ||
      line.routeCode === "2A" ||
      line.routeId === 20 ||
      Boolean(line.routeName && line.routeName.toLowerCase().includes("metro"))
    );
  }
  return (
    lineOrg === "TRANSERCO" ||
    line.routeCode === "01" ||
    line.routeCode === "02" ||
    Boolean(
      line.routeName && line.routeName.toLowerCase().includes("bác cổ"),
    ) ||
    Boolean(line.routeName && line.routeName.toLowerCase().includes("gia lâm"))
  );
}

// The ticket code a line is grouped under: the API ticket number, else one made from the allocation or the ride date.
function ticketCodeOf(line: SettlementLine, idx: number): string {
  const code = line.ticketNo || line.ticketCode;
  if (code) return code;
  if (line.sourcePassAllocationId) {
    return `TK-${line.sourcePassAllocationId.slice(0, 8).toUpperCase()}`;
  }
  if (line.sourceRideBusinessDate) {
    return `VL-${line.sourceRideBusinessDate.replace(/-/g, "").slice(2)}`;
  }
  return `LN-${line.settlementLineId ?? idx + 1}`;
}

// The kind a line is shown and filtered under: single ride, direct pass, free ticket (also the Ring 1 waiver), or a pass by its product.
function ticketKindOf(line: SettlementLine): string {
  switch (line.revenueClass) {
    case "SINGLE_RIDE":
      return "SINGLE_RIDE";
    case "PASS_DIRECT":
      return "PASS_DIRECT";
    case "FREE_IMPUTED":
    case "RING1_SUBSIDY":
      return "FREE_IMPUTED";
    default:
      if (line.ticketProductCode === "MULTI_DAY") return "DAY_PASS";
      if (line.ticketProductCode === "MULTI_WEEK") return "WEEK_PASS";
      return "PASS_PRORATA";
  }
}

/**
 * The number of root ticket rows the table shows for these lines, the same figure as "N vé gốc được thanh quyết toán" at the foot of
 * the table: one per ticket code, a day of single rides counting as one (UNI-99-ui SPECS §1C, "Tổng số vé").
 */
export function countRootTickets(
  lines: SettlementLine[],
  scopedOrgCode?: string,
): number {
  const normalizedScopedOrg = (scopedOrgCode || "").toUpperCase();
  const isScoped = Boolean(normalizedScopedOrg);
  return new Set(
    lines
      .filter((line) => isLineInScope(line, isScoped, normalizedScopedOrg))
      .map((line, idx) => ticketCodeOf(line, idx)),
  ).size;
}

export interface SettlementBreakdownTreeTableProps {
  lines?: SettlementLine[];
  scopedOrgCode?: string;
  scopedOrgName?: string;
  title?: React.ReactNode;
  subtitle?: React.ReactNode;
  extraActions?: React.ReactNode;
  showOperatorFilter?: boolean;
  showRouteFilter?: boolean;
  /** Hiện nút in báo cáo ở đầu bảng; mặc định có, màn sao kê đơn vị tắt vì đã có nút in của cả sao kê (UNI-99-ui §1G). */
  showPrintButton?: boolean;
  emptyDescription?: string;
}

export interface TreeTableDetailItem {
  key: string;
  isParent: boolean;
  lineId?: number;
  ticketCode: string; // Mã vé (ticketNo đọc từ API)
  ticketName?: string; // Tên vé / Tên sản phẩm vé
  passengerName?: string; // Tên chủ sở hữu vé / Hành khách
  riders?: RiderSummary | null; // Vé lượt: tên người đi và số người chưa liệt kê (UNI-84)
  ticketType: string; // Nhãn loại vé hiển thị: "Vé tháng"
  ticketTypeCode: string; // Mã phân loại: "PASS_PRORATA" (vé tháng) | "WEEK_PASS" | "DAY_PASS" | "SINGLE_RIDE" | "PASS_DIRECT" | "FREE_IMPUTED"
  routeId?: number;
  routeCode?: string;
  routeName?: string;
  transportMode?: "BUS" | "METRO" | "MULTIMODAL";
  modeName?: string;
  orgCode?: string;
  orgName?: string;
  aiBoardings: number | null; // a_i (Số lần lên xe); null khi API không có số liệu (UNI-84)
  biDistanceKm: number | null; // b_i (Cự ly km); null khi API không có số liệu (UNI-84)
  biDistanceM: number | null; // b_i tính bằng mét, để cộng tổng không lệch do làm tròn km từng dòng (UNI-99-ui §1J)
  unitPriceModeText: string; // Đơn giá theo mode
  baseFareVnd?: number;
  perKmFareVnd?: number;
  amountVnd: number; // DT_i hoặc Số tiền trực tiếp
  fundingSource?: string;
  businessDate?: string;
  children?: TreeTableDetailItem[];
}

/**
 * Component bảng phân cấp Cha (Mã vé) - Con (Tuyến lùi vào trong) dùng chung cho:
 * 1. Tab Tính toán của Đợt quyết toán (CalculationsTab)
 * 2. Bảng Chi tiết sản lượng & doanh thu theo tuyến của Màn sao kê (StatementRouteBreakdownTable)
 *
 * Hỗ trợ đa ngôn ngữ vi/en đầy đủ thông qua useTranslation.
 */
export function SettlementBreakdownTreeTable({
  lines = [],
  scopedOrgCode,
  scopedOrgName,
  title,
  subtitle,
  extraActions,
  showOperatorFilter = true,
  showRouteFilter = true,
  showPrintButton = true,
  emptyDescription,
}: SettlementBreakdownTreeTableProps) {
  const { t } = useTranslation();

  // Filters state
  const [searchKeyword, setSearchKeyword] = useState<string>("");
  const [selectedOperator, setSelectedOperator] = useState<string>("ALL");
  const [selectedRoute, setSelectedRoute] = useState<string>("ALL");
  const [selectedTicketType, setSelectedTicketType] = useState<string>("ALL");
  const [page, setPage] = useState({ current: 1, pageSize: DEFAULT_PAGE_SIZE });

  // Đổi bộ lọc hoặc từ khóa: quay về trang 1 (UNI-99-ui SPECS §1.4)
  const changeFilter =
    <T,>(setter: (value: T) => void) =>
    (value: T) => {
      setter(value);
      setPage((prev) => ({ ...prev, current: 1 }));
    };

  // Đổi đơn vị vận hành: bỏ tuyến đang chọn vì tuyến đó có thể thuộc đơn vị khác, rồi về trang 1
  const changeOperator = (value: string) => {
    setSelectedOperator(value);
    setSelectedRoute("ALL");
    setPage((prev) => ({ ...prev, current: 1 }));
  };

  // Lật trang hoặc đổi cỡ trang; đổi cỡ trang thì về trang 1 (UNI-99-ui SPECS §1.2, §1.3)
  const changePage = (current: number, pageSize: number) => {
    setPage((prev) => ({
      current: pageSize === prev.pageSize ? current : 1,
      pageSize,
    }));
  };

  const normalizedScopedOrg = (scopedOrgCode || "").toUpperCase();
  const isScoped = Boolean(normalizedScopedOrg);

  // Build hierarchical Tree Data directly from API lines
  const treeItems: TreeTableDetailItem[] = useMemo(() => {
    if (!lines || lines.length === 0) {
      return [];
    }

    // Filter by scoped organization if provided
    const sourceLines = lines.filter((line) =>
      isLineInScope(line, isScoped, normalizedScopedOrg),
    );

    if (sourceLines.length === 0) {
      return [];
    }

    // Transform into flat child items
    const flatItems: TreeTableDetailItem[] = sourceLines.map((line, idx) => {
      const orgCode =
        line.organizationCode ||
        (line.organizationId === 1 ? "TRANSERCO" : "METRO");
      const isMetro =
        orgCode === "METRO" ||
        (line.routeName && line.routeName.toLowerCase().includes("metro")) ||
        line.routeId === 20 ||
        line.routeId === 2;

      const routeResolved = resolveRouteDisplayName({
        routeName: line.routeName,
        routeCode: line.routeCode,
        routeId: line.routeId,
        orgCode,
        orgName: line.organizationName || scopedOrgName,
      });

      // Đọc Mã vé từ API (ticketNo hoặc ticketCode)
      const ticketCode = ticketCodeOf(line, idx);

      let ticketType = t("clearing.ticketPassProrata", {
        fallback: "Vé tháng",
      });
      const ticketTypeCode = ticketKindOf(line);
      const isSingleRide = ticketTypeCode === "SINGLE_RIDE";

      if (isSingleRide) {
        ticketType = t("clearing.ticketSingleRide", { fallback: "Vé lượt" });
      } else if (ticketTypeCode === "PASS_DIRECT") {
        ticketType = t("clearing.ticketSingleRoutePass", {
          fallback: "Vé tháng một tuyến",
        });
      } else if (ticketTypeCode === "DAY_PASS") {
        ticketType = t("clearing.ticketDayPass", { fallback: "Vé ngày" });
      } else if (ticketTypeCode === "WEEK_PASS") {
        ticketType = t("clearing.ticketWeekPass", { fallback: "Vé tuần" });
      } else if (ticketTypeCode === "FREE_IMPUTED") {
        ticketType = t("clearing.ticketFreeRide", { fallback: "Vé miễn phí" });
      }

      const baseFareVnd = isMetro ? 8000 : 3000;
      const perKmFareVnd = isMetro ? 850 : 450;
      const defaultModeText = isSingleRide
        ? isMetro
          ? "Vé lượt Metro (theo chặng)"
          : "Vé lượt Bus (theo tuyến)"
        : isMetro
          ? "Metro: 8.000đ + 850đ/km"
          : "Bus: 3.000đ + 450đ/km";
      const unitPriceModeText = line.unitPriceModeText || defaultModeText;

      const aiBoardings = line.aiBoardings ?? null;
      const biDistanceKm = lineDistanceKm(line);
      const biDistanceM = lineDistanceM(line);

      const passengerName =
        line.passengerName ||
        (isSingleRide
          ? t("clearing.guestPassenger", { fallback: "Khách vé lượt" })
          : "Hành khách UniPass");

      return {
        key: `child-${line.settlementLineId ?? idx}`,
        isParent: false,
        lineId: line.settlementLineId,
        ticketCode,
        ticketName: line.ticketName,
        passengerName,
        riders: riderSummary(line),
        ticketType,
        ticketTypeCode,
        routeId: line.routeId,
        routeCode:
          line.routeCode || routeResolved.routeCode || (isMetro ? "2A" : "01"),
        routeName: line.routeName || routeResolved.displayName,
        transportMode: isMetro ? "METRO" : "BUS",
        modeName: isMetro ? "Đường sắt đô thị (Metro)" : "Xe buýt đô thị (Bus)",
        orgCode,
        orgName:
          line.organizationName ||
          scopedOrgName ||
          (isMetro ? "Hà Nội Metro" : "Transerco"),
        aiBoardings,
        biDistanceKm,
        biDistanceM,
        unitPriceModeText,
        baseFareVnd,
        perKmFareVnd,
        amountVnd: line.amountVnd ?? 0,
        fundingSource: line.fundingSource,
        businessDate: line.sourceRideBusinessDate,
      };
    });

    // Group items by ticketCode into Parent -> Children hierarchy
    const groupMap = new Map<string, TreeTableDetailItem[]>();
    flatItems.forEach((item) => {
      const code = item.ticketCode;
      if (!groupMap.has(code)) {
        groupMap.set(code, []);
      }
      groupMap.get(code)!.push(item);
    });

    const result: TreeTableDetailItem[] = [];
    groupMap.forEach((children, ticketCode) => {
      const first = children[0];
      const totalAmount = children.reduce((acc, c) => acc + c.amountVnd, 0);
      const totalAi = sumKnown(children.map((c) => c.aiBoardings));
      const totalBiM = sumKnown(children.map((c) => c.biDistanceM));
      const totalBi = kmFromMetres(totalBiM);

      const orgNames = Array.from(
        new Set(children.map((c) => c.orgName).filter(Boolean)),
      );
      const orgCodeDisplay = orgNames.length > 1 ? "MULTI_ORG" : first.orgCode;
      const orgNameDisplay =
        orgNames.length > 1
          ? t("clearing.multimodalBusMetro", {
              fallback: "Liên thông đa đơn vị (Metro + Bus)",
            })
          : first.orgName;

      const modes = Array.from(
        new Set(children.map((c) => c.transportMode).filter(Boolean)),
      );
      const isMultimodal = modes.length > 1;
      const modeText = isMultimodal
        ? t("clearing.multimodalBusMetro", {
            fallback: "Đa phương thức (Bus + Metro)",
          })
        : first.unitPriceModeText;

      const routeNameDisplay = isScoped
        ? t("clearing.routesUnitCount", {
            count: children.length,
            fallback: `${children.length} tuyến của đơn vị`,
          })
        : t("clearing.routesCount", {
            count: children.length,
            fallback: `${children.length} tuyến vận hành`,
          });

      result.push({
        key: `parent-${ticketCode}`,
        isParent: true,
        ticketCode,
        ticketName: first.ticketName,
        passengerName: first.passengerName,
        riders:
          first.ticketTypeCode === "SINGLE_RIDE"
            ? mergeRiders(children.map((c) => c.riders ?? null))
            : null,
        ticketType: first.ticketType,
        ticketTypeCode: first.ticketTypeCode,
        routeName: routeNameDisplay,
        transportMode: isMultimodal ? "MULTIMODAL" : first.transportMode,
        modeName: isMultimodal
          ? t("clearing.multimodal", { fallback: "Đa phương thức" })
          : first.modeName,
        orgCode: orgCodeDisplay,
        orgName: orgNameDisplay,
        aiBoardings: totalAi,
        biDistanceKm: totalBi,
        biDistanceM: totalBiM,
        unitPriceModeText: modeText,
        amountVnd: totalAmount,
        children,
      });
    });

    return result;
  }, [lines, isScoped, normalizedScopedOrg, scopedOrgName, t]);

  // Filter options for Operator (when not scoped)
  const operatorOptions = useMemo(() => {
    const map = new Map<string, string>();
    treeItems.forEach((p) => {
      p.children?.forEach((c) => {
        if (c.orgCode && c.orgName) {
          map.set(c.orgCode, c.orgName);
        }
      });
    });
    return [
      {
        value: "ALL",
        label: t("clearing.allOperators", {
          fallback: "Tất cả đơn vị vận hành",
        }),
      },
      ...Array.from(map.entries()).map(([code, name]) => ({
        value: code,
        label: `${name} (${code})`,
      })),
    ];
  }, [treeItems, t]);

  // Filter options for Routes
  const routeOptions = useMemo(() => {
    const map = new Map<string, string>();
    const onlyOperator =
      !isScoped && showOperatorFilter && selectedOperator !== "ALL"
        ? selectedOperator
        : null;
    treeItems.forEach((p) => {
      p.children?.forEach((c) => {
        if (onlyOperator && c.orgCode !== onlyOperator) return;
        if (c.routeCode && c.routeName) {
          map.set(c.routeCode, c.routeName);
        }
      });
    });
    return [
      {
        value: "ALL",
        label: isScoped
          ? t("clearing.allUnitRoutes", { fallback: "Tất cả tuyến của đơn vị" })
          : t("clearing.allRoutes", { fallback: "Tất cả tuyến vận hành" }),
      },
      ...Array.from(map.entries()).map(([code, name]) => ({
        value: code,
        label: `Tuyến ${code} (${name})`,
      })),
    ];
  }, [treeItems, isScoped, showOperatorFilter, selectedOperator, t]);

  // Filter options for Ticket Types
  const ticketTypeOptions = useMemo(() => {
    const map = new Map<string, string>();
    treeItems.forEach((p) => {
      map.set(p.ticketTypeCode, p.ticketType);
    });
    return [
      {
        value: "ALL",
        label: t("clearing.allTicketTypes", { fallback: "Tất cả loại vé" }),
      },
      ...Array.from(map.entries()).map(([code, label]) => ({
        value: code,
        label,
      })),
    ];
  }, [treeItems, t]);

  // Filtered Tree Items
  const filteredTreeItems = useMemo((): TreeTableDetailItem[] => {
    const result: TreeTableDetailItem[] = [];

    treeItems.forEach((parent) => {
      const matchingChildren = (parent.children || []).filter((child) => {
        if (searchKeyword.trim()) {
          const kw = searchKeyword.trim().toLowerCase();
          const matchKw =
            parent.ticketCode.toLowerCase().includes(kw) ||
            parent.ticketType.toLowerCase().includes(kw) ||
            Boolean(
              parent.passengerName &&
              parent.passengerName.toLowerCase().includes(kw),
            ) ||
            Boolean(
              parent.ticketName && parent.ticketName.toLowerCase().includes(kw),
            ) ||
            Boolean(
              child.passengerName &&
              child.passengerName.toLowerCase().includes(kw),
            ) ||
            Boolean(
              child.riders?.names.some((name) =>
                name.toLowerCase().includes(kw),
              ),
            ) ||
            Boolean(
              child.routeName && child.routeName.toLowerCase().includes(kw),
            ) ||
            Boolean(
              child.routeCode && child.routeCode.toLowerCase().includes(kw),
            ) ||
            Boolean(
              child.orgName && child.orgName.toLowerCase().includes(kw),
            ) ||
            Boolean(child.orgCode && child.orgCode.toLowerCase().includes(kw));
          if (!matchKw) return false;
        }

        if (
          !isScoped &&
          showOperatorFilter &&
          selectedOperator !== "ALL" &&
          child.orgCode !== selectedOperator
        ) {
          return false;
        }

        if (
          showRouteFilter &&
          selectedRoute !== "ALL" &&
          child.routeCode !== selectedRoute
        ) {
          return false;
        }

        if (
          selectedTicketType !== "ALL" &&
          parent.ticketTypeCode !== selectedTicketType
        ) {
          return false;
        }

        return true;
      });

      if (matchingChildren.length > 0) {
        const totalAmount = matchingChildren.reduce(
          (acc, c) => acc + c.amountVnd,
          0,
        );
        const totalAi = sumKnown(matchingChildren.map((c) => c.aiBoardings));
        const totalBiM = sumKnown(matchingChildren.map((c) => c.biDistanceM));
        const totalBi = kmFromMetres(totalBiM);

        const routeNameDisplay = isScoped
          ? t("clearing.routesUnitCount", {
              count: matchingChildren.length,
              fallback: `${matchingChildren.length} tuyến của đơn vị`,
            })
          : t("clearing.routesCount", {
              count: matchingChildren.length,
              fallback: `${matchingChildren.length} tuyến vận hành`,
            });

        result.push({
          ...parent,
          amountVnd: totalAmount,
          aiBoardings: totalAi,
          biDistanceKm: totalBi,
          biDistanceM: totalBiM,
          routeName: routeNameDisplay,
          children: matchingChildren,
        });
      }
    });

    return result;
  }, [
    treeItems,
    searchKeyword,
    selectedOperator,
    selectedRoute,
    selectedTicketType,
    isScoped,
    showOperatorFilter,
    showRouteFilter,
    t,
  ]);

  // Summary calculations
  const totalBoardings = sumKnown(filteredTreeItems.map((p) => p.aiBoardings));
  const totalDistance = kmFromMetres(
    sumKnown(filteredTreeItems.map((p) => p.biDistanceM)),
  );
  const totalAmount = filteredTreeItems.reduce(
    (acc, p) => acc + p.amountVnd,
    0,
  );

  // Columns definition
  const columns: TableColumnsType<TreeTableDetailItem> = [
    {
      title: t("clearing.colTicketNo", { fallback: "Mã vé" }),
      key: "ticket",
      width: 190,
      render: (_, record) => {
        if (record.isParent) {
          return (
            <div className="space-y-1">
              <span className="font-mono text-xs font-bold text-blue-900 bg-blue-50 border border-blue-200 px-2 py-0.5 rounded shadow-2xs">
                {record.ticketCode}
              </span>
            </div>
          );
        }
        return (
          <div className="flex items-center gap-1.5 text-slate-400 pl-4">
            <span className="text-slate-400 font-mono text-xs">└─</span>
            <span className="text-[11px] text-text-muted italic">
              {t("clearing.childTraveledRoute", { fallback: "Tuyến đi" })}
            </span>
          </div>
        );
      },
    },
    {
      title: t("clearing.colPassengerName", { fallback: "Chủ sở hữu vé" }),
      key: "passengerName",
      width: 170,
      render: (_, record) => {
        // The owner shows once, on the ticket row; the route lines under it show a dash like a monthly ticket.
        if (!record.isParent) {
          return <span className="text-text-muted text-xs pl-2">—</span>;
        }
        const isSingle = record.ticketTypeCode === "SINGLE_RIDE";
        const riders = record.riders;
        if (
          isSingle &&
          riders &&
          (riders.names.length > 0 || riders.others > 0)
        ) {
          const shown = riders.names.slice(0, MAX_OWNER_NAMES);
          const more = riders.names.length - shown.length + riders.others;
          return (
            <div>
              <div className="font-semibold text-xs text-slate-800">
                {shown.length > 0
                  ? shown.join(", ")
                  : t("clearing.guestRider", { fallback: "Khách vãng lai" })}
              </div>
              <div className="text-[10px] text-text-muted">
                {more > 0
                  ? t("clearing.andOtherRiders", {
                      count: more,
                      fallback: `và ${more} người khác`,
                    })
                  : t("clearing.registeredOwner", {
                      fallback: "Chủ thẻ định danh",
                    })}
              </div>
            </div>
          );
        }
        return (
          <div>
            <div className="font-semibold text-xs text-slate-800">
              {record.passengerName ||
                (isSingle
                  ? t("clearing.guestPassenger", {
                      fallback: "Khách vé lượt",
                    })
                  : "Hành khách UniPass")}
            </div>
            <div className="text-[10px] text-text-muted">
              {isSingle
                ? t("clearing.guestPassenger", {
                    fallback: "Khách vãng lai / lượt",
                  })
                : t("clearing.registeredOwner", {
                    fallback: "Chủ thẻ định danh",
                  })}
            </div>
          </div>
        );
      },
    },
    {
      title: t("clearing.colTicketType", { fallback: "Cơ chế & Loại vé" }),
      key: "ticketType",
      width: 200,
      render: (_, record) => {
        if (!record.isParent) {
          return <span className="text-text-muted text-xs pl-2">—</span>;
        }

        const isSingle = record.ticketTypeCode === "SINGLE_RIDE";
        const isPassProrata =
          record.ticketTypeCode === "PASS_PRORATA" ||
          record.ticketTypeCode === "WEEK_PASS" ||
          record.ticketTypeCode === "DAY_PASS";

        if (isSingle) {
          return (
            <div className="space-y-0.5">
              <Tag
                color="emerald"
                className="!text-xs !font-bold !px-2 !py-0.5 !m-0"
              >
                {t("clearing.singleRideDirectTag", {
                  fallback: "Vé lượt (Cước 100%)",
                })}
              </Tag>
              <div className="text-[10px] text-emerald-700 font-medium">
                {t("clearing.singleRideDirectNote", {
                  fallback: "• Trực tiếp, không chia DTi",
                })}
              </div>
            </div>
          );
        }

        if (isPassProrata) {
          return (
            <div className="space-y-0.5">
              <Tag
                color="blue"
                className="!text-xs !font-bold !px-2 !py-0.5 !m-0"
              >
                {record.ticketType}
              </Tag>
              <Tag
                color="warning"
                className="!text-[10px] !font-semibold !m-0 !px-1.5 !py-0"
              >
                {t("clearing.prorataNote", {
                  fallback: "Phân bổ theo tỷ trọng DTi",
                })}
              </Tag>
            </div>
          );
        }

        let tagColor = "blue";
        if (record.ticketTypeCode === "DAY_PASS") tagColor = "gold";
        if (record.ticketTypeCode === "WEEK_PASS") tagColor = "geekblue";
        if (record.ticketTypeCode === "FREE_IMPUTED") tagColor = "purple";
        if (record.ticketTypeCode === "PASS_DIRECT") tagColor = "cyan";

        return (
          <div className="space-y-0.5">
            <Tag
              color={tagColor}
              className="!text-xs !font-bold !px-2 !py-0.5 !m-0"
            >
              {record.ticketType}
            </Tag>
            {record.ticketTypeCode === "FREE_IMPUTED" && (
              <div className="text-[10px] text-purple-700 font-medium">
                {t("clearing.ticketSubsidizedNote", {
                  fallback: "• Ngân sách cấp bù trợ giá",
                })}
              </div>
            )}
          </div>
        );
      },
    },
    {
      title: t("clearing.colTraveledRoute", { fallback: "Đã đi tuyến" }),
      key: "route",
      width: 240,
      render: (_, record) => {
        if (record.isParent) {
          return (
            <Tag
              color="geekblue"
              className="!text-xs !font-semibold !px-2 !py-0.5 !m-0"
            >
              {record.routeName}
            </Tag>
          );
        }

        const isMetro = record.transportMode === "METRO";
        return (
          <div className="space-y-1 pl-3 border-l-2 border-slate-200">
            <div className="flex items-center gap-1.5">
              <span className="font-mono text-xs font-bold px-1.5 py-0.2 rounded bg-surface-muted border border-border text-text">
                Tuyến {record.routeCode}
              </span>
              <Tag
                color={isMetro ? "purple" : "orange"}
                className="!text-[10px] !font-bold !px-1.5 !py-0 !m-0"
              >
                {isMetro ? "Metro" : "Bus"}
              </Tag>
            </div>
            <div className="font-medium text-text text-xs leading-snug">
              {record.routeName}
            </div>
          </div>
        );
      },
    },
    {
      title: t("clearing.colOperator", { fallback: "Đơn vị vận hành" }),
      key: "operator",
      width: 210,
      render: (_, record) => {
        if (record.isParent) {
          return (
            <div className="text-xs font-semibold text-text-secondary truncate">
              {record.orgName}
            </div>
          );
        }

        const isMetro = record.transportMode === "METRO";
        return (
          <div className="flex items-center gap-2 pl-3">
            <div
              className={`w-6 h-6 rounded-full flex items-center justify-center text-[10px] font-bold flex-shrink-0 ${
                isMetro
                  ? "bg-purple-100 text-purple-700"
                  : "bg-amber-100 text-amber-700"
              }`}
            >
              {record.orgCode?.charAt(0) || "O"}
            </div>
            <div className="min-w-0">
              <div className="text-xs font-medium text-text truncate">
                {record.orgName}
              </div>
              <div className="text-[10px] text-text-muted font-mono">
                Mã: {record.orgCode}
              </div>
            </div>
          </div>
        );
      },
    },
    {
      title: t("clearing.colAi", { fallback: "aᵢ (Số lần lên xe)" }),
      dataIndex: "aiBoardings",
      key: "aiBoardings",
      align: "right",
      width: 130,
      sorter: (a, b) => (a.aiBoardings ?? -1) - (b.aiBoardings ?? -1),
      render: (val: number | null, record) => {
        if (val === null) {
          return <div className="text-text-muted text-xs">—</div>;
        }
        if (record.isParent) {
          return (
            <div className="font-bold text-text text-sm">
              {val.toLocaleString("vi-VN")}{" "}
              <span className="text-xs text-text-muted font-normal">
                {t("clearing.unitTrips", { fallback: "lượt" })}
              </span>
            </div>
          );
        }
        return (
          <div className="text-text text-xs">
            {val.toLocaleString("vi-VN")}{" "}
            <span className="text-[11px] text-text-muted font-normal">
              {t("clearing.unitTrips", { fallback: "lượt" })}
            </span>
          </div>
        );
      },
    },
    {
      title: t("clearing.colBi", { fallback: "bᵢ (Cự ly)" }),
      dataIndex: "biDistanceKm",
      key: "biDistanceKm",
      align: "right",
      width: 110,
      sorter: (a, b) => (a.biDistanceKm ?? -1) - (b.biDistanceKm ?? -1),
      render: (val: number | null, record) => {
        if (val === null) {
          return <div className="text-text-muted text-xs">—</div>;
        }
        if (record.isParent) {
          return (
            <div className="font-bold text-text text-sm">
              {formatDistanceKm(val)}
            </div>
          );
        }
        return <div className="text-text text-xs">{formatDistanceKm(val)}</div>;
      },
    },
    {
      title: t("clearing.colModeUnitPrice", { fallback: "Đơn giá theo mode" }),
      key: "unitPriceMode",
      width: 190,
      render: (_, record) => {
        const isSingle = record.ticketTypeCode === "SINGLE_RIDE";

        if (record.isParent) {
          return (
            <Tag
              color={isSingle ? "emerald" : "default"}
              className="!text-xs !font-medium !m-0"
            >
              {record.unitPriceModeText}
            </Tag>
          );
        }

        const isMetro = record.transportMode === "METRO";
        return (
          <div className="space-y-0.5 pl-2">
            <Tag
              color={isSingle ? "emerald" : isMetro ? "purple" : "orange"}
              className="!text-xs !font-semibold !px-2 !py-0.5 !m-0"
            >
              {record.unitPriceModeText}
            </Tag>
            {record.baseFareVnd && (
              <div className="text-[10px] text-text-muted">
                {t("clearing.gateOpenFare", { fallback: "Mở cửa" })}{" "}
                {formatMoneyVnd(record.baseFareVnd)} •{" "}
                {formatMoneyVnd(record.perKmFareVnd)}/km
              </div>
            )}
          </div>
        );
      },
    },
    {
      title: t("clearing.colAllocatedAmount", {
        fallback: "Số tiền quyết toán (VND)",
      }),
      dataIndex: "amountVnd",
      key: "amountVnd",
      align: "right",
      width: 180,
      sorter: (a, b) => a.amountVnd - b.amountVnd,
      defaultSortOrder: "descend",
      render: (val: number, record) => {
        const isSingle = record.ticketTypeCode === "SINGLE_RIDE";

        if (record.isParent) {
          return (
            <div>
              <span
                className={`font-extrabold text-sm ${
                  isSingle ? "text-emerald-700" : "text-primary"
                }`}
              >
                {formatMoneyVnd(val)}
              </span>
              <div className="text-[10px] font-medium">
                {isSingle ? (
                  <span className="text-emerald-700 bg-emerald-50 px-1 py-0.2 rounded border border-emerald-200">
                    {t("clearing.directFullFare", {
                      fallback: "100% cước trực tiếp",
                    })}
                  </span>
                ) : (
                  <span className="text-blue-700 bg-blue-50 px-1 py-0.2 rounded border border-blue-200">
                    {isScoped
                      ? t("clearing.operatorShare", {
                          fallback: "Phần ĐVVH thụ hưởng",
                        })
                      : t("clearing.ticketTotalAllocated", {
                          fallback: "Tổng phân bổ vé",
                        })}
                  </span>
                )}
              </div>
            </div>
          );
        }

        return (
          <span
            className={`font-semibold text-xs ${isSingle ? "text-emerald-700" : "text-text"}`}
          >
            {formatMoneyVnd(val)}
          </span>
        );
      },
    },
  ];

  const hasActiveFilters =
    Boolean(searchKeyword.trim()) ||
    (!isScoped && showOperatorFilter && selectedOperator !== "ALL") ||
    (showRouteFilter && selectedRoute !== "ALL") ||
    selectedTicketType !== "ALL";

  return (
    <div className="min-w-0 max-w-full space-y-4 rounded-xl border border-border bg-surface p-4 shadow-sm">
      {/* Optional Custom Header or Title */}
      {(title || extraActions) && (
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-border pb-3">
          <div>
            {typeof title === "string" ? (
              <h3 className="text-base font-bold text-text m-0">{title}</h3>
            ) : (
              title
            )}
            {subtitle && (
              <p className="text-xs text-text-muted mt-1 m-0">{subtitle}</p>
            )}
          </div>

          <div className="flex items-center gap-2 flex-wrap">
            {extraActions}
            {showPrintButton && (
              <PrintReportButton
                fileName={
                  isScoped
                    ? `Sao_ke_${scopedOrgCode}`
                    : "Chi_tiet_tinh_toan_DTi"
                }
                buildDefinition={(meta, tr) =>
                  buildBreakdownReportDoc(
                    {
                      title: isScoped
                        ? `${tr("report.operatorStatement", { fallback: "Sao kê của" })} ${scopedOrgName ?? scopedOrgCode}`
                        : tr("report.breakdownTitle", {
                            fallback:
                              "CHI TIẾT TÍNH TOÁN DOANH THU THEO VÉ VÀ TUYẾN",
                          }),
                      lines: isScoped
                        ? lines.filter(
                            (line) =>
                              (line.organizationCode || "").toUpperCase() ===
                              normalizedScopedOrg,
                          )
                        : lines,
                      meta,
                    },
                    tr,
                  )
                }
              />
            )}
          </div>
        </div>
      )}

      {/* Filter Toolbar */}
      <div className="bg-surface-muted/60 border border-border/80 rounded-lg p-3 space-y-2">
        <div className="flex items-center gap-1.5 text-xs font-bold text-text-muted mb-1">
          <FilterOutlined className="text-primary" />
          <span>
            {t("clearing.filterSectionTitle", {
              fallback: "Bộ lọc dữ liệu chi tiết theo tuyến & loại vé",
            })}
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2.5">
          {/* Search Input */}
          <div
            className={
              !isScoped && showOperatorFilter
                ? "lg:col-span-1"
                : "lg:col-span-2"
            }
          >
            <Input
              placeholder={t("clearing.searchDetailedPlaceholder", {
                fallback: "Tìm kiếm mã vé, tên vé, chủ thẻ, tên tuyến...",
              })}
              prefix={<SearchOutlined className="text-text-muted" />}
              value={searchKeyword}
              onChange={(e) => changeFilter(setSearchKeyword)(e.target.value)}
              allowClear
              size="middle"
              className="text-xs"
            />
          </div>

          {/* Operator Filter (when not scoped) */}
          {!isScoped && showOperatorFilter && (
            <div>
              <Select
                className="w-full text-xs"
                value={selectedOperator}
                onChange={changeOperator}
                options={operatorOptions}
                size="middle"
                placeholder={t("clearing.selectOperator", {
                  fallback: "Chọn đơn vị vận hành",
                })}
              />
            </div>
          )}

          {/* Route Filter */}
          {showRouteFilter && (
            <div>
              <Select
                className="w-full text-xs"
                value={selectedRoute}
                onChange={changeFilter(setSelectedRoute)}
                options={routeOptions}
                size="middle"
                placeholder={t("clearing.selectRoute", {
                  fallback: "Chọn tuyến",
                })}
              />
            </div>
          )}

          {/* Ticket Type Filter */}
          <div>
            <Select
              className="w-full text-xs"
              value={selectedTicketType}
              onChange={changeFilter(setSelectedTicketType)}
              options={ticketTypeOptions}
              size="middle"
              placeholder={t("clearing.selectTicketType", {
                fallback: "Chọn loại vé",
              })}
            />
          </div>
        </div>

        {/* Reset Filter Button if active */}
        {hasActiveFilters && (
          <div className="flex items-center justify-between pt-1">
            <span className="text-[11px] text-text-muted">
              {t("clearing.filterApplying", {
                count: filteredTreeItems.length,
                fallback: `Đang áp dụng bộ lọc (Hiển thị ${filteredTreeItems.length} vé gốc)`,
              })}
            </span>
            <Button
              size="small"
              icon={<ReloadOutlined />}
              onClick={() => {
                setSearchKeyword("");
                setSelectedOperator("ALL");
                setSelectedRoute("ALL");
                setSelectedTicketType("ALL");
                setPage((prev) => ({ ...prev, current: 1 }));
              }}
              className="text-xs"
            >
              {t("clearing.resetFilter", { fallback: "Đặt lại bộ lọc" })}
            </Button>
          </div>
        )}
      </div>

      {/* Tree Table rendering strictly from API data */}
      {filteredTreeItems.length === 0 ? (
        <Empty
          description={
            emptyDescription ||
            t("clearing.calcTableEmpty", {
              fallback:
                "Kỳ đối soát chưa có dữ liệu tính toán từ hệ thống quyết toán",
            })
          }
          className="py-12"
        />
      ) : (
        <div className="w-full min-w-0 max-w-full">
          <Table<TreeTableDetailItem>
            columns={columns}
            dataSource={filteredTreeItems}
            rowKey="key"
            pagination={{
              current: page.current,
              pageSize: page.pageSize,
              showSizeChanger: true,
              pageSizeOptions: PAGE_SIZE_OPTIONS,
              hideOnSinglePage: filteredTreeItems.length <= MIN_PAGE_SIZE,
              showTotal: (total, range) =>
                t("clearing.paginationDisplay", {
                  from: range[0],
                  to: range[1],
                  total,
                  fallback: `Hiển thị ${range[0]}–${range[1]} / ${total} kết quả`,
                }),
              onChange: changePage,
            }}
            size="middle"
            indentSize={28}
            tableLayout="fixed"
            scroll={{ x: 1720 }}
            rowClassName={(record) =>
              record.isParent
                ? "bg-slate-50/80 font-semibold hover:bg-blue-50/40 transition-colors"
                : "bg-white hover:bg-slate-50/60 transition-colors"
            }
            summary={() => (
              <Table.Summary fixed>
                <Table.Summary.Row className="bg-surface-muted font-bold text-xs">
                  <Table.Summary.Cell index={0} colSpan={5} className="!py-3">
                    <div className="flex items-center gap-2">
                      <span className="text-sm font-bold text-text">
                        {isScoped
                          ? t("clearing.totalUnitBeneficiary", {
                              fallback: "TỔNG CỘNG ĐƠN VỊ THỤ HƯỞNG",
                            })
                          : t("clearing.totalNetworkAllocated", {
                              fallback: "TỔNG CỘNG TẤT CẢ VÉ PHÂN BỔ",
                            })}
                      </span>
                      <span className="text-[11px] text-text-muted font-normal">
                        {t("clearing.ticketsCountSettled", {
                          count: filteredTreeItems.length,
                          fallback: `(${filteredTreeItems.length} vé gốc được thanh quyết toán)`,
                        })}
                      </span>
                    </div>
                  </Table.Summary.Cell>
                  <Table.Summary.Cell index={5} align="right" className="!py-3">
                    <span className="text-text font-bold text-sm">
                      {totalBoardings === null ? (
                        "—"
                      ) : (
                        <>
                          {totalBoardings.toLocaleString("vi-VN")}{" "}
                          {t("clearing.unitTrips", { fallback: "lượt" })}
                        </>
                      )}
                    </span>
                  </Table.Summary.Cell>
                  <Table.Summary.Cell index={6} align="right" className="!py-3">
                    <span className="text-text font-bold text-sm">
                      {totalDistance === null
                        ? "—"
                        : formatDistanceKm(totalDistance)}
                    </span>
                  </Table.Summary.Cell>
                  <Table.Summary.Cell index={7} className="!py-3">
                    <span className="text-text-muted text-[11px]">—</span>
                  </Table.Summary.Cell>
                  <Table.Summary.Cell index={8} align="right" className="!py-3">
                    <span className="text-primary text-base font-black">
                      {formatMoneyVnd(totalAmount)}
                    </span>
                  </Table.Summary.Cell>
                </Table.Summary.Row>
              </Table.Summary>
            )}
          />
        </div>
      )}
    </div>
  );
}
