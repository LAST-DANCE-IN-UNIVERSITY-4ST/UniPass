# Plan: UNI-99-ui — Phân trang bảng chi tiết tính toán theo vé và tuyến

Nguồn: `SPECS.md` (APPROVED, approve 1 ngày 10/12/2026).

## Framework

Next.js 16 App Router, Ant Design 6 (`frontend/`). Không đụng `server/`, `api/`, `mobile/`. Không đổi endpoint nên không có `docs/api/`. Không thêm khóa i18n, không thêm thư viện.

## Files

| File | Việc |
|---|---|
| `frontend/src/features/clearing/components/SettlementBreakdownTreeTable.tsx` | Sửa: phân trang có điều khiển |
| `frontend/tests/components/clearing/SettlementBreakdownTreeTable.test.tsx` | Mới (bước 4): test Vitest cho phân trang. Đặt trong `tests/` vì `vitest.config.ts` chỉ nhận `tests/**/*.test.{ts,tsx}` |
| `docs/overview/` trang màn Tính toán/Sao kê | Bước 4: thêm một dòng về phân trang |

## Cách làm (SPECS §1)

1. State `page` (`current`, `pageSize`), khởi tạo `{ current: 1, pageSize: 20 }` (§1.3).
2. Thay `pagination={false}` bằng `pagination` có điều khiển: `current`, `pageSize`, `total` mặc định theo số vé gốc đã lọc, `showSizeChanger`, `pageSizeOptions: ["5","10","20","50","100"]` (mặc định vẫn 20), `showTotal` dùng `clearing.paginationDisplay` (§1.2, §1.3, §1.6). `onChange` cập nhật `page`.
3. Đổi từ khóa hoặc bất kỳ bộ lọc nào, hoặc bấm "Đặt lại bộ lọc" thì `current` về 1 (§1.4). Làm bằng cách đặt lại trang trong các hàm đổi bộ lọc, không dùng effect.
4. Ẩn thanh phân trang khi số vé gốc ≤ 5 (cỡ trang nhỏ nhất), để người dùng còn đổi được cỡ trang ở bảng vừa (`hideOnSinglePage`).
5. `Table.Summary` và `totalBoardings`/`totalDistance`/`totalAmount` giữ nguyên, tính từ `filteredTreeItems` (§1.5, Q3 = A).
6. Không đổi `PrintReportButton`, cột, nhóm, sắp xếp (§2).

## Functions

| Hàm | Việc | Bám vào |
|---|---|---|
| `changeFilter(setter)(value)` trong `SettlementBreakdownTreeTable` | Gọi setter của bộ lọc rồi đặt `page.current = 1` | §1.4 |
| `changePage(current, pageSize)` | Cập nhật `page`; đổi `pageSize` thì về trang 1 | §1.2, §1.3 |

# Phần B: cột doanh thu theo loại vé ở tab Tổng quan (SPECS §1B, Q4–Q9; Kiên làm cả backend và frontend)

## Framework

Backend Spring Boot 3.4 (`server/`), frontend Next.js 16 + Ant Design (`frontend/`). Không migration, không bảng hay cột mới (chỉ đọc `tblSettlementLine`, `tblPassAllocation`, `tblPassengerTicket`, `tblTicketProduct`). Có đổi DTO nên có `docs/api/` sinh lại ở bước 4. Không thêm thư viện.

## Cách làm

Backend trả thêm 6 số nguyên VND trên mỗi sao kê của kỳ (`OperatorStatementResponse`, có trong `run.statements` mà tab Tổng quan đang đọc). Frontend chỉ hiển thị, không cộng gì ngoài dòng "Tổng cộng" của bảng.

