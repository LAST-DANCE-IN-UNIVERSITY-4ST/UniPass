# Spec: UNI-99-ui — Phân trang bảng chi tiết tính toán theo vé và tuyến

Status: `DRAFT` (phần phân trang §1 đã APPROVED và làm xong; phần mở rộng §1B, Q4–Q7 chờ trả lời rồi `approve 1` lại)
Database: không đổi bảng, cột, migration nào.
P0: giao diện của `08` (bù trừ), không thêm bảng. Màn hình thuộc Kiên (Chia & Duyệt).

## 1. Behavior

1. Bảng "Mã vé / Chủ sở hữu vé / Loại vé / Đã đi tuyến / Đơn vị vận hành / aᵢ / bᵢ / Đơn giá theo mode / Số tiền" hiện đang `pagination={false}`, hiển thị toàn bộ vé gốc một lần (`SettlementBreakdownTreeTable.tsx`, bảng dùng chung cho tab Tính toán của đợt quyết toán và màn Sao kê, `StatementRouteBreakdownTable.tsx`).
2. Thêm phân trang phía client cho bảng này. Đơn vị phân trang là **vé gốc** (dòng cha). Các dòng tuyến con đi kèm vé cha trên cùng một trang (Ant Design Table phân trang theo dòng cấp cao nhất của dữ liệu dạng cây).
3. Kích thước trang mặc định **20 vé gốc**, người dùng đổi được giữa 5 / 10 / 20 / 50 / 100 (người dùng trả lời 10/12/2026, mở rộng từ 20/50/100 ở lượt xem giao diện). Thanh phân trang ẩn khi số vé gốc không quá 5.
4. Đổi bộ lọc hoặc từ khóa tìm kiếm thì quay về trang 1.
5. Phân trang chỉ thay đổi cách hiển thị. Không đổi số liệu, không tính lại tiền, không gọi thêm API. Tiền là số nguyên VND và vẫn lấy từ API (CLAUDE.md, "Locked business rules").
6. Chữ hiển thị đi qua `t()` có bản vi và en. Khóa `clearing.paginationDisplay` đã có ở `vi.json` và `en.json` dòng 2007, dùng lại, không thêm khóa mới.
7. Cả hai màn dùng chung component nên cùng được phân trang, không viết hai bản.
8. Khi mở bảng, các vé gốc **thu gọn**: không hiện sẵn các dòng tuyến con. Chỉ khi người dùng bấm nút "+" ở một vé thì các tuyến của vé đó mới hiện (người dùng yêu cầu 10/12/2026 ở lượt xem giao diện, thay cho `defaultExpandAllRows`). Dòng tổng và số liệu không đổi.

## 1B. Mở rộng (yêu cầu thêm 10/12/2026, cùng Jira key): bảng "Kết quả phân bổ doanh thu" ở tab Tổng quan

1. Bảng hiện có các cột Đơn vị vận hành, Tổng doanh thu, Điều chỉnh, Trợ giá, Tổng phân bổ, Chênh lệch (`OverviewTab.tsx`, dữ liệu từ `grossRevenueVnd`, `deductionVnd`, `subsidyVnd`, `netPayableVnd` của sao kê).
2. Người dùng muốn bảng có các cột: **tổng doanh thu vé lượt, vé ngày, vé tuần, vé tháng, vé miễn phí, tổng doanh thu** (theo từng đơn vị vận hành và dòng tổng cộng).
3. Màn chỉ hiển thị số nguyên VND do API trả về, không tự tính (CLAUDE.md, "Locked business rules"; `unipass-frontend`).
4. Chưa có nguồn cho: cách tách vé ngày / tuần / tháng, phạm vi "vé miễn phí", cách API trả số, và cột nào bị thay. Xem Q4–Q7. Không làm gì cho đến khi có trả lời.

