# SRS: Chia doanh thu và duyệt

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-08` |
| Phiên bản | 0.3 (30/10/2026, UNI-55: ghi câu trả lời Q11, Q13, Q81–Q100) |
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
| Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`) | Xác nhận hoặc từ chối sao kê của tổ chức mình, có thể đính kèm bằng chứng khi từ chối (Q94) |
| Cán bộ Trung tâm QL&ĐH (`CLEARING_APPROVER`) | Duyệt cấp 1 |
| Cán bộ Sở Xây dựng (`REGULATOR_APPROVER`) | Duyệt cấp 2 |
| Cán bộ Sở Tài chính (`FINANCE_APPROVER`) | Cùng duyệt cấp 2 khi kỳ có trợ giá (Q93) |

### 1.4 Giới hạn

Không code: vé miễn phí theo tháng, quỹ vé không đi, lịch khấu trừ, trừ các khoản, chuyển khoản ra ngân hàng. P0 giữ hai cấp duyệt (Q15). Không có dòng tiền mặt `CASH_OFFSET`, nên tiền mặt trên sao kê và trên kỳ luôn bằng 0 (Q11). Kỳ điều chỉnh `ADJUSTMENT` đã thiết kế, chưa làm (Q88). Người phải duyệt đọc từ bảng cấu hình `tblApprovalPolicy`, sửa bằng migration hoặc seed, không có màn quản trị (Q100). Không có trạng thái `FINALIZED`: `APPROVED` đã khóa số (Q97). Xử lý tranh chấp (domain 09) không làm; nhà vận hành chỉ ghi lý do và đính kèm bằng chứng. Bước thẩm định của Sở Tài chính, phê duyệt của UBND và chi trả qua Kho bạc là luồng trợ giá ngân sách, chỉ mô tả trong báo cáo.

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
| UP-CLR-01 | Hệ thống phải lưu phân bổ vé, dòng theo tuyến, kỳ quyết toán, dòng kỳ, sao kê, bằng chứng đính kèm sao kê, cấu hình người duyệt, và các bước duyệt. | P0 | 08, P0, Q94, Q100 | Xem xét migration |
| UP-CLR-02 | Vé lượt phải ghi doanh thu trực tiếp cho tuyến của chuyến, không chia DTi. Mỗi (tổ chức, tuyến, ngày vận hành) một dòng `SINGLE_RIDE`, có `SourceRideBusinessDate`. | P0 | 08 §1, Q83 | Test |
| UP-CLR-03 | Vé thời gian phải chia theo công thức DTi đã ghi ở domain 08. Trọng số dùng số nguyên milli-VND. | P0 | 08 §1 | Test |
| UP-CLR-04 | Với vé 300.000đ, trọng số metro 651.200 và buýt 250.800, hai dòng phải là 216.585 và 83.415. Tổng bằng 300.000. | P0 | 00 §5 | Test |
| UP-CLR-05 | Tổng các dòng phân bổ của một cửa sổ phải bằng phần giá của cửa sổ đó. | P0 | 08 §1 | Test |
| UP-CLR-06 | Kỳ phải qua đúng hai cấp. Cấp 1: Trung tâm QL&ĐH. Cấp 2: Sở Xây dựng; kỳ có `TotalSubsidyVnd > 0` thì cấp 2 cần thêm Sở Tài chính, hai Sở duyệt độc lập, thứ tự nào cũng được. Người phải duyệt lấy từ `tblApprovalPolicy` (UP-CLR-28). | P0 | 00 §2, Q15, Q93, Q100 | Test |
| UP-CLR-07 | Người tạo kỳ không được là người duyệt kỳ đó. | P0 | 00 §4 | Test |
| UP-CLR-08 | Sau khi duyệt, số của kỳ không sửa. Điều chỉnh là một kỳ mới. P0 chỉ chặn sửa. Kỳ `ADJUSTMENT` đã thiết kế, chưa làm. | P0 | 08 §3, bảng sai lệch, Q88 | Test |
| UP-CLR-09 | Vé thời gian phải có một cửa sổ phân bổ cho mỗi tháng dương lịch mà thời hạn vé chạm tới. Phần giá của cửa sổ = giá vé đã trả × số ngày hiệu lực rơi vào tháng đó / số ngày hiệu lực của sản phẩm. Phần giá chia theo cùng luật phần dư lớn nhất của UP-CLR-03, bằng nhau thì theo `WindowStart`. Tổng phần giá các cửa sổ bằng giá vé đã trả. | P0 | Q14 | Test |
| UP-CLR-10 | DTi của một cửa sổ chỉ dùng chuyến của vé có `BusinessDate` trong cửa sổ. Cửa sổ cuối kéo đến ngày của `ValidTo`. | P0 | Q14, 06 §4.4 | Test |
| UP-CLR-11 | Kỳ tháng nhận mọi phân bổ có `WindowEnd` trong kỳ và chưa thuộc kỳ nào. Cửa sổ có tổng trọng số 0 ghi `UNALLOCATED_POOL` và không sinh dòng kỳ. | P0 | 08 §6 bước 3, Q5 | Test |
| UP-CLR-12 | Tổng dòng `PASS_PRORATA` của một tổ chức trong kỳ phải bằng tổng `AllocatedAmountVnd` của các dòng phân bổ thuộc tổ chức đó trong các phân bổ kỳ nhận. `GrossRevenueVnd` của sao kê bằng tổng dòng kỳ `CR` loại doanh thu của tổ chức. | P0 | 08 §4.10, QĐ 3316 mục 3.4 | Test |
| UP-CLR-13 | Kế toán nhà vận hành phải xác nhận hoặc từ chối sao kê của tổ chức mình. Từ chối phải ghi lý do. | P0 | Q16 | Test |
| UP-CLR-14 | Kỳ chỉ được trình duyệt (`CALCULATED → PENDING_APPROVAL`) khi mọi sao kê của `RunVersion` hiện tại đã `CONFIRMED`. Có sao kê `DISPUTED` thì kỳ vẫn ở `CALCULATED`, không trình được, đến khi người lập tính lại (Q98). Tính lại thì `RunVersion` tăng, hệ thống tạo bộ sao kê và dòng kỳ mới cho version mới, bộ của version cũ chuyển `SUPERSEDED`. | P0 | Q16, Q98 | Test |
| UP-CLR-15 | Mọi người duyệt trong cùng một `RunVersion` phải là những người khác nhau, và khác người lập kỳ. | P0 | §1.1, Q100c | Test |
| UP-CLR-16 | Mỗi lượt duyệt phải ghi `RunVersion`. Chỉ lượt duyệt cùng `RunVersion` hiện tại của kỳ mới được tính. | P0 | 08 §4.12 luật 3 | Test |
| UP-CLR-17 | Mỗi `(PeriodType, PeriodStart)` chỉ có một kỳ `REGULAR` chưa `VOID`. | P0 | 08 §3 | Test |
| UP-CLR-18 | P0 không tính doanh thu vé miễn phí. Chuyến của thẻ miễn phí không sinh dòng kỳ. `TotalSubsidyVnd` và `SubsidyRevenueVnd` bằng 0. | P0 | §1.4, ADR-0001 | Test |
| UP-CLR-19 | Sao kê phải hiện theo từng tuyến và phương thức: số lượt lên (aᵢ, tổng `BoardingsCount`) và tổng cự ly (bᵢ, tổng `TotalDistanceM`) của các dòng phân bổ kỳ nhận, cạnh số tiền của tuyến đó. Lưu mét, màn hình hiện km. | P0 | Q18, QĐ 3316 mục 3.4 | Test |
| UP-CLR-20 | Sao kê và dòng kỳ của version cũ phải giữ nguyên số tiền, sản lượng, người xác nhận hoặc từ chối, thời điểm và lý do. Không sửa, không xóa. Người xem sao kê xem được các version cũ của tổ chức mình. | P0 | Q16, trả lời 17/10/2026 | Test |
| UP-CLR-21 | `InputDataHash` của kỳ là SHA-256 của các `PassAllocationId` và `RideId` vé lượt mà kỳ nhận, sắp xếp tăng dần. | P0 | 08 §4.8, Q82 | Test |
| UP-CLR-22 | Người duyệt từ chối thì kỳ lưu `REJECTED`, lượt từ chối phải có lý do. Người lập phải tính lại: `RunVersion` tăng, kỳ đi `REJECTED → DRAFT → CALCULATED`, kế toán nhà vận hành xác nhận lại sao kê mới, rồi duyệt lại từ bước 1. Không trình lại cùng version. | P0 | 08 §4.8, §4.12, Q84 | Test |
| UP-CLR-23 | `RunNo` = `CLR-<PeriodStart dạng yyyyMMdd>-<số thứ tự 3 chữ số>`, ví dụ kỳ tháng 10/2026 là `CLR-20261001-001`. `StatementNo` = `<RunNo>-<OrganizationCode>-V<RunVersion>`, ví dụ `CLR-20261001-001-TRANSERCO-V1`. | P0 | 08 §4.8, §4.10, Q85 | Test |
| UP-CLR-24 | P0 chỉ có kỳ `MONTHLY`. Người lập được tạo kỳ cho tháng hiện tại. | P0 | Q86 | Test |
| UP-CLR-25 | Mỗi tổ chức có `IsSettlementParty = true` có một sao kê trong mỗi version của kỳ, kể cả khi mọi số bằng 0. | P0 | 08 §4.10, 02 §4.1, Q87 | Test |
| UP-CLR-26 | Lúc trình duyệt và trước mỗi lượt duyệt, hệ thống tính lại `InputDataHash` từ dữ liệu đầu vào hiện tại. Khác hash đã lưu thì không trình, không ghi lượt duyệt, và yêu cầu tính lại version mới. Nếu kỳ đang `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`, hệ thống tự chuyển kỳ sang `REJECTED` với lý do "dữ liệu đầu vào đã đổi" (Q101). | P0 | Q95, Q101, UP-CLR-21 | Test |
| UP-CLR-27 | Kỳ chuyển `PENDING_APPROVAL → LEVEL_1_APPROVED` khi mọi dòng cấu hình cấp 1 phải áp dụng đã có lượt `APPROVED` ở `RunVersion` hiện tại, và `LEVEL_1_APPROVED → APPROVED` khi mọi dòng cấu hình cấp 2 phải áp dụng đã có lượt `APPROVED`. Một Sở đã duyệt chưa đủ thì kỳ vẫn chờ. | P0 | Q96, Q100c | Test |
| UP-CLR-28 | Người phải duyệt đọc từ `tblApprovalPolicy`: dòng `AppliesWhen = 'ALWAYS'` luôn áp dụng, dòng `AppliesWhen = 'HAS_SUBSIDY'` chỉ áp dụng khi `TotalSubsidyVnd > 0`. Người duyệt phải có `RequiredRoleCode` và thuộc tổ chức loại `RequiredOrganizationType` của dòng đó. Mỗi dòng có tối đa một lượt `APPROVED` trên một `RunVersion`. Seed 3 dòng: cấp 1 `CLEARING_APPROVER` (`ALWAYS`), cấp 2 `REGULATOR_APPROVER` (`ALWAYS`), cấp 2 `FINANCE_APPROVER` (`HAS_SUBSIDY`). | P0 | Q93, Q100a–d | Test |
| UP-CLR-29 | Khi từ chối sao kê, kế toán nhà vận hành có thể đính kèm tệp PDF, PNG, JPG, tối đa 5 MB mỗi tệp và 5 tệp mỗi sao kê (giới hạn đọc từ `.env`). Hệ thống lưu trữ tệp trên Supabase Storage và lưu `Sha256` của tệp vào CSDL. Tải lên được đến khi gửi quyết định từ chối. Sau đó không xóa, không thay. Tệp đi theo version của sao kê và giữ khi sao kê `SUPERSEDED`. Người có `SETTLEMENT:READ` đúng phạm vi tổ chức xem và tải được. | P0 | Q94a–f | Test |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblPassAllocation`, `tblPassAllocationLine`, `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval`, `tblStatementEvidence` (Q94a) | Ghi | Có |
| `tblApprovalPolicy` (Q100) | Đọc; ghi bằng migration hoặc seed | Có |
| Vé miễn phí tháng, quỹ không đi, lịch, khấu trừ, chi trả | — | Giấy |

Thay đổi so với migration V11, theo câu trả lời ngày 17/10/2026:

| Bảng | Thay đổi | Yêu cầu |
|---|---|---|
| `tblOperatorStatement` | Thêm `RunVersion`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment`. Thêm trạng thái `CONFIRMED`, `DISPUTED`, `SUPERSEDED`. Unique đổi thành `(SettlementRunId, OrganizationId, RunVersion)`. `StatementNo` nới thành `varchar(60)` (31/10/2026, UNI-64 Q4) | UP-CLR-13, 14, 20, 23 |
| `tblSettlementLine` | Thêm `RunVersion` | UP-CLR-14, 20 |
| `tblSettlementApproval` | Thêm `RunVersion`. CHECK `Decision <> 'REJECTED' OR Comment IS NOT NULL` (30/10/2026, Q84). Thêm `ApprovalPolicyId` (FK, NN) và unique `(SettlementRunId, RunVersion, ApprovalPolicyId)` khi `Decision = 'APPROVED'` (30/10/2026, Q100b) | UP-CLR-16, 22, 28 |
| `tblSettlementRun` | Unique `(PeriodType, PeriodStart)` khi `RunType = 'REGULAR'` và `Status <> 'VOID'`. Trigger cấm sửa số khi `APPROVED`. CHECK `Status` thêm `LEVEL_1_APPROVED` (30/10/2026, Q96) | UP-CLR-08, 17, 27 |
| `tblApprovalPolicy` (bảng mới ở P0, 30/10/2026) | Tạo theo 08 §4.11, thêm cột `AppliesWhen`, khóa sửa thành PK `ApprovalPolicyId` và unique `(PolicyCode, StepNo, RequiredRoleCode)`. Seed 3 dòng | UP-CLR-28 |
| `tblStatementEvidence` (bảng mới, 30/10/2026) | Tạo theo 08 §4.14 | UP-CLR-29 |
| `tblOperatorStatement`, `tblSettlementLine` | Trigger cấm sửa số và cấm xóa dòng có `RunVersion` nhỏ hơn `RunVersion` của kỳ. Mỗi version có `StatementNo` riêng | UP-CLR-20 |

