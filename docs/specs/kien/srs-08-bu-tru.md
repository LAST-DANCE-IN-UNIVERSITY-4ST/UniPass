# SRS: Chia doanh thu và duyệt

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-08` |
| Phiên bản | 0.4 (04/11/2026, UNI-73: đồng bộ với [quy trình nghiệp vụ kỳ, duyệt sao kê](../../report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md), thêm UP-CLR-30..33, Q102–Q113; review R1-R5: UP-CLR-34, Q114–Q118; 05/11/2026: UP-CLR-35, Q119) |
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
| Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`) | Xác nhận hoặc từ chối sao kê của tổ chức mình. Từ chối phải kèm ít nhất 1 tệp (UP-CLR-33). Quá 5 ngày không trả lời thì hệ thống tự xác nhận (UP-CLR-30) |
| Cán bộ Trung tâm QL&ĐH (`CLEARING_APPROVER`) | Duyệt cấp 1 |
| Cán bộ Sở Giao thông Vận tải (`REGULATOR_APPROVER`) | Duyệt cấp 2 |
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
| UP-CLR-06 | Kỳ phải qua đúng hai cấp. Cấp 1: Trung tâm QL&ĐH. Cấp 2: Sở Giao thông Vận tải; kỳ có `TotalSubsidyVnd > 0` thì cấp 2 cần thêm Sở Tài chính, hai Sở duyệt độc lập, thứ tự nào cũng được. Người phải duyệt lấy từ `tblApprovalPolicy` (UP-CLR-28). | P0 | 00 §2, Q15, Q93, Q100 | Test |
| UP-CLR-07 | Người tạo kỳ không được là người duyệt kỳ đó. | P0 | 00 §4 | Test |
| UP-CLR-08 | Sau khi duyệt, số của kỳ không sửa. Điều chỉnh là một kỳ mới. P0 chỉ chặn sửa. Kỳ `ADJUSTMENT` đã thiết kế, chưa làm. | P0 | 08 §3, bảng sai lệch, Q88 | Test |
| UP-CLR-09 | Vé thời gian phải có một cửa sổ phân bổ cho mỗi tháng dương lịch mà thời hạn vé chạm tới. Phần giá của cửa sổ = giá vé đã trả × số ngày hiệu lực rơi vào tháng đó / số ngày hiệu lực của sản phẩm. Phần giá chia theo cùng luật phần dư lớn nhất của UP-CLR-03, bằng nhau thì theo `WindowStart`. Tổng phần giá các cửa sổ bằng giá vé đã trả. | P0 | Q14 | Test |
| UP-CLR-10 | DTi của một cửa sổ chỉ dùng chuyến của vé có `BusinessDate` trong cửa sổ. Cửa sổ cuối kéo đến ngày của `ValidTo`. | P0 | Q14, 06 §4.4 | Test |
| UP-CLR-11 | Kỳ tháng nhận mọi phân bổ có `WindowEnd` trong kỳ và chưa thuộc kỳ nào. Cửa sổ có tổng trọng số 0 ghi `UNALLOCATED_POOL` và không sinh dòng kỳ. | P0 | 08 §6 bước 3, Q5 | Test |
| UP-CLR-11a | Vé đã được hoàn (hoàn chênh lệch khi hồ sơ miễn giảm được duyệt sau khi mua, UNI-90): phần tháng của cửa sổ = giá chia theo ngày − phần hoàn của cửa sổ. Phần hoàn của cửa sổ = tổng các lần hoàn, mỗi lần (một dòng `tblConcessionRefundLine`) chia theo số ngày của từng cửa sổ nằm từ ngày hiệu lực của lần đó trở đi, số dư lớn nhất, hòa thì cửa sổ sớm hơn. Phần hoàn lớn hơn phần cửa sổ thì cắt ở phần cửa sổ (không âm). Cửa sổ đã phân bổ không bị tính lại | P0 | UNI-90 SPECS 4c, 08 §9 (17/11/2026) | Test |
| UP-CLR-12 | Tổng dòng `PASS_PRORATA` của một tổ chức trong kỳ phải bằng tổng `AllocatedAmountVnd` của các dòng phân bổ thuộc tổ chức đó trong các phân bổ kỳ nhận. `GrossRevenueVnd` của sao kê bằng tổng dòng kỳ `CR` loại doanh thu của tổ chức. | P0 | 08 §4.10, QĐ 3316 mục 3.4 | Test |
| UP-CLR-13 | Kế toán nhà vận hành phải xác nhận hoặc từ chối sao kê của tổ chức mình. Từ chối phải ghi lý do và đính kèm ít nhất 1 tệp (UNI-73, UP-CLR-33). Sao kê để quá hạn thì hệ thống tự xác nhận (UP-CLR-30). | P0 | Q16 | Test |
| UP-CLR-14 | Kỳ chỉ được trình duyệt (`CALCULATED → PENDING_APPROVAL`) khi mọi sao kê của `RunVersion` hiện tại đã `CONFIRMED` hoặc `AUTO_CONFIRMED` (UNI-73, UP-CLR-30). Có sao kê `DISPUTED` thì kỳ vẫn ở `CALCULATED`, không trình được, đến khi người lập tính lại (Q98). Tính lại thì `RunVersion` tăng, hệ thống tạo bộ sao kê và dòng kỳ mới cho version mới, bộ của version cũ chuyển `SUPERSEDED`. | P0 | Q16, Q98 | Test |
| UP-CLR-15 | Mọi người duyệt trong cùng một `RunVersion` phải là những người khác nhau, và khác người lập kỳ. | P0 | §1.1, Q100c | Test |
| UP-CLR-16 | Mỗi lượt duyệt phải ghi `RunVersion`. Chỉ lượt duyệt cùng `RunVersion` hiện tại của kỳ mới được tính. | P0 | 08 §4.12 luật 3 | Test |
| UP-CLR-17 | Mỗi `(PeriodType, PeriodStart)` chỉ có một kỳ `REGULAR` chưa `VOID`. | P0 | 08 §3 | Test |
| UP-CLR-18 | Kỳ `MONTHLY` có thêm dòng trợ giá nhà nước (UNI-99): `FREE_IMPUTED` (người miễn theo đối tượng, công thức QĐ 3316 mục 3.3) và `RING1_SUBSIDY` (chuyến buýt Vành đai 1, cước 3.000 + 450/km không làm tròn lên), nguồn `STATE_SUBSIDY`. Trợ giá vào `SubsidyRevenueVnd` và `TotalSubsidyVnd`, không vào doanh thu gộp. Kỳ ngày không có dòng trợ giá. Kỳ không có người miễn thì trợ giá bằng 0 như trước. | P0 | §1.4, UNI-99 Q3, Q11 | Test |
| UP-CLR-18a | Tính lại kỳ hủy bản tính trợ giá cũ và ghi bản mới. Hủy kỳ hủy bản tính của kỳ. Có người miễn mà không có người vé tháng: lỗi `FREE_SUBSIDY_COHORT_EMPTY`. Kỳ không đủ một tháng lịch: `SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED`. Thiếu giá vé tháng ưu tiên: `FREE_SUBSIDY_PRICE_MISSING`. Chuyến Vành đai 1 hoàn tất thiếu quãng đường hoặc cước: `RING1_SUBSIDY_RIDE_INCOMPLETE` | P0 | UNI-99 Q10, Q11 | Test |
| UP-CLR-19 | Sao kê phải hiện theo từng tuyến và phương thức: số lượt lên (aᵢ, tổng `BoardingsCount`) và tổng cự ly (bᵢ, tổng `TotalDistanceM`) của các dòng phân bổ kỳ nhận, cạnh số tiền của tuyến đó. Lưu mét, màn hình hiện km. | P0 | Q18, QĐ 3316 mục 3.4 | Test |
| UP-CLR-20 | Sao kê và dòng kỳ của version cũ phải giữ nguyên số tiền, sản lượng, người xác nhận hoặc từ chối, thời điểm và lý do. Không sửa, không xóa. Người xem sao kê xem được các version cũ của tổ chức mình. | P0 | Q16, trả lời 17/10/2026 | Test |
| UP-CLR-21 | `InputDataHash` của kỳ là SHA-256 của các `PassAllocationId` và `RideId` vé lượt mà kỳ nhận, sắp xếp tăng dần. | P0 | 08 §4.8, Q82 | Test |
| UP-CLR-22 | Người duyệt từ chối thì kỳ lưu `REJECTED`, lượt từ chối phải có lý do và ít nhất 1 tệp đính kèm (UNI-73, UP-CLR-33). Người lập phải tính lại: `RunVersion` tăng, kỳ đi `REJECTED → DRAFT → CALCULATED`, kế toán nhà vận hành xác nhận lại sao kê mới, rồi duyệt lại từ bước 1. Không trình lại cùng version. | P0 | 08 §4.8, §4.12, Q84 | Test |
| UP-CLR-23 | `RunNo` = `CLR-<PeriodStart dạng yyyyMMdd>-<số thứ tự 3 chữ số>`, ví dụ kỳ tháng 10/2026 là `CLR-20261001-001`. `StatementNo` = `<RunNo>-<OrganizationCode>-V<RunVersion>`, ví dụ `CLR-20261001-001-TRANSERCO-V1`. | P0 | 08 §4.8, §4.10, Q85 | Test |
| UP-CLR-24 | P0 chỉ có kỳ `MONTHLY`. Người lập được tạo kỳ cho tháng hiện tại. | P0 | Q86 | Test |
| UP-CLR-25 | Mỗi tổ chức có `IsSettlementParty = true` có một sao kê trong mỗi version của kỳ, kể cả khi mọi số bằng 0. | P0 | 08 §4.10, 02 §4.1, Q87 | Test |
| UP-CLR-26 | Lúc trình duyệt và trước mỗi lượt duyệt, hệ thống tính lại `InputDataHash` từ dữ liệu đầu vào hiện tại. Khác hash đã lưu thì không trình, không ghi lượt duyệt, và yêu cầu tính lại version mới. Nếu kỳ đang `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`, hệ thống tự chuyển kỳ sang `REJECTED` với lý do "dữ liệu đầu vào đã đổi" (Q101). | P0 | Q95, Q101, UP-CLR-21 | Test |
| UP-CLR-27 | Kỳ chuyển `PENDING_APPROVAL → LEVEL_1_APPROVED` khi mọi dòng cấu hình cấp 1 phải áp dụng đã có lượt `APPROVED` ở `RunVersion` hiện tại, và `LEVEL_1_APPROVED → APPROVED` khi mọi dòng cấu hình cấp 2 phải áp dụng đã có lượt `APPROVED`. Một Sở đã duyệt chưa đủ thì kỳ vẫn chờ. | P0 | Q96, Q100c | Test |
| UP-CLR-28 | Người phải duyệt đọc từ `tblApprovalPolicy`: dòng `AppliesWhen = 'ALWAYS'` luôn áp dụng, dòng `AppliesWhen = 'HAS_SUBSIDY'` chỉ áp dụng khi `TotalSubsidyVnd > 0`. Người duyệt phải có `RequiredRoleCode` và thuộc tổ chức loại `RequiredOrganizationType` của dòng đó. Mỗi dòng có tối đa một lượt `APPROVED` trên một `RunVersion`. Seed 3 dòng: cấp 1 `CLEARING_APPROVER` (`ALWAYS`), cấp 2 `REGULATOR_APPROVER` (`ALWAYS`), cấp 2 `FINANCE_APPROVER` (`HAS_SUBSIDY`). | P0 | Q93, Q100a–d | Test |
| UP-CLR-29 | **Sửa 04/11/2026 (UNI-73): loại tệp, số tệp và người đính kèm theo UP-CLR-33.** Khi từ chối sao kê, kế toán nhà vận hành có thể đính kèm tệp PDF, PNG, JPG, tối đa 5 MB mỗi tệp và 5 tệp mỗi sao kê (giới hạn đọc từ `.env`). Hệ thống lưu trữ tệp trên Supabase Storage và lưu `Sha256` của tệp vào CSDL. Tải lên được đến khi gửi quyết định từ chối. Sau đó không xóa, không thay. Tệp đi theo version của sao kê và giữ khi sao kê `SUPERSEDED`. Người có `SETTLEMENT:READ` đúng phạm vi tổ chức xem và tải được. | P0 | Q94a–f | Test |