1. Một câu truy vấn đọc `tblSettlementLine` của kỳ và phiên bản, chỉ dòng `Direction = CR`, `RevenueClass` thuộc `SINGLE_RIDE`, `PASS_DIRECT`, `PASS_PRORATA`, `FREE_IMPUTED`, `RING1_SUBSIDY`. Dòng vé thời gian nối `SourcePassAllocationId` → `tblPassAllocation` → `tblPassengerTicket` → `tblTicketProduct.DurationUnit`. Nhóm theo `OrganizationId`, `RevenueClass`, `DurationUnit`, cộng `AmountVnd` (Q4, Q5).
2. Bộ tính thuần `StatementRevenueCalculator` đổi các hàng đó thành 5 số: vé lượt = `SINGLE_RIDE`; vé ngày / tuần / tháng = `PASS_DIRECT` và `PASS_PRORATA` theo `DurationUnit` `DAY` / `WEEK` / `MONTH` (Q4, Q8); vé miễn phí = `FREE_IMPUTED` + `RING1_SUBSIDY` (Q5). Tổng doanh thu = cộng 5 số (Q9). Điều chỉnh, khấu trừ, tiền mặt không vào đây (Q6).
3. Dòng vé thời gian có `DurationUnit` khác `DAY`, `WEEK`, `MONTH` hoặc không nối được tới sản phẩm thì ném `AppException` (mã lỗi mới `STATEMENT_REVENUE_PASS_UNIT_UNKNOWN`), không bỏ qua và không đoán cột, vì bỏ qua sẽ làm tổng thiếu tiền. Spec Q8 nói chỉ có 3 loại, nên đây là lưới an toàn. **Người xem lại ở `approve ui`/`approve 4` nếu muốn xử lý khác.**
4. Mapper MapStruct nhận kết quả đó làm tham số, ghi vào 6 trường mới. Một thành phần đọc (`StatementRevenueReader`) trả `Map<organizationId, StatementRevenueBreakdown>` cho một kỳ và phiên bản; tổ chức không có dòng thì ra 0 cả 6 số, không `null`.
5. Dùng ở cả 4 chỗ gọi `toStatement` để mọi API trả sao kê đều có đủ số: `SettlementRunServiceImpl` (`listStatements`, `detailOfOrganization`, `detailOf`) và `OperatorStatementServiceImpl.getStatement`.
6. Frontend: tách bảng thành `OrgRevenueTable` (để kiểm thử được), cột: Đơn vị vận hành, Vé lượt, Vé ngày, Vé tuần, Vé tháng, Vé miễn phí, Tổng doanh thu; dòng Tổng cộng cộng từng cột. Bỏ cột Doanh thu gốc, Điều chỉnh, Trợ giá, Tổng phân bổ, Chênh lệch khỏi bảng này (Q6: người dùng liệt kê bộ cột mới đầy đủ). Biểu đồ "Phân bổ tiền giữa các bên" bên phải giữ nguyên.

## Files (phần B)

| File | Việc |
|---|---|
| `server/src/main/java/vn/unipass/domain/clearing/StatementRevenueBreakdown.java` | Mới: record 6 số `long` |
| `server/src/main/java/vn/unipass/service/calculator/StatementRevenueCalculator.java` | Mới: bộ tính thuần |
| `server/src/main/java/vn/unipass/repository/SettlementLineRepository.java` | Thêm truy vấn tổng theo tổ chức, loại doanh thu, đơn vị thời hạn vé |
| `server/src/main/java/vn/unipass/service/impl/StatementRevenueReader.java` | Mới: gọi truy vấn + bộ tính, trả bản đồ theo tổ chức |
| `server/src/main/java/vn/unipass/dto/response/clearing/OperatorStatementResponse.java` | Thêm 6 trường `@Schema` |
| `server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java` | `toStatement` nhận thêm `StatementRevenueBreakdown` |
| `server/src/main/java/vn/unipass/service/impl/SettlementRunServiceImpl.java`, `OperatorStatementServiceImpl.java` | 4 chỗ gọi `toStatement` |
| `server/src/main/java/vn/unipass/exception/ErrorCode.java` | Thêm `STATEMENT_REVENUE_PASS_UNIT_UNKNOWN` |
| `server/src/test/java/vn/unipass/service/calculator/StatementRevenueCalculatorTest.java` | Mới (bước 4) |
| `server/src/test/java/vn/unipass/scenario/StatementRevenueBreakdownScenarioTest.java` | Mới (bước 4); thư mục và nền dựng test lấy theo `OperatorStatementScenarioTest` |
| `frontend/src/types/clearing.ts` | `OperatorStatementSummary` thêm 6 trường |
| `frontend/src/features/clearing/components/OrgRevenueTable.tsx` | Mới: bảng doanh thu theo đơn vị |
| `frontend/src/features/clearing/components/tab/OverviewTab.tsx` | Dùng `OrgRevenueTable`, bỏ hàng và cột cũ của bảng này |
| `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json` | Khóa mới cho 6 tiêu đề cột |
| `frontend/tests/components/clearing/OrgRevenueTable.test.tsx` | Mới (bước 4) |
| `docs/overview/`, `docs/api/` | Bước 4 (`docs/api/` sinh bằng `node scripts/export-openapi.mjs`) |

