# Session

- Jira: UNI-99-ui
- Title: Phân trang bảng chi tiết tính toán theo vé và tuyến
- Session: 2026-12-10
- Status: plan
- Updated: 2026-12-10

## Task

Người dùng (Kiên) yêu cầu 10/12/2026: bảng chi tiết tính toán theo vé và tuyến chưa phân trang, hãy xử lý phân trang. Làm trên nhánh `feat/UNI-99`.

Xong nghĩa là: bảng ở tab Tính toán và màn Sao kê chia trang theo vé gốc, 20 vé mỗi trang (đổi 20/50/100), dòng tổng giữ tổng toàn bộ vé đã lọc.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-12-10 | 1 | analyze | `SPECS.md` viết, hỏi Jira key, page size, Q3 |
| 2026-12-10 | 1 | approve 1 | Người dùng trả lời đủ Q1 đến Q3 (Q3 = A) rồi gõ `approve 1` |
| 2026-12-10 | 1→2 | auto-advance | `approvedThrough` 0 → 1, mode auto (`docs/agent/orchestrator.md` §UniBot auto mode) |
| 2026-12-10 | 2 | plan | `PLAN.md`, `TEST.md` viết |
| 2026-12-10 | 2→3 | auto-advance | `approvedThrough` 1 → 2, mode auto |
| 2026-12-10 | 3 | implement | Sửa `SettlementBreakdownTreeTable.tsx`; `npx tsc --noEmit` không báo lỗi ở file này (còn 2 lỗi cũ trong `.next/types/validator.ts`, route `recommendations`, không liên quan) |
| 2026-12-10 | 3a | ui pending | Chờ người dùng chạy `npm run dev` và gõ `approve ui` |
| 2026-12-10 | 4→1 | scope change | Người dùng thêm cột doanh thu theo loại vé ở tab Tổng quan, cùng key UNI-99-ui. SPECS §1B, Q4–Q7; cổng về bước 1. Phần phân trang đã xong, 6 test Vitest đạt |
| 2026-12-10 | 1 | approve 1 | Q4–Q9 đã trả lời (SPECS §1B) rồi `approve 1` |
| 2026-12-10 | 1→2 | auto-advance | `approvedThrough` 0 → 1, mode auto |
| 2026-12-10 | 2 | plan | `PLAN.md` phần B, `TEST.md` T8–T18 |
| 2026-12-10 | 2→3 | auto-advance | `approvedThrough` 1 → 2, mode auto |
| 2026-12-10 | 3 | implement B | Backend: `StatementRevenueBreakdown`, `StatementRevenueCalculator`, `StatementRevenueReader`, truy vấn trong `SettlementLineRepository`, 6 trường `OperatorStatementResponse`, mapper, 4 chỗ gọi, `ErrorCode`. `mvnw compile` đạt. Frontend: `OrgRevenueTable`, `OverviewTab`, `types/clearing.ts`, hai file i18n. `tsc` sạch; eslint 0 lỗi (2 cảnh báo cũ ở OverviewTab) |
| 2026-12-10 | 3a | ui pending | Chờ người dùng khởi động lại server, chạy `npm run dev`, xem tab Tổng quan và gõ `approve ui` |
| 2026-12-10 | 3a | ui feedback | Người dùng chưa duyệt UI: bảng vé gốc phải thu gọn khi mở, chỉ mở khi bấm "+" (SPECS §1.8). Đã bỏ `defaultExpandAllRows`, T2 đổi theo |
| 2026-12-10 | 3→1 | scope change | Người dùng thêm yêu cầu cho màn Chi tiết sao kê đơn vị: doanh thu theo loại vé và tổng (SPECS §1C.1), aᵢ, bᵢ, tiền theo từng tuyến (§1C.2). Câu hỏi Q10–Q12; cổng về bước 1. Mã phần A và B đã viết, chưa duyệt UI, chưa chạy test |
| 2026-12-10 | 1 | approve 1 | Q10–Q12 đã trả lời (SPECS §1C) rồi `approve 1` |
| 2026-12-10 | 1→3 | auto-advance | `PLAN.md` phần C, `TEST.md` T19–T26; `approvedThrough` 0 → 2, mode auto |
| 2026-12-10 | 3 | implement C | Backend: `StatementRouteTotal`, `StatementRouteTotalCalculator`, `StatementRouteTotalResponse`, `routeTotals` trong `StatementDetailResponse`, mapper, `getStatement`. `mvnw compile` đạt. Frontend: `RouteTotalsTable`, `OrgRevenueTable` (prop `showTotalRow`), `StatementDetailScreen`, types, i18n. `tsc` sạch, eslint không lỗi |
| 2026-12-10 | 3a | ui pending | Chờ người dùng khởi động lại server, xem màn Chi tiết sao kê, Tổng quan, bảng vé gốc, rồi `approve ui` |
| 2026-12-10 | 3a | ui feedback | Người dùng thêm bộ lọc (chọn tuyến, tìm kiếm) cho khối "Thống kê theo tuyến" của sao kê đơn vị; phạm vi do Claude chọn (lọc phía trình duyệt, chỉ khối đó). Ghi ở SPECS §1C.5, `TEST.md` T27–T28; sửa `RouteTotalsTable.tsx` và hai file i18n. `tsc`, eslint sạch. Vẫn chờ `approve ui` |
| 2026-12-10 | 3a | ui feedback | Người dùng: thẻ lượt, cự ly toàn 0; thêm thẻ Tổng số vé; bỏ chữ phụ dưới tiêu đề bảng vé gốc. Sửa `StatementDetailScreen.tsx` (cộng từ `routeTotals`, thẻ thứ năm), `SettlementBreakdownTreeTable.tsx` (tách hàm dùng chung, xuất `countRootTickets`), `StatementRouteBreakdownTable.tsx`, `RouteTotalsTable.tsx`, i18n. SPECS §1C.6–1C.8, `TEST.md` T29–T32. `tsc`, eslint sạch. Vẫn chờ `approve ui` |
| 2026-12-10 | 3a | ui feedback | Người dùng: menu của ba người duyệt chỉ còn Tổng quan và Duyệt bù trừ, bỏ Sao kê đơn vị. Sửa `navConfig.ts` (`menuExcludedRoles`), giữ quyền vào đường dẫn. SPECS §1D, PLAN phần D, TEST T33–T37; test U6, U7 cũ phải đổi theo ở bước 4. `tsc`, eslint sạch |
| 2026-12-10 | 3a | ui feedback | Người dùng: PDF sao kê đơn vị không cập nhật (Lượt, Cự ly 0, bảng theo tuyến rỗng). Sửa `reportDocs.ts` và nơi gọi ở `StatementDetailScreen.tsx` (lấy `routeTotals`, thêm bảng doanh thu theo loại vé và dòng Tổng số vé), i18n nhóm `report`. SPECS §1E, PLAN phần E, TEST T38–T41. `tsc` chỉ còn lỗi ở các test PDF cũ dùng `routeItems`, sẽ sửa ở bước 4 |
| 2026-12-10 | 3a | ui feedback | Người dùng: thêm biểu đồ tròn dưới bảng doanh thu theo loại vé và một biểu đồ dưới thống kê theo tuyến. Làm `RevenueByKindChart`, `RouteAmountChart` (cột ngang, do Claude chọn), năm màu series trong `tokens.css`, dùng `recharts` có sẵn (không thêm thư viện). SPECS §1F, PLAN phần F, TEST T42–T47. `tsc`, eslint sạch (trừ lỗi test PDF cũ chờ bước 4) |