| UP-CLR-30 | Sao kê `DRAFT` của `RunVersion` hiện tại, thuộc kỳ `CALCULATED`, quá **5 ngày** kể từ `CalculatedAt` của kỳ thì hệ thống chuyển sang `AUTO_CONFIRMED`, `ConfirmedBy` là tài khoản `SYSTEM`, `ConfirmComment` ghi lý do. 5 ngày đếm liên tục theo lịch, chưa loại ngày nghỉ, lễ. Số ngày và chu kỳ quét đọc từ `.env` (`STATEMENT_AUTO_CONFIRM_DAYS`, `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL`). `AUTO_CONFIRMED` tính như đã xác nhận để trình duyệt và thành `FINAL` khi kỳ `APPROVED`. Sau khi tự xác nhận, đơn vị không xác nhận hay từ chối lại được. Tính lại thì bộ sao kê mới có hạn mới. Sao kê hiện `confirmDeadlineAt` và `autoConfirmed` | P0 | QT §7 bước 3, §13.1 mục 1, §13.2; Q102, Q103, Q104, Q107 | Test |
| UP-CLR-31 | Người lập kỳ, người duyệt và nhà vận hành (chỉ đơn vị mình) xem so sánh hai phiên bản của kỳ: số tiền từng tổ chức, tuyến, loại doanh thu ở mỗi phiên bản và chênh lệch (sau trừ trước), số nguyên VND. Mặc định so phiên bản hiện tại với liền trước. Chỉ đọc `tblSettlementLine`, không thêm bảng, không có số lượt lên, cự ly (thuộc `tblPassAllocationLine` của Tuấn Anh, không lưu theo phiên bản) | P0 | QT §13.1 mục 5; Q108, Q109 | Test |
| UP-CLR-32 | Mỗi người dùng xem danh sách việc chờ theo quyền: nhà vận hành thấy sao kê của đơn vị mình cần trả lời và hạn; người lập thấy kỳ cần tính, tính lại hoặc trình duyệt; người duyệt thấy kỳ chờ đúng cấp của mình và sao kê tự xác nhận. Chỉ đọc, không gửi thư hay tin nhắn | P0 | QT §13.1 mục 6, §8; Q110 | Test |
| UP-CLR-33 | Mọi lượt từ chối của người (nhà vận hành từ chối sao kê, người duyệt từ chối kỳ) bắt buộc đính kèm tối thiểu 1 tệp. Xác nhận sao kê và duyệt kỳ có thể đính kèm tệp. Loại tệp PDF, DOCX, XLSX, CSV, PNG, JPG (loại MIME khớp đuôi tệp); tối đa 5 MB mỗi tệp và 5 tệp mỗi lần (dùng `EVIDENCE_MAX_FILE_SIZE_BYTES`, `EVIDENCE_MAX_FILES_PER_STATEMENT`). Tệp của người duyệt tải trước khi quyết định, gắn vào lượt duyệt khi quyết định, sau đó không xóa, không thay. Lượt tự từ chối của hệ thống vì dữ liệu đầu vào đổi không có tệp. Một nơi lưu tệp chung `tblStatementEvidence`. Loại tệp lưu bằng chữ thường. Nhà vận hành không đọc được tệp của người duyệt (Q115). Duyệt kỳ gắn mọi tệp chờ của người duyệt (Q116). Tệp chờ không có quyết định được giữ, thiết kế chưa làm (Q118) | P0 | QT §3 nguyên tắc 8, §7, §10, §13.1 mục 4; Q105, Q106, Q115, Q116, Q118 | Test |
| UP-CLR-35 | Đọc kỳ cần `SETTLEMENT:READ`. Người có phạm vi toàn bộ thấy kỳ đầy đủ. Kế toán nhà vận hành thấy đầu kỳ (không có tổng tiền, mã băm đầu vào, người lập, ghi chú), sao kê và dòng của đơn vị mình; danh sách chỉ gồm kỳ có sao kê của đơn vị mình, kỳ khác 404 | P0 | Q119 | Test |
| UP-CLR-34 | được tự xác nhận trong một giao dịch riêng. Nếu nhà vận hành trả lời cùng lúc, bên ghi sau (hệ thống hoặc nhà vận hành) nhận 409 `CONCURRENT_UPDATE` (khóa lạc quan `RowVersion`), không mất dữ liệu; một sao kê lỗi không làm hỏng các sao kê khác trong lượt quét, lượt sau thử lại | P0 | Q117 | Test |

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
| `tblOperatorStatement` (V26, UNI-73) | Thêm trạng thái `AUTO_CONFIRMED` vào CHECK `Status`; CHECK `ConfirmedBy`/`ConfirmedAt` gồm cả `AUTO_CONFIRMED`; trigger khóa cho `AUTO_CONFIRMED → FINAL` | UP-CLR-30 |
| `tblStatementEvidence` (V26, UNI-73) | `OperatorStatementId` cho phép NULL; thêm `SettlementRunId`, `SettlementApprovalId` (FK, có chỉ mục); CHECK đúng một chủ (sao kê hoặc kỳ); `ContentType` `varchar(100)`; CHECK loại tệp thêm DOCX, XLSX, CSV; trigger khóa tệp đã gắn lượt duyệt. Không đổi tên bảng | UP-CLR-33 |
| `tblOrganization`, `tblRole`, `tblStaff`, `tblUserAccount`, `tblMfaFactor` (V26, UNI-73) | Cập nhật dữ liệu đã seed: mã `SXD` thành `SGTVT`, tên Sở Giao thông Vận tải, mã nhân viên `SGTVT-00n`, email `sgtvt.*`. Không đổi cấu trúc | Q101 |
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
| `CALCULATED` | `CALCULATED` | Sao kê `DRAFT` quá 5 ngày thành `AUTO_CONFIRMED`, kỳ đứng yên (UP-CLR-30) | Hệ thống |
| `CALCULATED` | `PENDING_APPROVAL` | Mọi sao kê `CONFIRMED` hoặc `AUTO_CONFIRMED` ở `RunVersion` hiện tại và `InputDataHash` không đổi (Q95) | Người lập |
| `PENDING_APPROVAL` | `LEVEL_1_APPROVED` | Mọi dòng cấu hình cấp 1 phải áp dụng đã `APPROVED` (Q96, Q100c) | `CLEARING_APPROVER` |
| `LEVEL_1_APPROVED` | `APPROVED` | Mọi dòng cấu hình cấp 2 phải áp dụng đã `APPROVED`, thứ tự nào cũng được: Sở Giao thông Vận tải, và Sở Tài chính nếu kỳ có trợ giá (Q93) | `REGULATOR_APPROVER`, `FINANCE_APPROVER` |
| `PENDING_APPROVAL`, `LEVEL_1_APPROVED` | `REJECTED` | Một lượt `REJECTED`, có lý do (Q84) | Người duyệt lượt đó |
| `PENDING_APPROVAL`, `LEVEL_1_APPROVED` | `REJECTED` | Lượt duyệt phát hiện `InputDataHash` lệch, lý do "dữ liệu đầu vào đã đổi" (Q101) | Hệ thống |
| `REJECTED` | `DRAFT` → `CALCULATED` | Tính lại, `RunVersion` tăng, bộ sao kê mới ở `DRAFT` (Q84) | Người lập |

