# SRS: Chia doanh thu và duyệt

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-08` |
| Phiên bản | 0.2 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Chia đôi từ 26/10/2026. Tuấn Anh: phân bổ DTi, `UP-CLR-03..05` và `UP-CLR-09..11`, bảng `tblPassAllocation`, `tblPassAllocationLine` ([module Thu](../tuan-anh/00-module-thu.md)). Kiên: các yêu cầu còn lại, [module Chia](00-module-chia.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [08-revenue-clearing.md](../../database/08-revenue-clearing.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói tiền vé lượt thuộc tuyến đã đi, tiền vé thời gian được chia theo DTi, nhà vận hành xác nhận sao kê, và hai người khác nhau phải duyệt trước khi coi kỳ là xong.

### 1.2 Phạm vi

Phân bổ một vé theo từng tháng, các dòng theo tuyến, một kỳ quyết toán, dòng kỳ, sao kê nhà vận hành, nhà vận hành xác nhận sao kê, và hai bước duyệt.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Job chia | Đọc chuyến và vé, ghi phân bổ |
| Người lập kỳ (`CLEARING_OPERATOR`) | Chạy kỳ, trình duyệt. Không được duyệt chính kỳ mình lập |
| Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`) | Xác nhận hoặc từ chối sao kê của tổ chức mình |
| Cán bộ Trung tâm QL&ĐH | Duyệt bước một |
| Cán bộ Sở Xây dựng | Duyệt bước hai |

### 1.4 Giới hạn

Không code: vé miễn phí theo tháng, quỹ vé không đi, lịch khấu trừ, trừ các khoản, chuyển khoản ra ngân hàng. P0 giữ hai cấp duyệt (Q15). Bước thẩm định của Sở Tài chính, phê duyệt của UBND và chi trả qua Kho bạc là luồng trợ giá ngân sách, chỉ mô tả trong báo cáo.

### 1.5 Định nghĩa

DTi là phần của tuyến i. Tử số là số lần lên nhân giá mở cửa, cộng cự ly nhân giá một km, theo phương thức của tuyến đó. Mẫu số là tổng tử số mọi tuyến trong cửa sổ. Nhân với phần giá của cửa sổ. Làm tròn xuống từng dòng, rồi cộng phần dư cho dòng có phần dư lớn nhất. Tổng dòng phải bằng phần giá của cửa sổ.

Cửa sổ phân bổ là phần thời hạn vé nằm trong một tháng dương lịch. Vé nằm trong hai tháng thì có hai cửa sổ.