## Source search

- Repo: `ApprovalsListScreen.tsx` và `SettlementRunTable.tsx` đã dùng `pagination` của Ant Design Table; khóa `clearing.paginationDisplay` có sẵn.
- Không thêm thư viện, không tìm nguồn ngoài.

- 10/12/2026: phản hồi UI: bỏ nút in ở bảng vé gốc của màn sao kê (prop `showPrintButton`), vẽ lại hai biểu đồ bằng `Label/Legend/LabelList` của recharts (SPECS §1G, TEST T48–T50). Chỉ chạy `tsc` và eslint trên file đổi; vẫn chờ `approve ui`.

- 10/12/2026: phản hồi UI: khối tuyến hiện đủ mọi tuyến (bỏ gộp 'Tuyến khác'), vành tô đậm dần theo hạng, thanh dài tương đối theo tuyến lớn nhất, bảng tuyến xếp giảm dần; thêm hai biểu đồ vào PDF (`reportCharts.ts`, `chartShades.ts`, mở rộng `pdfmake.d.ts`) (SPECS §1G.4–1G.6, TEST T51–T56). Chỉ chạy `tsc` và eslint; chưa in PDF thật; vẫn chờ `approve ui`.

- 10/12/2026: phản hồi UI: bỏ tô một màu đậm dần, mỗi tuyến một màu riêng (8 màu của bảng màu tham chiếu, kiểm bằng validate_palette.js; màu theo tuyến, không đổi khi lọc), thanh cùng màu lát. Bảng màu mới đổi cả màu 5 loại vé ở khối doanh thu theo loại vé.