Mỗi lượt duyệt kiểm lại `InputDataHash` trước khi ghi (UP-CLR-26). Hash lệch lúc đang chờ duyệt thì hệ thống tự chuyển kỳ sang `REJECTED` (Q101). Lý do này ghi ở đâu (lượt `REJECTED` của tài khoản `SYSTEM`, hay `tblSystemLog`) chốt ở bước 1 của task code.

Không có trạng thái `FINALIZED`. `APPROVED` đã khóa số; dấu vết người duyệt, thời điểm, version nằm ở `tblSettlementApproval` (Q97).

Trạng thái sao kê: `DRAFT` → `CONFIRMED`, `AUTO_CONFIRMED` (quá 5 ngày không trả lời, UNI-73) hoặc `DISPUTED` → `FINAL` khi kỳ `APPROVED` (từ `CONFIRMED` hoặc `AUTO_CONFIRMED`). Kỳ tính lại thì mọi sao kê của version cũ, kể cả sao kê đã `CONFIRMED`, chuyển `SUPERSEDED`.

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
| UP-CLR-27, 28 | Kỳ không có trợ giá, Sở Giao thông Vận tải duyệt | Kỳ `APPROVED` |
| UP-CLR-28 | Kỳ có `TotalSubsidyVnd > 0` (unit test hàm "ai phải duyệt"), chỉ Sở Giao thông Vận tải duyệt | Chưa `APPROVED`, còn chờ Sở Tài chính |
| UP-CLR-28 | Kỳ có trợ giá, Sở Tài chính duyệt trước rồi Sở Giao thông Vận tải | `APPROVED` |
| UP-CLR-28 | Cán bộ `FINANCE_VIEWER` gọi duyệt | Bị từ chối |
| UP-CLR-29 | Đính kèm tệp 6 MB, tệp `.docx`, hoặc tệp thứ 6 | Bị từ chối |
| UP-CLR-29 | Xóa tệp sau khi đã gửi từ chối | Bị từ chối |
| UP-CLR-29 | Kế toán Metro tải tệp của sao kê Transerco | Bị từ chối |
| UP-CLR-30 | Kỳ `CALCULATED`, sao kê `DRAFT` đủ 5 ngày kể từ `CalculatedAt`; chạy tự xác nhận | `AUTO_CONFIRMED`, `ConfirmedBy` là `SYSTEM`, kỳ vẫn `CALCULATED` |
| UP-CLR-30 | Sao kê `DRAFT` mới 4 ngày 23 giờ | Không đổi |
| UP-CLR-30 | Sao kê `DISPUTED` quá 5 ngày | Không đổi |
| UP-CLR-30 | Tính lại sau 6 ngày, chạy tự xác nhận ngay | Bộ sao kê mới không tự xác nhận |
| UP-CLR-30 | Sao kê `AUTO_CONFIRMED`, kế toán gọi từ chối hoặc xác nhận | 409 `STATEMENT_NOT_DRAFT` |
| UP-CLR-30, 14 | Một sao kê `CONFIRMED`, một `AUTO_CONFIRMED`, người lập trình duyệt | Kỳ `PENDING_APPROVAL` |
| UP-CLR-30 | Hai cấp duyệt xong khi có sao kê `AUTO_CONFIRMED` | Cả hai sao kê `FINAL` |
| UP-CLR-33 | Từ chối sao kê có lý do, chưa có tệp | 400 `STATEMENT_DISPUTE_EVIDENCE_REQUIRED` |
| UP-CLR-33 | Người duyệt từ chối có lý do, chưa tải tệp | 400 `APPROVAL_REJECT_EVIDENCE_REQUIRED`, kỳ vẫn chờ duyệt |
| UP-CLR-33 | Người duyệt tải 1 tệp rồi từ chối | Kỳ `REJECTED`, lịch sử duyệt có tệp |
| UP-CLR-33 | Tệp `.docx`, `.xlsx`, `.csv`; tệp `.xlsm`; loại MIME không khớp đuôi | Nhận; từ chối; từ chối |
| UP-CLR-33 | Người lập tải tệp quyết định; kỳ `CALCULATED` tải tệp quyết định | 422 `MAKER_CANNOT_APPROVE`; 409 `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` |
| UP-CLR-31 | Kỳ có phiên bản 2, so sánh mặc định | Phiên bản 1 → 2, chênh lệch mỗi tổ chức bằng sau trừ trước; kế toán Metro chỉ thấy Metro; kỳ chỉ có phiên bản 1 thì 404 `SETTLEMENT_VERSION_NOT_FOUND` |
| UP-CLR-32 | Kế toán Transerco, người lập, người duyệt gọi danh sách việc chờ | Mỗi người chỉ thấy việc của mình; người duyệt cấp 2 không thấy kỳ ở cấp 1 |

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
| Q12 | Seed có mấy nhà vận hành và có tổ chức `CLEARING_CENTER`, `REGULATOR` không | Sao kê theo tổ chức và hai cấp duyệt cần ít nhất hai nhà vận hành và hai tổ chức duyệt | 17/10/2026: hai nhà vận hành (Transerco, Metro), Trung tâm QL&ĐH (`CLEARING_CENTER`), Sở Giao thông Vận tải (`REGULATOR`), Sở Tài chính. Xem [srs-01](srs-01-dang-nhap.md) §3.3 |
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
| Q102 | Đổi Sở Xây dựng thành Sở Giao thông Vận tải đến mức nào | UP-CLR-06, 28 | 04/11/2026 (UNI-73 Q1): "Đổi ở tất cả các tài liệu liên quan + tài khoản được seed trong server". Mã tổ chức `SGTVT`, mã nhân viên `SGTVT-00n`, email `sgtvt.*`; migration V26 cập nhật dữ liệu đã seed. Giữ ngoài task: tài liệu của Bảo và Tuấn Anh, chân trang giao diện |
| Q103 | Lưu `AUTO_CONFIRMED`: hạn tính từ đâu, ai là người xác nhận | UP-CLR-30 | 04/11/2026 (UNI-73 Q2): "Đồng ý". Hạn tính khi đọc, không thêm cột. Thực hiện: `CalculatedAt` của kỳ + 5 ngày (cùng lần tính với sao kê, đặt lại khi tính lại). `ConfirmedBy` là tài khoản `SYSTEM` |
| Q104 | Tự xác nhận chạy theo thời gian bằng gì | UP-CLR-30 | 04/11/2026 (UNI-73 Q3): "Duyệt". `@Scheduled` có sẵn trong Spring, không thêm thư viện. Biến `.env`: `STATEMENT_AUTO_CONFIRM_DAYS`, `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL` |
| Q105 | Chỗ lưu tệp của người duyệt | UP-CLR-33 | 04/11/2026 (UNI-73 Q4): "Dùng chung chỗ lưu tệp như cách gửi tệp khi từ chối ... implement sao cho tối ưu cho cả 2". Một bảng chung `tblStatementEvidence`; tải tệp trước, gắn khi quyết định; dùng chung `EvidenceStorage`, `EvidenceValidator` |
| Q106 | Loại tệp, số tệp, mã lỗi | UP-CLR-33 | 04/11/2026 (UNI-73 Q5, Q6, Q7): "Đồng ý". `ContentType` `varchar(100)`; PDF, DOCX, XLSX, CSV, PNG, JPG; dùng lại hai biến `.env` đã có; hai mã lỗi 400 `STATEMENT_DISPUTE_EVIDENCE_REQUIRED`, `APPROVAL_REJECT_EVIDENCE_REQUIRED` |
| Q107 | Hạn 5 ngày, ngày làm việc, mốc, tính lại, từ chối sau tự xác nhận | UP-CLR-30 | 04/11/2026 (QT §13.2): 5 ngày cố định cho mọi đơn vị; tạm thời chưa làm lịch làm việc nên đếm liên tục theo lịch; mốc từ lúc sao kê được sinh; tính lại thì hạn mới; không từ chối sau tự xác nhận |
| Q108 | Hình dạng so sánh hai phiên bản | UP-CLR-31 | 04/11/2026 (UNI-73 Q8): "Đồng ý". Theo tổ chức, tuyến, loại doanh thu. Chỉ số tiền (lượt lên và cự ly thuộc bảng của Tuấn Anh, không theo phiên bản) |
| Q109 | Xác nhận nhanh khi tính lại; tách khoản tranh chấp | §3.3 | 04/11/2026 (QT §13.1 mục 2, 3): giữ nguyên, không làm |
| Q110 | Danh sách việc chờ | UP-CLR-32 | 04/11/2026 (UNI-73 Q9): "A". Một endpoint `GET /settlement-tasks` theo quyền người gọi, chỉ đọc |
| Q111 | Trường thêm cho sao kê | UP-CLR-30 | 04/11/2026 (UNI-73 Q10): "Duyệt". `confirmDeadlineAt`, `autoConfirmed` |
| Q112 | Cách ghi quyết định vào tài liệu | — | 04/11/2026 (UNI-73 Q11): "Duyệt". Q102+, UP-CLR-30..33, 08 §9, SPECS, DELIVERY, overview. Yêu cầu cũ sửa tại chỗ kèm ghi chú, không xóa |
| Q113 | Màn hình | — | 04/11/2026 (UNI-73 Q12): "Duyệt task khác sẽ làm nhưng phải miêu tả rõ". Tài liệu bàn giao: [man-hinh-ky-duyet-sao-ke.md](man-hinh-ky-duyet-sao-ke.md). Chữ ký số: tạm thời chưa làm (QT §13.1 mục 8) |
| Q114 | UNI-73 review R1: mốc tính hạn 5 ngày và biên đúng 5×24 giờ | UP-CLR-30 | 04/11/2026 (UNI-73 review R1, SPECS Q13): "Đồng ý đề xuất của R1-4". Giữ `CalculatedAt` của kỳ; đúng 5×24 giờ thì đã quá hạn (so sánh `>=`) |
| Q115 | UNI-73 review R2: kế toán nhà vận hành xem lý do và tệp quyết định của người duyệt | UP-CLR-33 | 04/11/2026 (UNI-73 review R2, SPECS Q14): "Đồng ý đề xuất của R1-4". Không. Chỉ người có `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` xem và tải tệp của người duyệt; giữ như hiện tại |
| Q116 | UNI-73 review R3: tệp chờ quyết định gắn vào lượt nào | UP-CLR-33 | 04/11/2026 (UNI-73 review R3, SPECS Q15): "Đồng ý đề xuất của R1-4". Duyệt kỳ gắn mọi tệp chờ của người duyệt đó, kể cả tệp tải để định từ chối |
| Q117 | UNI-73 review R4: nhà vận hành trả lời đúng lúc hệ thống tự xác nhận | UP-CLR-34 | 04/11/2026 (UNI-73 review R4, SPECS Q16): "Đồng ý đề xuất của R1-4". Bên ghi trước thắng, bên sau nhận 409 `CONCURRENT_UPDATE`, không mất dữ liệu |
| Q119 | UNI-73 bổ sung: quyền đọc kỳ của người duyệt, kiểm toán, kế toán | UP-CLR-35 | 05/11/2026 (UNI-73 SPECS §7 Q18, Q19): "Duyệt đề xuất". Bỏ trường bằng cách không trả trong JSON (không phải 0); danh sách kế toán chỉ gồm kỳ có sao kê của đơn vị mình |
| Q118 |: tệp chờ quyết định không bao giờ được gửi quyết định | UP-CLR-33 | 04/11/2026 (UNI-73 review R5, SPECS Q17): "R5 duyệt". Để nguyên, không có job dọn; thiết kế, chưa làm |
| Q19 | Lấy bản gốc QĐ 3680/QĐ-UBND (quy định kỹ thuật AFC) để kiểm chứng chu kỳ chốt sổ và vai trò FMC | Căn cứ cho báo cáo | 17/10/2026: đã đọc bản gốc, ghi ở [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md). Ký ngày 16/07/2024. Điều 19.1 xác nhận Trung tâm QL&ĐH giao thông vận hành trung tâm thanh toán bù trừ. Điều 15.4 yêu cầu phân chia doanh thu cho từng tuyến, từng đơn vị vận hành. QĐ 3680 **không** quy định mốc chốt sổ 00:00 hay quy trình duyệt, nên hai ý đó trong note không viện dẫn 3680 |

### 5.2 Ngoài phạm vi

Tính doanh thu thẻ miễn phí. Lệnh chuyển tiền. Thẩm định trợ giá của Sở Tài chính.