Nguồn đã có: `tblSettlementLine.RevenueClass` chỉ nhận `SINGLE_RIDE`, `PASS_DIRECT`, `PASS_PRORATA`, `FREE_IMPUTED`, `RING1_SUBSIDY` (+ `ADJUSTMENT`, `DEDUCTION`, `CASH_OFFSET`), không có giá trị riêng cho vé ngày / tuần / tháng (`docs/database/08-revenue-clearing.md` dòng 331). Loại vé nằm ở `tblTicketProduct` (`ProductCode`, ví dụ `MULTIMODAL_WEEK`; `04-fare-product-catalog.md` §4.4).

## 1C. Mở rộng (yêu cầu thêm 10/12/2026, cùng Jira key): màn Chi tiết sao kê của đơn vị vận hành

1. Đơn vị vận hành cũng thấy doanh thu theo từng loại vé (vé lượt, ngày, tuần, tháng, miễn phí) và tổng doanh thu, giống bảng ở tab Tổng quan nhưng chỉ của đơn vị mình. API chi tiết sao kê đã trả sáu số này (§1B, `StatementDetailResponse.statement`), nên mục này chủ yếu là phần hiển thị.
2. Màn hiển thị theo từng tuyến: tổng số lượt aᵢ, tổng cự ly bᵢ và tổng số tiền của tuyến.
3. Hiện màn đã có: bốn thẻ tổng (tổng phân bổ, lượt, cự ly, trợ giá) tính từ `routeItems`, và bảng cây vé gốc • tuyến con (`StatementRouteBreakdownTable`). `routeItems` chỉ gồm dòng chia vé tháng (`tblPassAllocationLine`), không có dòng vé lượt và dòng trợ giá miễn phí (`PassAllocationJdbcRepository.findRouteBreakdownForRunAndOrganization`).
4. Chưa có nguồn để chọn cách làm mục 2. Xem Q10 đến Q12. Không làm gì cho đến khi có trả lời.
5. Khối "Thống kê theo tuyến" có bộ lọc ở trên đầu để kế toán lọc và thống kê dễ (người dùng yêu cầu và trả lời 10/12/2026, ở lượt xem giao diện): điều kiện là **chọn tuyến** và **ô tìm kiếm** (mã tuyến, tên tuyến). Khi lọc, các dòng tuyến và dòng Tổng cộng của khối này đổi theo; phần còn lại của trang (bốn thẻ, doanh thu theo loại vé, bảng cây) không đổi. Người dùng giao phần phạm vi cho tôi ("làm sao cho tối ưu là được"), nên chọn lọc phía trình duyệt trên số API đã trả, không sửa backend. Có nút "Đặt lại bộ lọc" khi đang lọc; không có tuyến nào khớp thì báo trống.
6. Thẻ "Tổng lượt khách lên" và "Tổng cự ly vận hành" của màn sao kê hiện toàn 0 với đơn vị chỉ có vé lượt, vì chúng cộng từ `routeItems` (chỉ dòng chia vé tháng). Sửa: cộng từ `routeTotals` (mọi dòng doanh thu của đơn vị, §1C.2), cự ly cộng theo mét rồi đổi sang km một lần (người dùng báo 10/12/2026). Dòng Tổng cộng của khối "Thống kê theo tuyến" cộng cự ly theo cách này để hai nơi khớp nhau.
7. Thêm thẻ thứ năm "Tổng số vé" = số dòng vé gốc của bảng "Chi tiết sản lượng & doanh thu theo tuyến" (một ngày vé lượt tính một dòng), bằng đúng con số "N vé gốc được thanh quyết toán" ở cuối bảng đó (người dùng chọn phương án này 10/12/2026). Số này đếm bằng cùng hàm nhóm mã vé mà bảng dùng (`countRootTickets`).
8. Bỏ dòng chữ phụ dưới tiêu đề bảng "Chi tiết sản lượng & doanh thu theo tuyến" ("Dữ liệu phân cấp Cha (Mã vé) • Con (Tuyến lùi vào trong) - Chỉ bao gồm các tuyến vận hành của …") ở màn sao kê (người dùng yêu cầu 10/12/2026).