Ngày hiệu lực thứ k của vé là ngày kích hoạt cộng k − 1, với k từ 1 đến số ngày hiệu lực của sản phẩm (1, 7 hoặc 30).

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [08-revenue-clearing.md](../../database/08-revenue-clearing.md) | Công thức mục 1 |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Ba số 216.585, 83.415, 300.000 |
| [06-ticket-sales.md](../../database/06-ticket-sales.md) §4.4 | `ActivatedAt`, `ValidFrom`, `ValidTo` của vé |
| [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md) | Vai trò FMC (Điều 4, 13, 19.1), phân chia theo tuyến (Điều 15.4), báo cáo cho đơn vị vận hành (Điều 2.2) |
| [ADR-0002](../architecture/adr/0002-tien-so-nguyen.md) | Trọng số milli-VND |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-CLR-01 | Hệ thống phải lưu phân bổ vé, dòng theo tuyến, kỳ quyết toán, dòng kỳ, sao kê, và các bước duyệt. | P0 | 08, P0 | Xem xét migration |
| UP-CLR-02 | Vé lượt phải ghi doanh thu trực tiếp cho tuyến của chuyến, không chia DTi. | P0 | 08 §1 | Test |
| UP-CLR-03 | Vé thời gian phải chia theo công thức DTi đã ghi ở domain 08. Trọng số dùng số nguyên milli-VND. | P0 | 08 §1 | Test |
| UP-CLR-04 | Với vé 300.000đ, trọng số metro 651.200 và buýt 250.800, hai dòng phải là 216.585 và 83.415. Tổng bằng 300.000. | P0 | 00 §5 | Test |
| UP-CLR-05 | Tổng các dòng phân bổ của một cửa sổ phải bằng phần giá của cửa sổ đó. | P0 | 08 §1 | Test |
| UP-CLR-06 | Kỳ phải qua đúng hai cấp: Trung tâm QL&ĐH, rồi Sở Xây dựng. | P0 | 00 §2, Q15 | Test |
| UP-CLR-07 | Người tạo kỳ không được là người duyệt kỳ đó. | P0 | 00 §4 | Test |
| UP-CLR-08 | Sau khi duyệt, số của kỳ không sửa. Điều chỉnh là một kỳ mới. | P0 | 08 §3, bảng sai lệch | Test |
| UP-CLR-09 | Vé thời gian phải có một cửa sổ phân bổ cho mỗi tháng dương lịch mà thời hạn vé chạm tới. Phần giá của cửa sổ = giá vé đã trả × số ngày hiệu lực rơi vào tháng đó / số ngày hiệu lực của sản phẩm. Phần giá chia theo cùng luật phần dư lớn nhất của UP-CLR-03, bằng nhau thì theo `WindowStart`. Tổng phần giá các cửa sổ bằng giá vé đã trả. | P0 | Q14 | Test |
| UP-CLR-10 | DTi của một cửa sổ chỉ dùng chuyến của vé có `BusinessDate` trong cửa sổ. Cửa sổ cuối kéo đến ngày của `ValidTo`. | P0 | Q14, 06 §4.4 | Test |
| UP-CLR-11 | Kỳ tháng nhận mọi phân bổ có `WindowEnd` trong kỳ và chưa thuộc kỳ nào. Cửa sổ có tổng trọng số 0 ghi `UNALLOCATED_POOL` và không sinh dòng kỳ. | P0 | 08 §6 bước 3, Q5 | Test |
| UP-CLR-12 | Tổng dòng `PASS_PRORATA` của một tổ chức trong kỳ phải bằng tổng `AllocatedAmountVnd` của các dòng phân bổ thuộc tổ chức đó trong các phân bổ kỳ nhận. `GrossRevenueVnd` của sao kê bằng tổng dòng kỳ `CR` loại doanh thu của tổ chức. | P0 | 08 §4.10, QĐ 3316 mục 3.4 | Test |
| UP-CLR-13 | Kế toán nhà vận hành phải xác nhận hoặc từ chối sao kê của tổ chức mình. Từ chối phải ghi lý do. | P0 | Q16 | Test |
| UP-CLR-14 | Kỳ chỉ được trình duyệt (`CALCULATED → PENDING_APPROVAL`) khi mọi sao kê của `RunVersion` hiện tại đã `CONFIRMED`. Một sao kê `DISPUTED` đưa kỳ về `DRAFT`. Tính lại thì `RunVersion` tăng, hệ thống tạo bộ sao kê và dòng kỳ mới cho version mới, bộ của version cũ chuyển `SUPERSEDED`. | P0 | Q16 | Test |
| UP-CLR-15 | Người duyệt bước 2 phải khác người duyệt bước 1. | P0 | §1.1 | Test |
| UP-CLR-16 | Mỗi lượt duyệt phải ghi `RunVersion`. Chỉ lượt duyệt cùng `RunVersion` hiện tại của kỳ mới được tính. | P0 | 08 §4.12 luật 3 | Test |
| UP-CLR-17 | Mỗi `(PeriodType, PeriodStart)` chỉ có một kỳ `REGULAR` chưa `VOID`. | P0 | 08 §3 | Test |
| UP-CLR-18 | P0 không tính doanh thu vé miễn phí. Chuyến của thẻ miễn phí không sinh dòng kỳ. `TotalSubsidyVnd` và `SubsidyRevenueVnd` bằng 0. | P0 | §1.4, ADR-0001 | Test |
| UP-CLR-19 | Sao kê phải hiện theo từng tuyến và phương thức: số lượt lên (aᵢ, tổng `BoardingsCount`) và tổng cự ly (bᵢ, tổng `TotalDistanceM`) của các dòng phân bổ kỳ nhận, cạnh số tiền của tuyến đó. Lưu mét, màn hình hiện km. | P0 | Q18, QĐ 3316 mục 3.4 | Test |
| UP-CLR-20 | Sao kê và dòng kỳ của version cũ phải giữ nguyên số tiền, sản lượng, người xác nhận hoặc từ chối, thời điểm và lý do. Không sửa, không xóa. Người xem sao kê xem được các version cũ của tổ chức mình. | P0 | Q16, trả lời 17/10/2026 | Test |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblPassAllocation`, `tblPassAllocationLine`, `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval` | Ghi | Có |
| Vé miễn phí tháng, quỹ không đi, lịch, khấu trừ, chi trả | — | Giấy |

Thay đổi so với migration V11, theo câu trả lời ngày 17/10/2026:

| Bảng | Thay đổi | Yêu cầu |
|---|---|---|
| `tblOperatorStatement` | Thêm `RunVersion`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment`. Thêm trạng thái `CONFIRMED`, `DISPUTED`, `SUPERSEDED`. Unique đổi thành `(SettlementRunId, OrganizationId, RunVersion)` | UP-CLR-13, 14, 20 |
| `tblSettlementLine` | Thêm `RunVersion` | UP-CLR-14, 20 |
| `tblSettlementApproval` | Thêm `RunVersion` | UP-CLR-16 |
| `tblSettlementRun` | Unique `(PeriodType, PeriodStart)` khi `RunType = 'REGULAR'` và `Status <> 'VOID'`. Trigger cấm sửa số khi `APPROVED` | UP-CLR-08, 17 |
| `tblOperatorStatement`, `tblSettlementLine` | Trigger cấm sửa số và cấm xóa dòng có `RunVersion` nhỏ hơn `RunVersion` của kỳ. Mỗi version có `StatementNo` riêng | UP-CLR-20 |