## Functions (phần B)

| Hàm | Vào | Ra | Lỗi | Bám vào |
|---|---|---|---|---|
| `StatementRevenueCalculator.of(rows)` | danh sách `(revenueClass, durationUnit, amountVnd)` của một tổ chức | `StatementRevenueBreakdown` (5 số + tổng) | `durationUnit` lạ hoặc trống ở dòng vé thời gian → `AppException` | SPECS Q4, Q5, Q8, Q9 |
| `SettlementLineRepository.sumRevenueByOrganization(runId, runVersion)` | kỳ, phiên bản | hàng `(organizationId, revenueClass, durationUnit, sumVnd)` | không | `08` §4.9 |
| `StatementRevenueReader.ofRunVersion(runId, runVersion)` | kỳ, phiên bản | `Map<Integer, StatementRevenueBreakdown>` | như trên | Q7 |
| `OrgRevenueTable` | `statements` | bảng 7 cột + dòng Tổng cộng | không | SPECS §1B |

# Phần C: màn Chi tiết sao kê của đơn vị (SPECS §1C, Q10–Q12; Kiên làm cả backend và frontend)

## Framework

Như phần B. Không migration, không bảng hay cột mới. Có thêm một trường vào API chi tiết sao kê nên `docs/api/` sinh lại ở bước 4.

## Cách làm

1. **Doanh thu theo loại vé của đơn vị (Q10).** `StatementDetailResponse.statement` đã mang 6 số từ phần B. Màn dùng lại `OrgRevenueTable` với đúng một sao kê (`[statement]`), không viết bảng thứ hai. Thêm prop `showTotalRow` (mặc định bật) để màn này tắt dòng "Tổng cộng", vì chỉ có một dòng. Không đổi backend cho mục này.
2. **Thống kê theo tuyến (Q11).** Backend thêm `routeTotals` vào `StatementDetailResponse`: mỗi tuyến có aᵢ (số lượt), bᵢ (cự ly m và km) và tổng tiền. Lấy từ các dòng đã làm giàu của sao kê (`SettlementLineEnricher`), chỉ dòng `Direction = CR` thuộc 5 loại doanh thu (vé lượt, `PASS_DIRECT`, `PASS_PRORATA`, `FREE_IMPUTED`, `RING1_SUBSIDY`), cộng theo `routeId`. Dòng không có số lượt hoặc cự ly (trợ giá miễn phí, Vành đai 1) cộng 0 (Q11: "hiện 0"). Tiền của tuyến = tổng các dòng của tuyến, nên tổng các tuyến bằng "Tổng doanh thu" ở mục 1. Sắp theo `routeId` tăng dần, như `routeItems`.
3. Dòng không gắn tuyến (`routeId` trống) vẫn được cộng vào một nhóm riêng (`routeId` trống), không bị bỏ để tổng không thiếu tiền. Với 5 loại doanh thu hiện nay mọi dòng đều có tuyến, nên đây là lưới an toàn. Frontend ghi nhóm này là "Chưa gắn tuyến".
4. Frontend: component mới `RouteTotalsTable` (cột Tuyến, aᵢ, bᵢ, Số tiền (VND), dòng Tổng cộng cộng các cột hiển thị). Màn `StatementDetailScreen` xếp từ trên xuống: bốn thẻ tổng (giữ), khối "Doanh thu theo loại vé" (`OrgRevenueTable`), khối "Thống kê theo tuyến" (`RouteTotalsTable`), rồi `StatementRouteBreakdownTable` (giữ nguyên, Q12). Chỉ hiển thị, không tính tiền.