## 1D. Mở rộng (yêu cầu thêm 10/12/2026, cùng Jira key): menu của ba người duyệt

1. Người duyệt bước 1 (`CLEARING_APPROVER`), người duyệt Sở Giao thông Vận tải (`REGULATOR_APPROVER`) và người duyệt Sở Tài chính (`FINANCE_APPROVER`) chỉ thấy trong menu bên trái hai mục: **Tổng quan** và **Duyệt bù trừ**. Bỏ mục **Sao kê đơn vị** khỏi menu của ba vai trò này (người dùng yêu cầu 10/12/2026).
2. Vai trò đọc từ `docs/specs/kien/srs-01-dang-nhap.md` dòng 77 và UP-IAM-10: bước 1 là `CLEARING_APPROVER`, bước 2 là `REGULATOR_APPROVER` (Sở GTVT) và `FINANCE_APPROVER` (Sở Tài chính, khi kỳ có trợ giá).
3. Chỉ bỏ **mục menu**. Quyền vào đường dẫn `/statements` và `/statements/<id>` của ba vai trò **giữ nguyên**, vì màn Duyệt bù trừ và các tab của kỳ (Sao kê, Tranh chấp, Lịch sử phiên bản) và thông báo vẫn dẫn người duyệt vào chi tiết sao kê. Người dùng chỉ nói "bỏ menu", không nói chặn truy cập; nếu muốn chặn cả đường dẫn thì phải báo (đây là diễn giải của Claude).
4. Các vai trò khác giữ nguyên menu (người lập kỳ, kế toán nhà vận hành, `FINANCE_VIEWER`, `AUDITOR`). Người giữ thêm một vai trò khác cũng cấp mục này vẫn thấy mục đó.
5. Không đổi backend, không đổi quyền `SETTLEMENT:READ`.

## 1E. Mở rộng (yêu cầu thêm 10/12/2026, cùng Jira key): bản PDF của sao kê đơn vị

1. Bản PDF "Báo cáo chi tiết sao kê đơn vị vận hành" (`buildStatementReportDoc`) vẫn lấy lượt, cự ly và bảng "Thống kê theo tuyến" từ `routeItems` (chỉ dòng chia vé tháng), nên với đơn vị chỉ có vé lượt thì thẻ Lượt, Cự ly bằng 0 và bảng theo tuyến rỗng (người dùng báo 10/12/2026 kèm ảnh). Sửa: lấy từ `routeTotals`, cùng số như trên màn hình (§1C.2, §1C.6).
2. PDF có thêm bảng "Doanh thu theo loại vé" (vé lượt, ngày, tuần, tháng, miễn phí, tổng doanh thu) của đơn vị, đặt trước bảng "Thống kê theo tuyến", và dòng "Tổng số vé" trong phần thông tin sao kê (cùng số với thẻ trên màn hình, §1C.7). Đây là diễn giải của Claude: người dùng chỉ hỏi "pdf không cập nhật à?", tôi hiểu là PDF phải khớp màn hình.
3. Bảng "Thống kê theo tuyến" trong PDF bỏ cột "Loại hình", vì `routeTotals` không mang loại hình và bảng cùng tên trên màn hình cũng không có cột này. Người dùng xem lại nếu muốn giữ.
4. Không đổi backend. PDF của cả kỳ (`runReportDocs`) không thuộc phần này.

## 1F. Mở rộng (yêu cầu thêm 10/12/2026, cùng Jira key): biểu đồ trên màn Chi tiết sao kê

