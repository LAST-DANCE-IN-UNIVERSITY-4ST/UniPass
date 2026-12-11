# Tests: UNI-99-ui

Status: `CHƯA CHẠY`

Ca sinh từ spec. Cột Result để trống đến bước 4, sau đó chỉ điền bằng `scripts/test-report.mjs`. Spec không có số tiền mới; số tiền trong test là số đầu vào tự đặt, kiểm tra chỉ là "không đổi khi lật trang".

## Generated cases

| Id | Spec section | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | §1.2, §1.3 | screen | 25 dòng quyết toán thuộc 25 mã vé khác nhau | Trang 1 hiện 20 vé gốc; chuyển sang trang 2 hiện 5 vé gốc | Đạt | SettlementBreakdownTreeTable pagination T1: shows 20 root tickets on page 1 and the remaining 5 on page 2 | 10/12/2026 6723538 |
| T2 | §1.2 | screen | 3 mã vé, mỗi vé 2 tuyến (6 dòng) | Mới mở: hiện 3 vé cha, chưa có dòng tuyến con nào. Bấm "+" ở một vé thì hiện 2 tuyến con của vé đó, 2 vé kia vẫn thu gọn (SPECS §1.8) | Đạt | SettlementBreakdownTreeTable pagination T2: keeps the route rows under their parent ticket on the same page | 10/12/2026 6723538 |
| T3 | §1.3 | screen | 25 vé, đổi cỡ trang sang 50; rồi sang 5 | Sang 50: cả 25 vé trên một trang. Sang 5: trang 1 hiện 5 vé. Menu cỡ trang gồm 5, 10, 20, 50, 100 | Đạt | SettlementBreakdownTreeTable pagination T3: offers 5, 10, 20, 50 and 100 per page and applies the chosen size | 10/12/2026 6723538 |
| T4 | §1.4 | screen | 25 vé, đang ở trang 2, gõ từ khóa chỉ khớp một vé | Về trang 1, hiện đúng vé khớp | Đạt | SettlementBreakdownTreeTable pagination T4: goes back to page 1 when the search keyword changes | 10/12/2026 6723538 |
| T5 | §1.5, Q3 = A | screen | 25 vé, so dòng TỔNG CỘNG ở trang 1 và trang 2 | Hai dòng tổng bằng nhau và bằng tổng của cả 25 vé | Đạt | SettlementBreakdownTreeTable pagination T5: the total row is the same on every page and covers all filtered tickets | 10/12/2026 6723538 |
| T6 | §1.2 | screen | 5 vé | Không hiện thanh phân trang | Đạt | SettlementBreakdownTreeTable pagination T6: hides the pagination bar when there are 5 tickets or fewer | 10/12/2026 6723538 |
| T7 | §1.7 | screen | Kiểm thủ công ở `approve ui`: mở tab Tính toán và màn Sao kê với hơn 20 vé | Cả hai đều có phân trang (người xem kiểm ở `approve ui`) | Chờ người chạy | không có test mang mã T7 | 10/12/2026 6723538 |

### Phần B: cột doanh thu theo loại vé (SPECS §1B)

Nguồn số: ca có sẵn của test `OperatorStatementScenarioTest` T5, T6 (Transerco 209.924 VND, Metro 290.076 VND, cộng 500.000, ghi ở `.vibe/UNI-69` / UNI-73) và test UNI-99 T1, T2, T7 (miễn phí 375.000 chia 270.732 + 104.268; Vành đai 1 9.255). Lúc viết test ở bước 4 phải kiểm đúng sản phẩm vé và tổ chức của dữ liệu test cũ trước khi dùng số này; nếu không khớp thì dừng và hỏi, không sửa số cho khớp.