- 10/12/2026: phản hồi UI: bỏ vành nhiều màu của khối tuyến, thay bằng ba biểu đồ cột (doanh thu, lượt, cự ly) cùng danh sách tuyến; PDF dùng bảng thanh theo số đo cho đồng nhất; `@theme static` để biến màu biểu đồ luôn được xuất (nguyên nhân tuyến 6 và 7 mất màu là Tailwind bỏ biến chỉ được ghép chuỗi động). Chỉ chạy tsc và eslint; chưa in PDF thật.

- 10/12/2026: người dùng bỏ biểu đồ bong bóng, yêu cầu vành tròn doanh thu theo tuyến, mỗi tuyến một màu dịu, bên cạnh danh sách thanh xếp giảm dần: làm lại `RouteAmountChart` (10 màu `--color-route-*`) và biểu đồ tuyến trong PDF cùng kiểu. Chỉ chạy tsc và eslint.

- 10/12/2026: người dùng bỏ vành tròn và màu theo tuyến (không đủ màu khi nhiều tuyến): khối tuyến chỉ còn cột ngang một màu xanh xếp giảm dần, PDF dùng `rankedBarList` cùng kiểu. Bỏ `routeColors.ts` và các biến `--color-route-*`. Chỉ chạy tsc và eslint.

- 10/12/2026: người dùng đồng ý gộp: bỏ biểu đồ tuyến riêng (lặp lại bảng); bảng tuyến có cột # và thanh tỷ trọng trong ô số tiền, PDF cũng vậy. Xoá `RouteAmountChart.tsx` và các khóa i18n không còn dùng. Chỉ chạy tsc và eslint.

- 10/12/2026: người dùng muốn cột Tỷ lệ riêng và bỏ thanh trong ô số tiền: bảng tuyến (màn hình và PDF) có cột # và cột Tỷ lệ, không còn thanh. Chỉ chạy tsc và eslint.

- 10/12/2026: người dùng yêu cầu thay bảng tuyến bằng biểu đồ tròn kiểu khối loại vé, hơn 5 tuyến thì gộp tuyến % ít thành 'Tuyến khác' ở vành tròn, còn danh sách cột ngang vẫn hiện đủ từng tuyến. Làm `RouteRevenueChart.tsx` (xoá `RouteTotalsTable.tsx`), PDF dùng `routeShareChart`. Diễn giải 'tuyến % ít' = ngoài 4 tuyến lớn nhất; ghi trong SPECS §1G.5 cho người dùng xác nhận. Chỉ chạy tsc và eslint.
- Người dùng báo không thấy màn Sở Tài chính: server chạy bản cũ; đã build lại container server (healthy). Thêm §1I: bỏ hai dòng chữ ở tab Tính toán, thêm khối cơ chế vé không tính tiền và Vành đai 1. tsc và eslint sạch.
- Tab Tính toán: ba khối cơ chế viết bằng chữ, bỏ khối 4, dòng ghi chú, hàng thẻ hướng dẫn cột và mã ở tiêu đề (SPECS §1I.2). tsc, eslint sạch.