## Files (phần C)

| File | Việc |
|---|---|
| `server/src/main/java/vn/unipass/domain/clearing/StatementRouteTotal.java` | Mới: record một tuyến (`routeId`, `routeCode`, `routeName`, `boardingsCount`, `totalDistanceM`, `totalDistanceKm`, `amountVnd`) |
| `server/src/main/java/vn/unipass/service/calculator/StatementRouteTotalCalculator.java` | Mới: cộng dòng theo tuyến, thuần |
| `server/src/main/java/vn/unipass/dto/response/clearing/StatementRouteTotalResponse.java` | Mới: DTO một tuyến, có `@Schema` |
| `server/src/main/java/vn/unipass/dto/response/clearing/StatementDetailResponse.java` | Thêm `routeTotals` |
| `server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java` | Thêm `toRouteTotal` (MapStruct) |
| `server/src/main/java/vn/unipass/service/impl/OperatorStatementServiceImpl.java` | `getStatement` dựng `routeTotals` từ `lineResponses` |
| `server/src/test/java/vn/unipass/service/calculator/StatementRouteTotalCalculatorTest.java` | Mới (bước 4) |
| `server/src/test/java/vn/unipass/scenario/StatementRevenueBreakdownScenarioTest.java` | Thêm ca cho `routeTotals` (cùng file với phần B, bước 4) |
| `frontend/src/types/clearing.ts` | `StatementRouteTotal`, `StatementDetailResponse.routeTotals` |
| `frontend/src/features/clearing/components/OrgRevenueTable.tsx` | Thêm prop `showTotalRow` |
| `frontend/src/features/clearing/components/RouteTotalsTable.tsx` | Mới |
| `frontend/src/features/statements/components/StatementDetailScreen.tsx` | Thêm hai khối mới, giữ phần còn lại |
| `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json` | Khóa cho hai tiêu đề khối và các cột |
| `frontend/tests/components/clearing/RouteTotalsTable.test.tsx` | Mới (bước 4) |
| `docs/overview/`, `docs/api/` | Bước 4 |

## Functions (phần C)

| Hàm | Vào | Ra | Lỗi | Bám vào |
|---|---|---|---|---|
| `StatementRouteTotalCalculator.of(lines)` | các dòng (`routeId`, `routeCode`, `routeName`, loại doanh thu, hướng, tiền, lượt, mét) | `List<StatementRouteTotal>` theo `routeId` tăng dần | không | SPECS Q11 |
| `OperatorStatementServiceImpl.getStatement` | id sao kê | thêm `routeTotals` | như cũ | §1C.2 |
| `RouteTotalsTable` | `routeTotals` | bảng 4 cột + dòng Tổng cộng | không | SPECS §1C.2 |

# Phần D: menu của ba người duyệt (SPECS §1D)

Frontend only. `frontend/src/components/layout/navConfig.ts`: thêm trường `menuExcludedRoles` cho `NavItem`; mục `statements` đặt `menuExcludedRoles` là `CLEARING_APPROVER`, `REGULATOR_APPROVER`, `FINANCE_APPROVER`; `getNavItemsForUser` bỏ mục khi mọi vai trò đang cấp mục đó đều nằm trong danh sách. `canAccessRoute` không đổi nên đường dẫn `/statements` vẫn vào được. Test: sửa U6, U7 và thêm T33–T37 trong `frontend/tests/unit/layout/navConfig.test.ts` (bước 4). Không `docs/api`.

# Phần E: bản PDF của sao kê đơn vị (SPECS §1E)

Frontend only. `frontend/src/features/clearing/lib/reportDocs.ts` (`buildStatementReportDoc`, `StatementReportInput`: bỏ `routeItems`, thêm `routeTotals`, `totalTickets`; thêm bảng "Doanh thu theo loại vé"; bảng "Thống kê theo tuyến" 5 cột), `frontend/src/features/statements/components/StatementDetailScreen.tsx` (truyền `routeTotals`, `totalTickets`, `breakdownLines`), hai file i18n (nhóm `report`). Test: sửa `tests/unit/clearing/reportDocs.test.ts`, `reportDocsUni98.test.ts` và thêm T38–T41 (bước 4). Không `docs/api`.