| Id | Spec section | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T8 | Q4, Q8, Q9 | function | Kỳ có một vé tháng `MULTI_MONTH` 500.000 đã chia cho Transerco và Metro (dữ liệu của test UNI-69) | Sao kê Transerco: vé tháng 209.924, vé lượt 0, vé ngày 0, vé tuần 0, vé miễn phí 0, tổng 209.924. Sao kê Metro: vé tháng 290.076, tổng 290.076 | | | |
| T9 | Q4 | function | Một đơn vị có dòng vé thời gian của sản phẩm `MULTI_DAY` và một của `MULTI_WEEK` | Số tiền của dòng ngày nằm đúng cột vé ngày, của dòng tuần nằm đúng cột vé tuần, không lẫn sang cột khác | | | |
| T10 | Q4, Q9 | function | Một đơn vị có dòng vé lượt (`SINGLE_RIDE`) | Cột vé lượt bằng đúng tổng các dòng đó; tổng doanh thu bằng cột vé lượt | | | |
| T11 | Q5 | function | Kỳ tháng có trợ giá của UNI-99: thẻ miễn phí (`FREE_IMPUTED` 375.000 chia 270.732 + 104.268) và Vành đai 1 (`RING1_SUBSIDY` 9.255) | Cột vé miễn phí của mỗi đơn vị = phần `FREE_IMPUTED` + phần `RING1_SUBSIDY` của đơn vị đó; hai đơn vị cộng lại 375.000 + 9.255 = 384.255 | | | |
| T12 | Q9 | function | Đơn vị có đủ vé lượt, ngày, tuần, tháng, miễn phí | Tổng doanh thu = cộng đúng năm cột, không cộng điều chỉnh, khấu trừ, tiền mặt | | | |
| T13 | Q6, Q9 | function | Đơn vị chỉ có dòng điều chỉnh hoặc khấu trừ (`DR`) | Cả sáu số bằng 0, không `null` | | | |
| T14 | Q8, PLAN mục 3 | function | Dòng vé thời gian có sản phẩm với đơn vị thời hạn lạ, hoặc không nối được vé | Lỗi `STATEMENT_REVENUE_PASS_UNIT_UNKNOWN`, không trả sao kê thiếu tiền | | | |
| T15 | Q7 | function | Gọi API chi tiết kỳ, danh sách sao kê theo phiên bản, chi tiết một sao kê | Cả ba đều trả sáu trường; sao kê của phiên bản cũ mang số của chính phiên bản đó | | | |
| T16 | §1B.2 | screen | `OrgRevenueTable` với hai sao kê có đủ sáu số | Có đúng các cột: Đơn vị vận hành, Vé lượt, Vé ngày, Vé tuần, Vé tháng, Vé miễn phí, Tổng doanh thu; không còn cột Điều chỉnh, Trợ giá, Chênh lệch | | | |
| T17 | §1B.2, Q9 | screen | Như T16 | Dòng Tổng cộng của mỗi cột bằng tổng hai sao kê; ô tổng cuối bằng cộng năm ô trước nó | | | |
| T18 | §1B.3 | screen | Người xem mở tab Tổng quan của một kỳ thật | Thấy đúng các cột ở T16 và số khớp màn Tính toán (kiểm thủ công ở `approve ui`) | | | |

### Phần C: màn Chi tiết sao kê (SPECS §1C)

Nguồn số: ca có sẵn của `OperatorStatementScenarioTest` T5, T6 (Transerco: 20 lượt, 50 km, 209.924 VND; Metro: 10 lượt, 40 km, 290.076 VND) và các số UNI-99 T1, T7 (chia 270.732 + 104.268; Vành đai 1 9.255). Kiểm dữ liệu test cũ trước khi dùng; không khớp thì dừng và hỏi.

| Id | Spec section | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T19 | Q11 | function | Sao kê Transerco của kỳ có vé tháng 500.000 (dữ liệu test UNI-69) | `routeTotals` có tuyến của Transerco với 20 lượt, 50 km (50.000 m), 209.924 VND; sao kê Metro: 10 lượt, 40 km, 290.076 VND | | | |
| T20 | Q11 | function | Đơn vị có dòng vé lượt và dòng vé tháng trên cùng một tuyến | Một dòng cho tuyến đó, lượt, mét và tiền là tổng của cả hai loại dòng | | | |
| T21 | Q11 (hiện 0) | function | Tuyến chỉ có dòng trợ giá miễn phí (`FREE_IMPUTED`) hoặc Vành đai 1 | Tuyến có mặt, tiền = số tiền dòng, lượt = 0, cự ly = 0 (không `null`) | | | |
| T22 | Q9, Q11 | function | Sao kê có đủ vé lượt, ngày, tuần, tháng, miễn phí | Tổng tiền các tuyến của `routeTotals` bằng `totalRevenueVnd` của sao kê đó | | | |
| T23 | Q6, Q11 | function | Dòng điều chỉnh, khấu trừ (`DR`) trên một tuyến | Không vào `routeTotals`, không làm đổi tiền tuyến | | | |
| T24 | Q10 | screen | Màn Chi tiết sao kê với `statement` có sáu số doanh thu | Có bảng doanh thu theo loại vé đúng 7 cột, một dòng của đơn vị, không có dòng Tổng cộng | | | |
| T25 | Q11 | screen | `RouteTotalsTable` với 2 tuyến, một tuyến lượt và cự ly bằng 0 | Hiện số 0 (lượt, km) ở tuyến thiếu, không hiện "—"; dòng Tổng cộng bằng tổng hai tuyến | | | |
| T26 | Q12 | screen | Mở màn Chi tiết sao kê thật | Thứ tự từ trên xuống: bốn thẻ tổng, doanh thu theo loại vé, thống kê theo tuyến, bảng "Chi tiết sản lượng & doanh thu theo tuyến" còn nguyên (kiểm thủ công ở `approve ui`) | | | |