1. Dưới bảng "Doanh thu theo loại vé": **biểu đồ tròn** (dạng vành, tổng doanh thu ở giữa) tỷ trọng năm loại vé, kèm danh sách chú giải số tiền và phần trăm. Loại có 0 không vẽ lát; tất cả bằng 0 thì báo trống. Số tiền lấy từ sáu số của API (§1B); phần trăm chỉ để hiển thị.
2. Dưới khối "Thống kê theo tuyến": **biểu đồ cột ngang** số tiền theo tuyến (người dùng chỉ nói "một biểu đồ nào đó", Claude chọn cột ngang vì so sánh các tuyến). Sắp tuyến nhiều tiền trước, tối đa 10 tuyến (nhiều hơn thì có ghi chú "hiển thị 10 tuyến có số tiền cao nhất"). Biểu đồ vẽ đúng các dòng của bảng đang hiện nên **đổi theo bộ lọc** (§1C.5). Chú thích khi rê chuột: mã, tên tuyến, lượt, cự ly, số tiền.
3. Dùng `recharts` đã có sẵn trong `package.json` (đang dùng ở màn Tổng quan thống kê), không thêm thư viện. Màu lấy từ biến thiết kế: thêm năm màu series `--color-chart-1` đến `--color-chart-5` vào `styles/tokens.css` cho năm loại vé (không dùng cam Bus hay xanh Metro cho loại vé); biểu đồ cột dùng `--color-primary`.
4. Chỉ hiển thị, không tính tiền, không sửa backend. Biểu đồ không thay bảng, bảng giữ nguyên.

## 1G. Mở rộng (phản hồi giao diện 10/12/2026, cùng Jira key): bỏ nút in ở bảng vé gốc, làm lại hai biểu đồ

1. Bảng "Chi tiết sản lượng & doanh thu theo tuyến" của màn Chi tiết sao kê không còn nút in riêng (đã có nút in cả sao kê ở đầu trang). Tab Tính toán của kỳ giữ nút in như cũ.
2. Hai biểu đồ vẽ lại, chỉ đổi cách hiển thị, số liệu vẫn lấy từ API: biểu đồ tròn là vành gọn có tổng ở giữa và chú giải kèm số tiền, phần trăm; biểu đồ cột có thanh mỏng, ghi số tiền ở đầu thanh, bỏ lưới và trục số.
3. Dùng thành phần có sẵn của `recharts` (`Label`, `Legend`, `LabelList`), không dựng chú giải hay nhãn bằng HTML riêng và không thêm thư viện (theo yêu cầu "dùng thư viện cho biểu đồ").
4. Biểu đồ khối "Doanh thu theo loại vé" và "Thống kê theo tuyến" cùng kiểu: vành tròn (recharts) cộng danh sách có thanh tỷ trọng (`Progress` của Ant Design). Khối loại vé hiện đủ 5 loại, loại bằng 0 mờ đi.
5. Khối "Doanh thu theo tuyến" (thay bảng "Thống kê theo tuyến", theo yêu cầu 10/12/2026): **vành tròn doanh thu theo tuyến, bên cạnh là danh sách cột ngang** cùng kiểu khối doanh thu theo loại vé. Danh sách luôn hiện **đủ từng tuyến**, xếp từ doanh thu nhiều đến ít, mỗi dòng có số thứ tự, mã và tên tuyến, số lượt, cự ly, số tiền, tỷ lệ trên tổng và một thanh tỷ lệ. Chỉ **vành tròn** gộp: tối đa 5 tuyến thì mỗi tuyến một lát; hơn 5 tuyến thì 4 tuyến nhiều tiền nhất mỗi tuyến một lát, các tuyến còn lại gộp thành một lát xám "Tuyến khác (N tuyến)" (ghi chú dưới vành), và chấm màu các dòng tuyến đó trong danh sách cũng xám. Màu dùng 5 biến `--color-chart-1..5`. Bỏ bảng aᵢ, bᵢ và bộ lọc tuyến; số lượt, cự ly từng tuyến vẫn nằm ở dòng của tuyến. **Diễn giải của tôi (chưa có câu trả lời riêng):** "tuyến có % ít" = tuyến ngoài 4 tuyến nhiều tiền nhất khi có hơn 5 tuyến. `--color-chart-*` nằm trong `@theme static`.
6. PDF sao kê: giữ "Biểu đồ doanh thu theo loại vé". Mục "Doanh thu theo tuyến" thay bảng thống kê theo tuyến: vành tròn (gộp như màn hình), tổng và ghi chú lát "Tuyến khác" bên cạnh, dưới là danh sách đủ từng tuyến có số thứ tự, thanh tỷ lệ, số tiền và tỷ lệ, dòng dài thì sang trang. Vẽ bằng SVG của pdfmake, không thêm thư viện.