# Phần F: biểu đồ trên màn Chi tiết sao kê (SPECS §1F)

Frontend only, dùng `recharts` đã có. Files: `frontend/src/features/clearing/components/RevenueByKindChart.tsx` (mới, biểu đồ tròn), `RouteAmountChart.tsx` (mới, biểu đồ cột ngang, tối đa 10 tuyến), `RouteTotalsTable.tsx` (đặt biểu đồ cột dưới bảng, theo dòng đã lọc), `frontend/src/features/statements/components/StatementDetailScreen.tsx` (đặt biểu đồ tròn dưới `OrgRevenueTable`), `frontend/src/styles/tokens.css` (năm màu `--color-chart-1..5`), hai file i18n. Test (bước 4): `frontend/tests/components/clearing/RevenueByKindChart.test.tsx`, `RouteAmountChart.test.tsx`. Không `docs/api`.

## Rủi ro (phần C)

- aᵢ và bᵢ của dòng vé lượt lấy từ số liệu của `SettlementLineEnricher` theo (đơn vị, tuyến, ngày); nếu hai dòng cùng tuyến cùng ngày dùng chung một mức đó thì có thể cộng trùng. Kiểm ở bước 4 bằng test T22 và so với số của tab Tính toán; nếu lệch thì dừng và hỏi, không sửa số cho khớp.
- Khối "Thống kê theo tuyến" gồm cả dòng trợ giá miễn phí và Vành đai 1 (Q11 a), nên tiền các tuyến khác tổng ở thẻ "Tổng phân bổ" (`netPayableVnd`) nếu có điều chỉnh, và khác `routeItems`. Ghi vào overview.

## Rủi ro (phần B)

- Cột "Tổng doanh thu" có thể khác `NetPayableVnd` của sao kê (nó gồm trợ giá Vành đai 1 và không trừ điều chỉnh). Đã được người dùng chấp nhận (Q9). Ghi vào overview.
- Kiểu `Direction` dùng chuỗi `'CR'` trong SQL gốc: dùng đúng giá trị của `SettlementDirection.CR`.
- Truy vấn dùng nối trái; một dòng vé thời gian mồ côi sẽ ném lỗi (mục 3). Kiểm bằng test T14.

## Rủi ro (phần A)

- Ant Design phân trang cây theo dòng gốc, nên các tuyến con luôn đi kèm vé cha. Kiểm bằng test T2.
- Đã bỏ `defaultExpandAllRows`: các vé thu gọn khi mở, chỉ mở khi bấm "+" (SPECS §1.8, yêu cầu ở lượt xem giao diện). Test T2 phải đổi theo: mới mở chưa có dòng con, bấm "+" mới có.

## Phần G (phản hồi UI)

- `SettlementBreakdownTreeTable.tsx`: prop `showPrintButton` (mặc định true). `StatementRouteBreakdownTable.tsx`: truyền `false`.
- `RevenueByKindChart.tsx`, `RouteAmountChart.tsx`: vẽ lại bằng thành phần recharts, không đổi props, không thêm thư viện.

- Phần G (bổ sung): `RouteRevenueChart.tsx` (mới, thay `RouteTotalsTable.tsx`: vành tròn gộp tuyến nhỏ, danh sách đủ tuyến), `lib/reportCharts.ts` (mới: vành tỷ trọng và bảng thanh theo số đo), `lib/reportDocs.ts` + `lib/pdfReport.ts` (nối biểu đồ, màu series), `types/pdfmake.d.ts` (canvas rect/ellipse, dontBreakRows), `RouteAmountChart.tsx`, `RouteTotalsTable.tsx` (sắp xếp), i18n `report.chart*`, `report.unitTrips`.

### Phần I
- `features/clearing/components/tab/CalculationsTab.tsx`: bỏ hai dòng chữ, thêm khối 3 và 4; i18n `clearing.calcFree*`, `clearing.calcRing1*` (xóa `calcHierarchicalNote`, `calcTableSubtitle`).