| T27 | §1C.5 | screen | `RouteTotalsTable` với 3 tuyến; chọn một tuyến trong ô chọn tuyến | Chỉ còn dòng của tuyến đó; dòng Tổng cộng bằng đúng số của tuyến đó | | | |
| T28 | §1C.5 | screen | Như T27; gõ một phần mã hoặc tên tuyến vào ô tìm kiếm (không phân biệt hoa thường) | Chỉ còn các tuyến khớp; gõ chuỗi không khớp tuyến nào thì báo "Không có tuyến nào phù hợp"; bấm "Đặt lại bộ lọc" thì hiện lại đủ 3 tuyến | | | |

| T29 | §1C.7 | function | `countRootTickets` với 5 dòng: hai dòng cùng mã vé `TK-001`, một dòng `TK-002`, hai dòng vé lượt không mã cùng ngày 2026-10-07 | 3 (TK-001, TK-002, một dòng VL-261007) | | | |
| T30 | §1C.7 | function | `countRootTickets` với dòng của hai đơn vị, tham số đơn vị là Transerco | Chỉ đếm vé của dòng thuộc Transerco | | | |
| T31 | §1C.6, §1C.7 | screen | Đơn vị chỉ có vé lượt (như ảnh người dùng gửi): mở màn Chi tiết sao kê | Thẻ "Tổng lượt" và "Tổng cự ly" khác 0 và khớp dòng Tổng cộng của khối thống kê theo tuyến; có thêm thẻ "Tổng số vé" bằng "N vé gốc" ở cuối bảng vé gốc (kiểm thủ công ở `approve ui`) | | | |
| T32 | §1C.8 | screen | Mở màn Chi tiết sao kê | Không còn dòng chữ "Dữ liệu phân cấp Cha (Mã vé) • Con ..." dưới tiêu đề bảng vé gốc (kiểm thủ công ở `approve ui`) | | | |

### Phần D: menu của người duyệt (SPECS §1D)

Cập nhật các ca U6 và U7 có sẵn trong `frontend/tests/unit/layout/navConfig.test.ts` (đang chờ "dashboard, statements, approvals"; theo yêu cầu mới chỉ còn "dashboard, approvals"). Đây là thay đổi yêu cầu của người dùng, không phải sửa số cho khớp.

| Id | Spec section | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T33 | §1D.1 | function | Người dùng vai trò `CLEARING_APPROVER` | Menu gồm đúng `/dashboard`, `/approvals`; vào được `/statements` và `/approvals` bằng đường dẫn | | | |
| T34 | §1D.1 | function | Vai trò `REGULATOR_APPROVER` | Như T33 | | | |
| T35 | §1D.1 | function | Vai trò `FINANCE_APPROVER` (quyền `SETTLEMENT:READ`, `SETTLEMENT:APPROVE`) | Như T33 | | | |
| T36 | §1D.4 | function | Người lập kỳ `CLEARING_OPERATOR`; kế toán `OPERATOR_ACCOUNTANT`; `FINANCE_VIEWER`; `AUDITOR` | Vẫn thấy mục Sao kê đơn vị trong menu như trước | | | |
| T37 | §1D.4 | function | Người giữ cả `CLEARING_APPROVER` và `AUDITOR` | Vẫn thấy mục Sao kê đơn vị (có một vai trò khác cấp mục này) | | | |

### Phần E: bản PDF sao kê (SPECS §1E)

Sửa các test PDF có sẵn trong `frontend/tests/unit/clearing/reportDocs.test.ts` và `reportDocsUni98.test.ts`: đầu vào đổi từ `routeItems` sang `routeTotals`, giữ nguyên số mong đợi của từng ca (cùng bộ số lượt, cự ly, tiền) vì chúng là số của spec cũ, không phải sửa số cho khớp.