## 2. Out of scope

- Phân trang phía server (API trả cả đợt một lần như hiện nay; đổi API là việc khác).
- Phân trang bảng khác.
- Đổi cách nhóm, lọc, sắp xếp.
- Đổi công thức, số tiền, bản in báo cáo `PrintReportButton` (bản in vẫn lấy toàn bộ `lines`, không theo trang).

## 3. Data

Không đọc/ghi bảng nào. Chỉ sửa `frontend/src/features/clearing/components/SettlementBreakdownTreeTable.tsx`.
Không đổi tên, không xóa bảng hay cột nào.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | Người dùng, 10/12/2026 | Jira key của task? | `UNI-99-ui` |
| Q2 | Người dùng, 10/12/2026 | Kích thước trang? | 20 vé/trang, đổi được 20/50/100 |
| Q3 | `SettlementBreakdownTreeTable.tsx` dòng 921–970 (`Table.Summary`) | Dòng tổng cuối bảng hiện cộng **tất cả vé sau khi lọc** (`filteredTreeItems`). Sau khi phân trang, dòng tổng giữ nguyên là tổng toàn bộ vé đã lọc (kể cả trang khác), hay chỉ cộng các vé của trang đang xem? Đề xuất: giữ tổng toàn bộ vé đã lọc, vì đây là con số đối soát với đợt quyết toán và không đổi khi lật trang. 10/12/2026: người dùng chọn A. Dòng tổng giữ tổng toàn bộ vé sau khi lọc, không đổi khi lật trang. |