Phần bù trừ vẫn 6 bảng P0. Không thêm bảng mới.

### 3.2 Thuộc tính chất lượng

Chạy lại cùng chuyến và cùng giá thì ra cùng các dòng. Công thức không nằm trong màn hình.

### 3.3 Máy trạng thái

| Từ | Sang | Khi nào | Ai |
|---|---|---|---|
| `DRAFT` | `CALCULATED` | Tính xong dòng kỳ và sao kê | Người lập (`SETTLEMENT:RUN`) |
| `CALCULATED` | `PENDING_APPROVAL` | Mọi sao kê `CONFIRMED` ở `RunVersion` hiện tại | Người lập |
| `CALCULATED` | `DRAFT` | Có sao kê `DISPUTED` | Hệ thống |
| `PENDING_APPROVAL` | `PENDING_APPROVAL` | Bước 1 `APPROVED` | `CLEARING_APPROVER` |
| `PENDING_APPROVAL` | `APPROVED` | Bước 2 `APPROVED` | `REGULATOR_APPROVER` |
| `PENDING_APPROVAL` | `REJECTED` → `DRAFT` | Một bước `REJECTED` | Người duyệt bước đó |

Trạng thái sao kê: `DRAFT` → `CONFIRMED` hoặc `DISPUTED` → `FINAL` khi kỳ `APPROVED`. Kỳ tính lại thì mọi sao kê của version cũ, kể cả sao kê đã `CONFIRMED`, chuyển `SUPERSEDED`.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-CLR-04 | Một vé, hai tuyến, đúng trọng số đã cho | 216.585 và 83.415 |
| UP-CLR-04 | Vé 500.000đ, một cửa sổ. Buýt 20 lượt, 50.000 m. Metro 10 lượt, 40.000 m. Trọng số 82.500.000 và 114.000.000 milli-VND | Buýt 209.924, metro 290.076, tổng 500.000 (Q17) |
| UP-CLR-05 | Cộng các dòng | Bằng phần giá của cửa sổ |
| UP-CLR-07 | Người lập bấm duyệt | Bị từ chối |
| UP-CLR-09 | Vé tháng 500.000đ kích hoạt 15/10, 30 ngày hiệu lực: 17 ngày tháng 10, 13 ngày tháng 11 | Cửa sổ tháng 10 = 283.333, tháng 11 = 216.667, tổng 500.000 |
| UP-CLR-10 | Chuyến ngày 14/11 trước giờ `ValidTo` của vé kích hoạt 15/10 | Thuộc cửa sổ tháng 11 |
| UP-CLR-11 | Cửa sổ tháng 11 không có chuyến | `UNALLOCATED_POOL`, không có dòng kỳ |
| UP-CLR-14 | Trình duyệt khi còn một sao kê chưa xác nhận | Bị từ chối |
| UP-CLR-14 | Nhà vận hành từ chối sao kê, có lý do | Kỳ về `DRAFT` |
| UP-CLR-15 | Cùng một người duyệt bước 1 rồi bước 2 | Bước 2 bị từ chối |
| UP-CLR-16 | Bước 1 duyệt ở version 1, bước 2 từ chối, tính lại thành version 2, rồi duyệt bước 2 | Bị từ chối vì version 2 chưa có bước 1 |
| UP-CLR-17 | Tạo kỳ `REGULAR` thứ hai cho cùng tháng | Bị từ chối |
| UP-CLR-19 | Mở sao kê của bài 500.000đ | Buýt 20 lượt, 50 km. Metro 10 lượt, 40 km |
| UP-CLR-20 | Nhà vận hành từ chối sao kê version 1, người lập tính lại | Sao kê version 1 còn nguyên số, lý do, trạng thái `SUPERSEDED`. Sao kê version 2 ở `DRAFT` |
| UP-CLR-20 | Sửa số tiền của sao kê `SUPERSEDED` | Bị từ chối |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q2 | Cửa sổ vé dài hạn | Kỳ nào nhận tiền | Vé dài hạn ngoài phạm vi sản phẩm. Nếu sau này bán, đề xuất dùng luật Q14 |
| Q3 | Chia doanh thu vé miễn phí về tuyến | Bảng giấy `tblFreeTicketAllocationLine` | |
| Q4 | Phí cổng thanh toán có trừ trước khi chia | Khấu trừ, để giấy. Ghi chú cuối Phụ lục IV QĐ 3316: giá đã gồm phí trung gian thanh toán | |
| Q5 | Vé thời gian không đi lần nào, hoặc một cửa sổ không có chuyến, tiền thuộc về ai | Quỹ chưa phân bổ, để giấy. Luật Q14 làm trường hợp này hay gặp hơn | |
| Q8 | Quên quẹt ra thì `b` của vé thời gian | Tử số DTi | |
| Q10 | Nhóm nào tính là người dùng vé tháng trong công thức miễn | Để giấy | |
| Q11 | Demo có trả theo lượt bằng ví hoặc tiền mặt không | Có thì kỳ có dòng `SINGLE_RIDE` (UP-CLR-02) và `CASH_OFFSET`. Không thì sao kê chỉ có `PASS_PRORATA` | |
| Q12 | Seed có mấy nhà vận hành và có tổ chức `CLEARING_CENTER`, `REGULATOR` không | Sao kê theo tổ chức và hai cấp duyệt cần ít nhất hai nhà vận hành và hai tổ chức duyệt | 17/10/2026: hai nhà vận hành (Transerco, Metro), Trung tâm QL&ĐH (`CLEARING_CENTER`), Sở Xây dựng (`REGULATOR`), Sở Tài chính. Xem [srs-01](srs-01-dang-nhap.md) §3.3 |
| Q13 | `tblApprovalPolicy` không có trong P0. Hai bước duyệt viết cứng trong service, hay thêm bảng | UP-CLR-06. Thêm bảng thì phải đổi danh sách P0. Q15 giữ hai cấp, nên viết cứng là đủ | |
| Q14 | Vé thời gian nằm trong hai tháng chia thế nào | UP-CLR-09, 10, 11 | 17/10/2026: chia giá theo số ngày hiệu lực trong mỗi tháng, rồi DTi trên chuyến của tháng đó |
| Q15 | P0 có thêm bước Sở Tài chính không | UP-CLR-06 | 17/10/2026: giữ hai cấp |
| Q16 | Nhà vận hành có xác nhận sao kê không | UP-CLR-13, 14, 20 | 17/10/2026: có. Chặn trình duyệt. Từ chối kèm lý do thì kỳ về `DRAFT`. Lưu bằng cột trên `tblOperatorStatement`. Mỗi `RunVersion` một bộ sao kê và dòng kỳ, version cũ giữ nguyên số và lý do |
| Q17 | Thêm bài 500.000đ vào kiểm tra | §4 | 17/10/2026: có. Số 209.924 / 290.076 theo luật làm tròn của spec, không dùng 209.900 / 290.100 tính theo phần trăm trong note |
| Q18 | Màn hình sao kê có hiện sản lượng (số lượt, km) theo tuyến không | UP-CLR-19. Đọc từ `tblPassAllocationLine`, không thêm bảng | 17/10/2026: có. aᵢ và bᵢ là căn cứ để nhà vận hành đối soát |
| Q19 | Lấy bản gốc QĐ 3680/QĐ-UBND (quy định kỹ thuật AFC) để kiểm chứng chu kỳ chốt sổ và vai trò FMC | Căn cứ cho báo cáo | 17/10/2026: đã đọc bản gốc, ghi ở [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md). Ký ngày 16/07/2024. Điều 19.1 xác nhận Trung tâm QL&ĐH giao thông vận hành trung tâm thanh toán bù trừ. Điều 15.4 yêu cầu phân chia doanh thu cho từng tuyến, từng đơn vị vận hành. QĐ 3680 **không** quy định mốc chốt sổ 00:00 hay quy trình duyệt, nên hai ý đó trong note không viện dẫn 3680 |

### 5.2 Ngoài phạm vi

Tính doanh thu thẻ miễn phí. Lệnh chuyển tiền. Thẩm định trợ giá của Sở Tài chính.