Phần bù trừ có 8 bảng P0: 6 bảng cũ cộng `tblApprovalPolicy` (Q100) và `tblStatementEvidence` (Q94a), thêm ngày 30/10/2026.

Tệp đính kèm lưu trên kho đối tượng Supabase Storage, cấu hình URL, API Key và bucket đọc từ `.env`. Code gọi qua interface `EvidenceStorage` (Q94b, cập nhật lưu trữ Supabase 01/11/2026).

Dữ liệu demo khi bên cung cấp chưa xong (Q81, Q89–Q91): task của Kiên viết chữ ký giao diện `PassAllocation` và một bản cài tạm đọc, đánh dấu trên `tblPassAllocation`. Tuấn Anh viết bản thật trong task phân bổ và nhận lại bản tạm. Một seeder demo (chỉ chạy khi bật biến môi trường, không phải migration, id cố định, gặp dữ liệu đã có thì bỏ qua) tạo tạm 1 tuyến buýt, 1 tuyến metro, vé trong `tblPassengerTicket`, phân bổ và dòng phân bổ của hai bài 300.000đ và 500.000đ. `SINGLE_RIDE` chỉ kiểm bằng bản giả `RideQuery` trong test, đến khi Bảo xong.

### 3.2 Thuộc tính chất lượng