| Q4 | `08` dòng 331; `04` §4.4 | **Vé ngày / tuần / tháng.** Dòng kỳ không phân biệt ba loại này. Tách bằng cách nào? (a) Truy ngược từ dòng kỳ `PASS_*` về vé và `tblTicketProduct` (thời hạn ngày / tuần / tháng); (b) không tách, gộp một cột "vé thời gian"; (c) khác. | 10/12/2026: "không gộp". Tách riêng ba cột vé ngày, vé tuần, vé tháng (loại (a), truy ngược về sản phẩm vé). |
| Q5 | `08` dòng 331, §4.6, `RING1_SUBSIDY` (UNI-99) | **Vé miễn phí.** Cột này gồm: (a) chỉ `FREE_IMPUTED` (thẻ miễn phí `FREE_*`); (b) `FREE_IMPUTED` cộng `RING1_SUBSIDY` (miễn Vành đai 1)? | 10/12/2026: lúc đầu "chỉ thẻ miễn phí", sau đổi: "cả miễn phí Vành đai 1". Cột vé miễn phí = `FREE_IMPUTED` + `RING1_SUBSIDY` (loại (b)). |
| Q6 | `OverviewTab.tsx` | **Cột cũ.** Các cột Điều chỉnh, Trợ giá, Chênh lệch giữ lại, hay thay bằng các cột mới? "Tổng doanh thu" mới bằng `GrossRevenueVnd` (chỉ tiền hành khách) hay gồm cả trợ giá? | 10/12/2026: "bỏ". Bỏ các cột Điều chỉnh, Trợ giá, Chênh lệch. Cột "Tổng doanh thu" cuối bảng: xem Q9. |
| Q7 | `docs/specs/architecture/03-giao-dien-module.md` | **API.** Số theo loại vé phải do backend trả (frontend không tính). Thêm các trường này vào API sao kê / kỳ (sửa `server/`, Kiên là chủ module) trong task này, đúng không? Cần thêm `docs/api/` và test backend. | 10/12/2026: "Kiên làm phần này". Kiên (người dùng) làm cả backend lẫn frontend trong task này. |
| Q8 (hỏi lại, nói đơn giản) | `04` dòng 13 ("ngày/tuần/tháng/dài hạn"), §4.4 `tblTicketProduct` | **Vé dài hạn.** Sản phẩm vé nhiều tháng (ví dụ 3 hoặc 12 tháng) nằm ở cột nào? (a) cột vé tháng; (b) thêm cột riêng; (c) hiện chưa có vé như vậy trong dữ liệu, bỏ qua. Đã kiểm: seed `V18__fare_catalog_seed.sql` dòng 100–102 chỉ có ba sản phẩm `MULTI_DAY` (`DurationUnit = DAY`), `MULTI_WEEK` (`WEEK`), `MULTI_MONTH` (`MONTH`). Đề xuất (c): ba cột khớp đúng ba sản phẩm, mỗi cột lấy theo `DurationUnit`, sản phẩm mới sau này tính vào cột cùng đơn vị thời hạn. | 10/12/2026: "vé thời gian phạm vi này chỉ có 3 loại đấy thôi". Ba cột vé ngày, tuần, tháng khớp `MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH`, không có cột vé dài hạn. |
| Q9 | Q5, Q6 | **Cột "Tổng doanh thu".** Bằng tổng năm cột đứng trước (vé lượt + ngày + tuần + tháng + miễn phí)? Khi đó nó không gồm `RING1_SUBSIDY` và không trừ điều chỉnh. Nó có phải khớp `NetPayableVnd` của sao kê không, hay chỉ là tổng của các cột? | 10/12/2026: "đúng". Tổng doanh thu = vé lượt + vé ngày + vé tuần + vé tháng + vé miễn phí; chỉ là tổng của các cột, không bắt buộc khớp `NetPayableVnd`. Vì Q5 đã đổi, cột vé miễn phí nay gồm cả `RING1_SUBSIDY`, nên tổng cũng gồm khoản này. |

| Q10 | §1C.1; `OrgRevenueTable.tsx` | **Cách hiện doanh thu theo loại vé ở màn sao kê.** (a) Một bảng một dòng với 6 cột như tab Tổng quan (vé lượt, ngày, tuần, tháng, miễn phí, tổng doanh thu); (b) sáu thẻ số; (c) khác. Đề xuất (a), đặt ngay dưới bốn thẻ tổng. | 10/12/2026: "đồng ý, làm tương tự như cái ở tổng quan nhưng chỉ của đơn vị đó thôi". Loại (a): bảng cùng 6 cột như tab Tổng quan, chỉ một dòng của đơn vị đang xem. |
| Q11 | §1C.2, §1C.3; `08` §4.9, §4.10 | **Nguồn của "theo từng tuyến".** Số aᵢ (lượt) và bᵢ (cự ly) chỉ có cho dòng vé tháng chia theo tuyến và dòng vé lượt; dòng trợ giá miễn phí và Vành đai 1 có tiền theo tuyến nhưng không có số lượt hay cự ly. Bảng theo tuyến lấy: (a) mọi dòng doanh thu của đơn vị (vé lượt, ngày, tuần, tháng, miễn phí) cộng theo tuyến; tiền = tổng các dòng của tuyến, aᵢ và bᵢ chỉ cộng phần có số liệu, ô thiếu hiện "—"; (b) chỉ vé thời gian và vé lượt, không gồm trợ giá miễn phí, nên aᵢ, bᵢ và tiền cùng một phạm vi; (c) giữ nguyên `routeItems` (chỉ dòng chia vé tháng). | 10/12/2026: "a (không hiện - hiện 0)". Loại (a): mọi dòng doanh thu của đơn vị cộng theo tuyến. Tuyến nào không có số lượt hoặc cự ly thì hiện **0**, không hiện "—". |
| Q12 | §1C.3 | **Bảng cũ.** Bảng cây "vé gốc • tuyến con" và bốn thẻ tổng trên cùng giữ nguyên, bảng theo tuyến là thêm vào? Hay bảng theo tuyến thay bốn thẻ hoặc thay bảng cây? | 10/12/2026: "bảng Chi tiết sản lượng & doanh thu theo tuyến giữ nguyên (cái thống kê kia nằm ở trên section của bảng này)". Bảng cây giữ nguyên. Bảng thống kê theo tuyến mới nằm ngay phía trên khối bảng cây. Bốn thẻ tổng không bị nhắc tới nên giữ nguyên. Thứ tự từ trên xuống: bốn thẻ tổng, bảng doanh thu theo loại vé (Q10), bảng thống kê theo tuyến (Q11), bảng cây (diễn giải của Claude, người dùng xem ở `approve ui`). |