| Id | Spec section | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T38 | §1E.1 | function | Sao kê chỉ có vé lượt (`routeItems` rỗng) và `routeTotals` có 2 tuyến, tổng 12 lượt, 40.000 m, 2.371.000 đ | PDF có thẻ Lượt 12, Cự ly 40 km, bảng "Thống kê theo tuyến" có 2 dòng và dòng Tổng cộng 12 lượt, 40 km, 2.371.000 đ (không còn 0) | | | |
| T39 | §1E.2 | function | Sao kê có sáu số doanh thu | PDF có bảng "Doanh thu theo loại vé" với đủ sáu số, đúng thứ tự vé lượt, ngày, tuần, tháng, miễn phí, tổng | | | |
| T40 | §1E.2 | function | `totalTickets` = 10 | Phần thông tin có dòng "Tổng số vé" bằng 10; không truyền `totalTickets` thì không có dòng đó | | | |
| T41 | §1E.1, T31 cũ | function | Thiếu số liệu (không có `routeTotals`, không có sáu số) | In dấu "-" ở ô thiếu, không đoán số (như T31 cũ) | | | |

### Phần F: biểu đồ (SPECS §1F)

Biểu đồ vẽ bằng SVG của `recharts`, jsdom không đo được kích thước nên test kiểm chú giải bằng chữ và trạng thái trống, không kiểm hình vẽ. Hình dạng, màu, rê chuột kiểm thủ công ở `approve ui`.

| Id | Spec section | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|---|
| T42 | §1F.1 | screen | `RevenueByKindChart` với sao kê vé lượt 600.000, vé tháng 400.000, còn lại 0, tổng 1.000.000 | Chú giải có đúng hai dòng (vé lượt 60%, vé tháng 40%); không có dòng cho loại bằng 0; tổng doanh thu 1.000.000 đ ở giữa | | | |
| T43 | §1F.1 | screen | Sao kê có cả sáu số bằng 0 | Báo "Chưa có doanh thu để vẽ biểu đồ", không có chú giải | | | |
| T44 | §1F.2 | screen | `RouteAmountChart` với 12 tuyến | Có ghi chú "Hiển thị 10 tuyến có số tiền cao nhất"; với 10 tuyến trở xuống thì không có ghi chú | | | |
| T45 | §1F.2 | screen | `RouteAmountChart` với danh sách rỗng | Không vẽ gì (không lỗi) | | | |
| T46 | §1F.2 | screen | `RouteTotalsTable` với 3 tuyến, chọn một tuyến ở bộ lọc | Biểu đồ cột chỉ còn tuyến đó (kiểm thủ công ở `approve ui`) | | | |
| T47 | §1F.1, §1F.2 | screen | Mở màn Chi tiết sao kê thật | Biểu đồ tròn nằm dưới bảng doanh thu theo loại vé, biểu đồ cột nằm dưới bảng thống kê theo tuyến; màu rõ, không trùng cam Bus hay xanh Metro (kiểm thủ công ở `approve ui`) | | | |
| T48 | §1G.1 | screen | `StatementRouteBreakdownTable` render | Không có nút in nào trong khối bảng vé gốc | | | |
| T49 | §1G.1 | screen | `SettlementBreakdownTreeTable` mặc định (tab Tính toán) | Vẫn có nút in | | | |
| T50 | §1G.2, §1G.3 | screen | Mở màn Chi tiết sao kê thật | Hai biểu đồ gọn, đọc được số tiền và tỷ trọng (kiểm thủ công ở `approve ui`) | | | |
| T51 | §1G.5 | screen | `RouteRevenueChart` với 3 tuyến | Mỗi tuyến một dòng và một lát; không có "Tuyến khác" | | | |
| T52 | §1G.5 | screen | `RouteRevenueChart` với 8 tuyến | Danh sách đủ 8 dòng xếp giảm dần theo tiền; vành tròn chỉ 4 lát tuyến cộng 1 lát "Tuyến khác (4 tuyến)"; tỷ lệ các dòng cộng lại khớp tổng | | | |
| T53 | §1G.5 | screen | `RouteRevenueChart` với đúng 5 tuyến | Không gộp: 5 lát, 5 dòng | | | |
| T54 | §1G.6 | unit | `shareChart` và `routeShareChart` tổng 0 | Cả hai trả về undefined, PDF không in biểu đồ rỗng | | | |
| T55 | §1G.6 | unit | `buildStatementReportDoc` với 8 tuyến | Mục "Doanh thu theo tuyến" có danh sách 8 dòng giảm dần theo tiền; số tiền khớp `routeTotals`; có ghi chú "Tuyến khác (4 tuyến)"; không còn bảng aᵢ, bᵢ | | | |
| T56 | §1G.6 | screen | In PDF thật ở màn Chi tiết sao kê | Hai biểu đồ hiện đúng, vành tròn đủ lát, danh sách sang trang không vỡ (kiểm thủ công ở `approve ui`) | | | |

## Unit behaviors

Không có hàm thuần mới. T1 đến T6 mã hóa bằng Vitest trong `SettlementBreakdownTreeTable.test.tsx`. T7 do người xem ở bước 3a.