Chạy lại cùng chuyến và cùng giá thì ra cùng các dòng. Công thức không nằm trong màn hình.

### 3.3 Máy trạng thái

| Từ | Sang | Khi nào | Ai |
|---|---|---|---|
| `DRAFT` | `CALCULATED` | Tính xong dòng kỳ và sao kê, lưu `InputDataHash` | Người lập (`SETTLEMENT:RUN`) |
| `CALCULATED` | `CALCULATED` | Có sao kê `DISPUTED`: kỳ đứng yên, không trình được (Q98) | — |
| `CALCULATED` | `DRAFT` → `CALCULATED` | Tính lại, `RunVersion` tăng, bộ sao kê mới ở `DRAFT` | Người lập |
| `CALCULATED` | `PENDING_APPROVAL` | Mọi sao kê `CONFIRMED` ở `RunVersion` hiện tại và `InputDataHash` không đổi (Q95) | Người lập |
| `PENDING_APPROVAL` | `LEVEL_1_APPROVED` | Mọi dòng cấu hình cấp 1 phải áp dụng đã `APPROVED` (Q96, Q100c) | `CLEARING_APPROVER` |
| `LEVEL_1_APPROVED` | `APPROVED` | Mọi dòng cấu hình cấp 2 phải áp dụng đã `APPROVED`, thứ tự nào cũng được: Sở Xây dựng, và Sở Tài chính nếu kỳ có trợ giá (Q93) | `REGULATOR_APPROVER`, `FINANCE_APPROVER` |
| `PENDING_APPROVAL`, `LEVEL_1_APPROVED` | `REJECTED` | Một lượt `REJECTED`, có lý do (Q84) | Người duyệt lượt đó |
| `PENDING_APPROVAL`, `LEVEL_1_APPROVED` | `REJECTED` | Lượt duyệt phát hiện `InputDataHash` lệch, lý do "dữ liệu đầu vào đã đổi" (Q101) | Hệ thống |
| `REJECTED` | `DRAFT` → `CALCULATED` | Tính lại, `RunVersion` tăng, bộ sao kê mới ở `DRAFT` (Q84) | Người lập |