## 5. References

Không thêm thư viện. Dùng `pagination` của Ant Design `Table` (đã dùng ở `ApprovalsListScreen.tsx`, `SettlementRunTable.tsx`).

## 6. Docs to update at step 4

`docs/overview/` trang của màn Tính toán/Sao kê (một dòng về phân trang), không có API đổi nên không có `docs/api/`.

### 1I. Tab Tính toán: bỏ hai dòng chữ, thêm cơ chế cho vé không tính tiền (người dùng yêu cầu)

1. Bỏ dòng "Bảng phân cấp: Hàng cha (Mã vé & Chủ sở hữu) • Hàng con ..." ở thẻ "Cơ chế tính toán & phân bổ doanh thu thanh quyết toán" và dòng "Hiển thị phân bổ chi tiết cho tất cả các đơn vị vận hành ..." dưới tiêu đề bảng phân cấp.
2. Thêm hai khối cơ chế cho khoản nhà nước trả: (3) vé không tính tiền `FREE_IMPUTED`, công thức `DTfree = (d̄free / d̄month) × P̄ưu tiên`, tổng = `DTfree × số thẻ miễn phí thực tế dùng trong tháng` (`can-cu-qd-3316.md` §2.6, `srs-08` UP-CLR-18); (4) Vành đai 1 `RING1_SUBSIDY`, cước 3.000 + 450/km không làm tròn lên (UP-CLR-18; NQ 68/2026/NQ-HĐND Điều 8). Ghi chú: hai khoản nguồn `STATE_SUBSIDY`, vào trợ giá của sao kê, không vào doanh thu gộp, kỳ ngày không có. Chỉ là chữ giải thích, không tính tiền ở giao diện. Nội dung lấy từ tài liệu có sẵn nên không cần câu hỏi mới.

### 1I.2 Tab Tính toán: cập nhật theo phản hồi (người dùng yêu cầu)

Khối 4 (Vành đai 1) bỏ. Ba khối cơ chế (vé thời gian, vé lượt, vé không tính tiền) viết công thức bằng chữ đầy đủ, không ký hiệu tắt, mỗi khối có danh sách giải thích từng thành phần; bỏ mã (PASS_PRORATA, SINGLE_RIDE, FREE_IMPUTED) ở tiêu đề. Bỏ dòng ghi chú STATE_SUBSIDY và hàng bảy thẻ hướng dẫn cột. Nội dung theo `srs-08` UP-CLR-18, `can-cu-qd-3316.md` §2.6 và các câu trả lời Q4 đến Q7; công thức vé thời gian và vé lượt giữ nguyên ý của chữ cũ trên màn hình.