Mỗi lượt duyệt kiểm lại `InputDataHash` trước khi ghi (UP-CLR-26). Hash lệch lúc đang chờ duyệt thì hệ thống tự chuyển kỳ sang `REJECTED` (Q101). Lý do này ghi ở đâu (lượt `REJECTED` của tài khoản `SYSTEM`, hay `tblSystemLog`) chốt ở bước 1 của task code.

Không có trạng thái `FINALIZED`. `APPROVED` đã khóa số; dấu vết người duyệt, thời điểm, version nằm ở `tblSettlementApproval` (Q97).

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
| UP-CLR-14 | Nhà vận hành từ chối sao kê, có lý do | Kỳ vẫn `CALCULATED`. Trình duyệt bị từ chối |
| UP-CLR-15 | Cùng một người duyệt cấp 1 rồi cấp 2 | Lượt cấp 2 bị từ chối |
| UP-CLR-16 | Bước 1 duyệt ở version 1, bước 2 từ chối, tính lại thành version 2, rồi duyệt bước 2 | Bị từ chối vì version 2 chưa có bước 1 |
| UP-CLR-17 | Tạo kỳ `REGULAR` thứ hai cho cùng tháng | Bị từ chối |
| UP-CLR-19 | Mở sao kê của bài 500.000đ | Buýt 20 lượt, 50 km. Metro 10 lượt, 40 km |
| UP-CLR-20 | Nhà vận hành từ chối sao kê version 1, người lập tính lại | Sao kê version 1 còn nguyên số, lý do, trạng thái `SUPERSEDED`. Sao kê version 2 ở `DRAFT` |
| UP-CLR-20 | Sửa số tiền của sao kê `SUPERSEDED` | Bị từ chối |
| UP-CLR-22 | Người duyệt từ chối mà không ghi lý do | Bị từ chối |
| UP-CLR-22 | Người duyệt bước 2 từ chối có lý do | Kỳ ở `REJECTED`. Trình lại chưa tính lại thì bị từ chối |
| UP-CLR-23 | Tạo kỳ tháng 10/2026 đầu tiên | `RunNo` = `CLR-20261001-001`. Sao kê Transerco version 1 là `CLR-20261001-001-TRANSERCO-V1` |
| UP-CLR-25 | Tính kỳ khi một nhà vận hành không có dòng nào | Vẫn có sao kê của tổ chức đó, mọi số bằng 0 |
| UP-CLR-26 | Đổi tập phân bổ đầu vào sau khi tính, rồi trình duyệt | Bị từ chối, yêu cầu tính lại |
| UP-CLR-26 | Đổi tập phân bổ đầu vào khi kỳ đang `PENDING_APPROVAL`, rồi cấp 1 bấm duyệt | Không ghi lượt duyệt. Kỳ `REJECTED`, lý do "dữ liệu đầu vào đã đổi" |
| UP-CLR-27 | Cấp 1 duyệt | Kỳ `LEVEL_1_APPROVED` |
| UP-CLR-27, 28 | Kỳ không có trợ giá, Sở Xây dựng duyệt | Kỳ `APPROVED` |
| UP-CLR-28 | Kỳ có `TotalSubsidyVnd > 0` (unit test hàm "ai phải duyệt"), chỉ Sở Xây dựng duyệt | Chưa `APPROVED`, còn chờ Sở Tài chính |
| UP-CLR-28 | Kỳ có trợ giá, Sở Tài chính duyệt trước rồi Sở Xây dựng | `APPROVED` |
| UP-CLR-28 | Cán bộ `FINANCE_VIEWER` gọi duyệt | Bị từ chối |
| UP-CLR-29 | Đính kèm tệp 6 MB, tệp `.docx`, hoặc tệp thứ 6 | Bị từ chối |
| UP-CLR-29 | Xóa tệp sau khi đã gửi từ chối | Bị từ chối |
| UP-CLR-29 | Kế toán Metro tải tệp của sao kê Transerco | Bị từ chối |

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
| Q11 | Demo có trả theo lượt bằng ví hoặc tiền mặt không | Có thì kỳ có dòng `SINGLE_RIDE` (UP-CLR-02) và `CASH_OFFSET`. Không thì sao kê chỉ có `PASS_PRORATA` | 28/10/2026 (UNI-27 Q10): có trả theo lượt bằng ví cho buýt điện tử và metro, nên có dòng `SINGLE_RIDE`. 30/10/2026 (UNI-55): "Bỏ không làm dòng tiền mặt". Không có dòng `CASH_OFFSET`, `CashCollectedVnd` và `TotalCashCollectedVnd` bằng 0, Kiên không gọi `SalesQuery` lấy tiền mặt. Luật cước tiền mặt (buýt 1 km = 4.000đ) không đổi |
| Q12 | Seed có mấy nhà vận hành và có tổ chức `CLEARING_CENTER`, `REGULATOR` không | Sao kê theo tổ chức và hai cấp duyệt cần ít nhất hai nhà vận hành và hai tổ chức duyệt | 17/10/2026: hai nhà vận hành (Transerco, Metro), Trung tâm QL&ĐH (`CLEARING_CENTER`), Sở Xây dựng (`REGULATOR`), Sở Tài chính. Xem [srs-01](srs-01-dang-nhap.md) §3.3 |
| Q13 | `tblApprovalPolicy` không có trong P0. Hai bước duyệt viết cứng trong service, hay thêm bảng | UP-CLR-06. Thêm bảng thì phải đổi danh sách P0. Q15 giữ hai cấp, nên viết cứng là đủ | 30/10/2026 (UNI-55): "duyệt" viết cứng. **Đổi cùng ngày bằng Q100:** "duyệt B", đưa `tblApprovalPolicy` vào P0, service đọc bảng |
| Q14 | Vé thời gian nằm trong hai tháng chia thế nào | UP-CLR-09, 10, 11 | 17/10/2026: chia giá theo số ngày hiệu lực trong mỗi tháng, rồi DTi trên chuyến của tháng đó |
| Q15 | P0 có thêm bước Sở Tài chính không | UP-CLR-06 | 17/10/2026: giữ hai cấp. Bổ sung 30/10/2026 bằng Q93: vẫn hai cấp, Sở Tài chính cùng duyệt cấp 2 khi kỳ có trợ giá |
| Q16 | Nhà vận hành có xác nhận sao kê không | UP-CLR-13, 14, 20 | 17/10/2026: có. Chặn trình duyệt. Từ chối kèm lý do thì kỳ về `DRAFT` (**sửa 30/10/2026 bằng Q98:** kỳ giữ `CALCULATED` đến khi tính lại). Lưu bằng cột trên `tblOperatorStatement`. Mỗi `RunVersion` một bộ sao kê và dòng kỳ, version cũ giữ nguyên số và lý do |
| Q17 | Thêm bài 500.000đ vào kiểm tra | §4 | 17/10/2026: có. Số 209.924 / 290.076 theo luật làm tròn của spec, không dùng 209.900 / 290.100 tính theo phần trăm trong note |
| Q18 | Màn hình sao kê có hiện sản lượng (số lượt, km) theo tuyến không | UP-CLR-19. Đọc từ `tblPassAllocationLine`, không thêm bảng | 17/10/2026: có. aᵢ và bᵢ là căn cứ để nhà vận hành đối soát |
| Q81 | Ai đánh dấu phân bổ đã vào kỳ (`tblPassAllocation.Status = INCLUDED_IN_SETTLEMENT`, `SettlementRunId`)? Bảng của Tuấn Anh, nhưng chỉ kỳ của Kiên biết lúc nào nhận | UP-CLR-11, giao diện `PassAllocation` | 30/10/2026 (UNI-55): "chọn đề xuất A". `PassAllocation` có hai hàm: đọc phân bổ có `WindowEnd` trong kỳ và chưa thuộc kỳ nào (hoặc thuộc chính kỳ này, khi tính lại), và đánh dấu đã vào kỳ. Kiên viết chữ ký và một bản tạm. Tuấn Anh viết bản thật trong task phân bổ và nhận lại bản tạm |
| Q82 | `InputDataHash` băm gì | UP-CLR-21 | 30/10/2026 (UNI-55): "duyệt". SHA-256 của các `PassAllocationId` và `RideId` vé lượt, sắp xếp tăng dần |
| Q83 | `SINGLE_RIDE` gom theo mức nào | UP-CLR-02 | 30/10/2026 (UNI-55): "chọn A". Theo (tổ chức, tuyến, ngày vận hành), điền `SourceRideBusinessDate` |
| Q84 | Người duyệt từ chối thì sao | UP-CLR-16, 22, §3.3 | 30/10/2026 (UNI-55): "Q84 duyệt đề xuất". Lưu `REJECTED`. Bắt buộc tính lại version mới, kế toán xác nhận lại, duyệt lại từ bước 1. Từ chối phải ghi lý do |
| Q85 | Mẫu `RunNo` và `StatementNo` | UP-CLR-23 | 30/10/2026 (UNI-55): "Q85a duyệt" (ngày trong `RunNo` là `PeriodStart`), "Q85b: duyệt" (`StatementNo` = `<RunNo>-<mã tổ chức>-V<version>`) |
| Q86 | P0 có kỳ `DAILY` không, được tạo kỳ tháng chưa hết không | UP-CLR-24 | 30/10/2026 (UNI-55): "duyệt". Chỉ `MONTHLY`, được tạo kỳ tháng hiện tại để demo |
| Q87 | Tạo sao kê cho tổ chức nào | UP-CLR-25 | 30/10/2026 (UNI-55): "duyệt". Mọi tổ chức `IsSettlementParty = true` (Transerco, Metro), kể cả khi bằng 0 |
| Q88 | Kỳ `ADJUSTMENT` có làm ở P0 không | UP-CLR-08 | 30/10/2026 (UNI-55): "duyệt". Chỉ chặn sửa sau duyệt. Kỳ `ADJUSTMENT` đã thiết kế, chưa làm |
| Q89 | Seeder lấy tuyến ở đâu khi seed mạng lưới của Bảo chưa merge | Dòng phân bổ cần `RouteId` | 30/10/2026 (UNI-55): "Dữ liệu của task khác thì seed tạm". Seeder demo tạo tạm 1 tuyến buýt và 1 tuyến metro |
| Q90 | Dòng `SINGLE_RIDE` khi `RideQuery` chưa có | UP-CLR-02 | 30/10/2026 (UNI-55): "duyệt". Chỉ kiểm bằng bản giả `RideQuery` trong test. Seeder không ghi `tblRide`. Nối dữ liệu thật khi Bảo xong |
| Q91 | Seeder ghi `tblPassengerTicket` (của Tuấn Anh) | Làm cha cho `tblPassAllocation` | 30/10/2026 (UNI-55): "duyệt". Báo Tuấn Anh, không phải hỏi trước |
| Q93 | Khoản trợ giá vé miễn phí do bên nào của nhà nước duyệt | UP-CLR-06, 27, 28 | 30/10/2026 (UNI-55): "Sở tài chính và sở xây dựng duyệt cấp 2 được không, chỉ áp dụng khi kỳ có trợ giá lớn hơn 0". Q93a: hai Sở duyệt độc lập, thứ tự nào cũng được (theo quy trình người dùng đề xuất). Q93b–d "duyệt": vai trò mới `FINANCE_APPROVER` ở `FINANCE_AUTHORITY`, `FINANCE_VIEWER` vẫn chỉ xem; hai Sở cùng `StepNo = 2`, phân biệt bằng `ApprovalPolicyId`; Sở Tài chính duyệt cả kỳ. Q93e: "seed như cách đã seed ở UNI-13": vai trò và cấu hình trong migration, tài khoản `STC-003` trong `StaffSeeder`. Hàm "ai phải duyệt" có unit test cả kỳ có và không có trợ giá. Demo đi nhánh không trợ giá (UP-CLR-18) |
| Q94 | Nhà vận hành có đính kèm bằng chứng khi từ chối sao kê không | UP-CLR-29 | 30/10/2026 (UNI-55): "chọn B" (làm ở P0). Q94a "duyệt A": bảng mới `tblStatementEvidence`. Q94b: lưu trên kho đối tượng Supabase Storage qua interface `EvidenceStorage`, cấu hình URL, API Key và bucket trong `.env` (người dùng chỉ định ngày 01/11/2026). Q94c "duyệt đề xuất": PDF, PNG, JPG; 5 MB mỗi tệp; 5 tệp mỗi sao kê; giới hạn trong `.env`. Q94d–f "duyệt": tùy chọn; người có `SETTLEMENT:READ` đúng phạm vi xem được; sau khi gửi từ chối không xóa, không thay, đi theo version |
| Q95 | Kiểm "dữ liệu tính toán không thay đổi" khi trình duyệt | UP-CLR-26 | 30/10/2026 (UNI-55): "A". Tính lại `InputDataHash` lúc trình và trước mỗi lượt duyệt, lệch thì từ chối và yêu cầu tính lại |
| Q96 | Thêm trạng thái `LEVEL_1_APPROVED` | UP-CLR-27, §3.3 | 30/10/2026 (UNI-55): "A". Thêm, sửa CHECK bằng migration mới |
| Q97 | Thêm trạng thái `FINALIZED` | §3.3 | 30/10/2026 (UNI-55): "duyệt A". Không thêm, `APPROVED` đã khóa số |
| Q98 | Kỳ ở trạng thái nào khi có sao kê `DISPUTED` | UP-CLR-14, §3.3 | 30/10/2026 (UNI-55): "duyệt" (B). Kỳ giữ `CALCULATED`, không trình được, đến khi người lập tính lại. Thay ý "kỳ về `DRAFT`" của Q16 |
| Q99 | Tách trạng thái kỳ, sao kê, lượt duyệt | — | 30/10/2026 (UNI-55): "duyệt" (A). Giữ các cột đang có: `tblSettlementRun.Status`, `tblOperatorStatement.Status`, `tblSettlementApproval.Decision`, `StepNo`, `RunVersion` |
| Q100 | Người phải duyệt viết cứng hay đọc từ cấu hình | UP-CLR-06, 27, 28 | 30/10/2026 (UNI-55): "duyệt B". `tblApprovalPolicy` vào P0. Q100a–d "duyệt": thêm `AppliesWhen` (`ALWAYS`, `HAS_SUBSIDY`), khóa unique `(PolicyCode, StepNo, RequiredRoleCode)`; `tblSettlementApproval.ApprovalPolicyId`; trạng thái chuyển theo cấu hình, mọi người duyệt trong một version khác nhau và khác người lập; chỉ sửa bằng migration hoặc seed |
| Q101 | Lượt duyệt phát hiện `InputDataHash` lệch khi kỳ đang `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`. Kỳ đi đâu? (a) Hệ thống từ chối ghi lượt duyệt; người duyệt phải bấm từ chối kèm lý do để kỳ thành `REJECTED`. (b) Hệ thống tự chuyển kỳ sang `REJECTED` với lý do "dữ liệu đầu vào đã đổi". (c) Cho người lập tính lại ngay từ `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED` | UP-CLR-26, §3.3 | 30/10/2026 (UNI-55): "Q101 duyệt" (b). Hệ thống tự chuyển kỳ sang `REJECTED`, lý do "dữ liệu đầu vào đã đổi", rồi đi đường tính lại của Q84 |
| Q19 | Lấy bản gốc QĐ 3680/QĐ-UBND (quy định kỹ thuật AFC) để kiểm chứng chu kỳ chốt sổ và vai trò FMC | Căn cứ cho báo cáo | 17/10/2026: đã đọc bản gốc, ghi ở [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md). Ký ngày 16/07/2024. Điều 19.1 xác nhận Trung tâm QL&ĐH giao thông vận hành trung tâm thanh toán bù trừ. Điều 15.4 yêu cầu phân chia doanh thu cho từng tuyến, từng đơn vị vận hành. QĐ 3680 **không** quy định mốc chốt sổ 00:00 hay quy trình duyệt, nên hai ý đó trong note không viện dẫn 3680 |

### 5.2 Ngoài phạm vi

Tính doanh thu thẻ miễn phí. Lệnh chuyển tiền. Thẩm định trợ giá của Sở Tài chính.
