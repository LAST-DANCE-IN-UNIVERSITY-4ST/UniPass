# Spec: UNI-55 — Ghi câu trả lời Q11, Q13, Q81–Q100 vào tài liệu bù trừ

Status: `APPROVED` (30/10/2026, `approve 1`)
Database: `docs/database/08-revenue-clearing.md`, `docs/database/README.md` §8
P0: có. Bốn bảng bù trừ của Kiên (`00-danh-gia-va-pham-vi.md` §3). Task chỉ sửa tài liệu

## 1. Behavior

Task không đổi hành vi hệ thống. Nó ghi các câu trả lời ở §4 vào tài liệu để task code sau đọc được.

| Câu trả lời | Ghi vào đâu |
|---|---|
| Q11: không có dòng `CASH_OFFSET`, tiền mặt trên sao kê và kỳ bằng 0, Kiên không dùng `SalesQuery` | srs-08 §1.4, §5.1; 08 §4.9, §4.10, §6 bước 5, §9; 00-module-chia §1, §4, §9, §10; 03-giao-dien-module §2, §4; README §8; 00-phan-cong |
| Q13: hai bước duyệt viết cứng trong service | srs-08 §5.1; 08 §4.11, §9; 00-module-chia §9, §10; 03-giao-dien-module §4; README §8; 00-phan-cong |
| Q81: giao diện `PassAllocation` có hàm đọc và hàm đánh dấu. Kiên viết chữ ký và bản tạm, Tuấn Anh viết bản thật và nhận lại bản tạm | srs-08 §5.1; 08 §4.3; 00-module-chia §4, §9; 03-giao-dien-module §2, §4; 00-phan-cong |
| Q82: `InputDataHash` | srs-08 UP-CLR-21, §5.1; 08 §4.8 |
| Q83: `SINGLE_RIDE` gom theo (tổ chức, tuyến, ngày) | srs-08 UP-CLR-02, §5.1; 08 §4.9, §6 bước 2; 03-giao-dien-module `RideQuery` |
| Q84: lưu `REJECTED`, bắt buộc tính lại version mới, từ chối phải ghi lý do | srs-08 UP-CLR-22, §3.1, §3.3, §4, §5.1; 08 §4.8, §4.12, §9 |
| Q85: `RunNo` = `CLR-<PeriodStart yyyyMMdd>-<seq>`, `StatementNo` = `<RunNo>-<mã tổ chức>-V<version>` | srs-08 UP-CLR-23, §5.1; 08 §4.8, §4.10 |
| Q86: chỉ `MONTHLY`, được tạo kỳ tháng hiện tại | srs-08 UP-CLR-24, §5.1; 08 §4.8 |
| Q87: sao kê cho mọi tổ chức `IsSettlementParty = true`, kể cả bằng 0 | srs-08 UP-CLR-25, §5.1; 08 §4.10 |
| Q88: chỉ chặn sửa sau duyệt; kỳ `ADJUSTMENT` đã thiết kế, chưa làm | srs-08 §1.4, UP-CLR-08, §5.1; 08 §4.8, §9; 00-module-chia §10 |
| Q89–Q91: seed tạm dữ liệu của task khác, bản giả `RideQuery` trong test, seeder ghi `tblPassengerTicket` và báo Tuấn Anh | srs-08 §5.1; 00-module-chia §4, §9; 03-giao-dien-module §3 |
| Q2, Q58, Q59: chép câu trả lời đã có (srs-08 §5.1, UNI-13) vào các ô đang trống | 00-module-chia §9, srs-01 §5.1, README §8 |
| Q93: Sở Tài chính (`FINANCE_APPROVER`) cùng Sở Xây dựng duyệt cấp 2 khi kỳ có trợ giá; seed như UNI-13 (`STC-003`) | srs-08 §1.3, UP-CLR-06, 28, §3.3, §5.1; 08 §4.11, §8; 01 §7; srs-01 UP-IAM-10, 15, §3.3; 00-danh-gia §2 |
| Q94: bằng chứng đính kèm khi từ chối sao kê, bảng `tblStatementEvidence` | srs-08 UP-CLR-29, §3.1; 08 §4.10, §4.14, §5, §9; 00-danh-gia §3 |
| Q95: kiểm `InputDataHash` lúc trình và trước mỗi lượt duyệt | srs-08 UP-CLR-26, §3.3; 08 §4.8, §4.12, §6 |
| Q96, Q97: thêm `LEVEL_1_APPROVED`, không thêm `FINALIZED` | srs-08 UP-CLR-27, §3.3; 08 §4.8, §9 |
| Q98: có sao kê `DISPUTED` thì kỳ giữ `CALCULATED` | srs-08 UP-CLR-14, §3.3, §4; 08 §4.8, §4.10, §6, §9; 00-module-chia §1, §5 |
| Q99: giữ các cột trạng thái đang có | srs-08 §5.1 |
| Q100: `tblApprovalPolicy` vào P0 (đổi Q13), thêm `AppliesWhen`, sửa khóa, `tblSettlementApproval.ApprovalPolicyId` | srs-08 UP-CLR-28, §3.1, §5.1; 08 §4.11, §4.12, §5, §9; 00-danh-gia §3; README §8; 03-giao-dien-module §4; 00-phan-cong |

## 2. Out of scope

- Code, migration, test, `docs/api/`, `docs/overview/`. Chưa có trang overview cho chức năng bù trừ.
- Tài liệu của Tuấn Anh còn nhắc tiền mặt cho Kiên: srs-06 (§1, UP-SALE-08), `00-module-thu.md`, `nghiep-vu-thu-va-do.md`. Tài liệu chung `01-tong-quan.md` cũng vậy. Không sửa, ghi ở `DELIVERY.md` để báo.
- Số khóa (8.595, 18.625, 4.000, 216.585 + 83.415, 209.924 + 290.076) không đổi.
- Điểm khối lượng ở `00-phan-cong.md` mục "Khối lượng" không tính lại; chỉ ghi chú là phần của Kiên tăng.
- Trang overview UNI-13 (ghi 11 vai trò, 16 nhân viên) là kết quả đã giao của UNI-13, không sửa.
- Volume Docker cho tệp bằng chứng: Docker Compose thuộc Tuấn Anh, ghi ở `DELIVERY.md` để báo.

## 3. Data

Task không viết migration. Tài liệu thiết kế ghi thêm (task code sau làm migration):

| Bảng.cột | Ghi gì | Câu |
|---|---|---|
| `tblSettlementRun.RunNo`, `PeriodType`, `InputDataHash`, `RunType`, `AdjustsRunId`, `Status` | Mẫu số, chỉ `MONTHLY`, cách băm, `ADJUSTMENT` chưa làm, `REJECTED` được lưu | Q82, Q84, Q85, Q86, Q88 |
| `tblSettlementLine.RevenueClass`, `SourceRideBusinessDate` | `CASH_OFFSET` không dùng ở P0; `SINGLE_RIDE` một dòng mỗi (tổ chức, tuyến, ngày) | Q11, Q83 |
| `tblOperatorStatement.StatementNo`, `CashCollectedVnd` | Mẫu số; tiền mặt bằng 0 ở P0; mỗi tổ chức bù trừ một sao kê | Q11, Q85, Q87 |
| `tblSettlementApproval.Comment` | Bắt buộc khi `REJECTED` | Q84 |
| `tblApprovalPolicy` | Vào P0. Thêm `AppliesWhen`; khóa PK `ApprovalPolicyId`, UX `(PolicyCode, StepNo, RequiredRoleCode)`; seed 3 dòng | Q13 → Q100, Q93 |
| `tblSettlementApproval.ApprovalPolicyId` | Cột mới, FK, UX một lượt `APPROVED` mỗi dòng cấu hình mỗi version | Q100b |
| `tblSettlementRun.Status` | Thêm `LEVEL_1_APPROVED` | Q96 |
| `tblStatementEvidence` | Bảng mới ở P0 | Q94 |
| `tblRole` | Seed thêm `FINANCE_APPROVER` | Q93 |
| `tblPassAllocation.Status`, `SettlementRunId` | Giữ, ghi qua hàm đánh dấu của `PassAllocation` | Q81 |

Các mục ghi vào nhật ký thay đổi thiết kế (08 §9): Q11 (`CASH_OFFSET`, `CashCollectedVnd`), Q13/Q100 (`tblApprovalPolicy` vào P0), Q100a (`AppliesWhen`, khóa), Q100b (`ApprovalPolicyId`), Q96/Q97 (`Status`), Q94 (`tblStatementEvidence`), Q98 (hành vi khi `DISPUTED`), Q84 (`tblSettlementApproval.Comment`), Q88 (`RunType = 'ADJUSTMENT'`, `AdjustsRunId`). Không bảng hay cột nào bị xóa hoặc đổi tên.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q11 | srs-08 §5.1, README §8, 03-giao-dien-module §4 | Demo có dòng tiền mặt (`CASH_OFFSET`) không? Hệ quả đề xuất: không có dòng `CASH_OFFSET`, `CashCollectedVnd` và `TotalCashCollectedVnd` bằng 0, Kiên không gọi `SalesQuery` lấy tiền mặt, luật cước tiền mặt 4.000đ của Tuấn Anh không đổi | 30/10/2026: "Bỏ không làm dòng tiền mặt". Hệ quả: "duyệt" |
| Q13 | 08 §4.11, srs-08 §5.1 | Hai bước duyệt viết cứng trong service (A) hay thêm `tblApprovalPolicy` vào P0 (B)? | 30/10/2026: "duyệt" (A). Đổi cùng ngày bằng Q100: "duyệt B" |
| Q81 | 08 §4.3, §6; 03-giao-dien-module §2 | Ai đánh dấu `tblPassAllocation.Status = INCLUDED_IN_SETTLEMENT` và `SettlementRunId`? A: hàm trong `PassAllocation`; B: Kiên ghi thẳng; C: không đánh dấu | 30/10/2026: "Tuấn Anh sẽ phân bổ và nằm trong task của anh ấy, task này tôi seed dữ liệu để làm cho module của tôi thôi". Sau khi giải thích (Kiên viết chữ ký hai hàm và bản tạm, Tuấn Anh viết bản thật và nhận lại): "chọn đề xuất A" |
| Q82 | 08 §4.8 | `InputDataHash` băm gì? Đề xuất: SHA-256 của các `PassAllocationId` và `RideId` vé lượt, sắp xếp tăng dần | 30/10/2026: "duyệt" |
| Q83 | 08 §4.9, §6 bước 2 | `SINGLE_RIDE` gom theo (tổ chức, tuyến, ngày) (A) hay (tổ chức, tuyến) cả tháng (B)? | 30/10/2026: "chọn A" |
| Q84 | 08 §4.8, §4.12; srs-08 §3.3, UP-CLR-16 | Người duyệt từ chối: (1) lưu `REJECTED`; (2) bắt buộc tính lại `RunVersion + 1`, kế toán xác nhận lại, duyệt lại từ bước 1; (3) từ chối phải ghi lý do | 30/10/2026: "lựa chọn nào sẽ tốt và đảm bảo nghiệp vụ". Sau đề xuất cả ba ý: "Q84 duyệt đề xuất" |
| Q85 | 08 §4.8, §4.10 | (a) Ngày trong `RunNo` là `PeriodStart` hay ngày tạo? (b) `StatementNo` = `<RunNo>-<mã tổ chức>-V<version>`? | 30/10/2026: "Q85b: duyệt", "Q85a duyệt" (`PeriodStart`) |
| Q86 | 08 §4.8, 00-module-chia §1 | P0 chỉ `MONTHLY`, cho tạo kỳ tháng hiện tại để demo? | 30/10/2026: "duyệt" |
| Q87 | 08 §4.10, 02 §4.1 | Sao kê cho mọi tổ chức `IsSettlementParty = true`, kể cả bằng 0? | 30/10/2026: "duyệt" |
| Q88 | 08 §4.8, srs-08 UP-CLR-08 | Kỳ `ADJUSTMENT`: chỉ chặn sửa sau duyệt (A) hay làm nút tạo kỳ điều chỉnh (B)? | 30/10/2026: "duyệt" (A) |
| Q89 | 08 §4.4 (`RouteId`), migration mạng lưới | Chưa có tuyến trong DB (PR #34 của Bảo chưa merge). Chờ (A) hay seeder tự tạo tuyến tạm (B)? | 30/10/2026: "Dữ liệu của task khác thì seed tạm" (B) |
| Q90 | 03-giao-dien-module `RideQuery` | `SINGLE_RIDE` chỉ test bằng bản giả `RideQuery` (A) hay seeder ghi `tblRide` (B)? | 30/10/2026: "duyệt" (A) |
| Q91 | 00-phan-cong "Dữ liệu dùng chung" | Seeder ghi `tblPassengerTicket` (của Tuấn Anh): chỉ báo hay hỏi trước? | 30/10/2026: "duyệt" (báo) |
| Q92 | `docs-only-jira-tasks`, UNI-11 | Task chỉ sửa tài liệu. Bỏ qua bước 2–4 và chuyển sang bước 5 sau `approve 1`? | "Q92: UNI-55 chỉ sửa tài liệu không code". Bỏ qua bước 2–4 như UNI-11 |
| Q93 | 08 §4.5, §4.6, §4.11; can-cu-qd-3316 §2.6; can-cu-qd-3680 dòng 56; 01 §7 | Khoản trợ giá vé miễn phí do bên nào của nhà nước duyệt? (a) hai Sở cùng hay một; (b) vai trò của Sở Tài chính; (c) `StepNo`; (d) duyệt cả kỳ hay phần trợ giá; (e) mức làm ở P0 | "Sở tài chính và sở xuây dựng duyệt cấp 2 được không, chỉ áp dụng khi kỳ có trợ giá lớn hơn 0". (a) theo quy trình người dùng dán: "Hai bên có thể duyệt độc lập, không cần theo thứ tự". (b–d) "Q93b-d: duyệt": `FINANCE_APPROVER` mới; cùng `StepNo = 2`, phân biệt bằng `ApprovalPolicyId`; duyệt cả kỳ. (e) "seed như cách đã seed ở UNI-13" |
| Q94 | 03 §4.6 (`tblEntitlementEvidence`), orchestrator (chưa duyệt kho đối tượng) | Đính kèm bằng chứng khi từ chối sao kê: (A) chỉ chữ / (B) làm ở P0; (a) bảng; (b) chỗ lưu; (c) loại, dung lượng, số tệp; (d) bắt buộc; (e) ai xem; (f) xóa, thay | "Q94: chọn B", "Q94a: duyệt A" (bảng `tblStatementEvidence`), "Q94b: duyệt A" (đĩa, volume, `.env`, interface lưu trữ), "Q94c: duyệt đề xuất" (PDF, PNG, JPG; 5 MB; 5 tệp; trong `.env`), "Q94d-f: duyệt" (tùy chọn; `SETTLEMENT:READ` đúng phạm vi; không xóa, không thay sau khi gửi) |
| Q95 | 08 §4.8 (`InputDataHash`) | Kiểm "dữ liệu không thay đổi": tính lại hash lúc trình và trước mỗi lượt duyệt (A) hay không (B)? | "Q95: A" |
| Q96 | srs-08 §3.3, V11 CHECK | Thêm `LEVEL_1_APPROVED` (A) hay suy cấp từ `tblSettlementApproval` (B)? | "Q96: A" |
| Q97 | srs-08 UP-CLR-08, §3.3 | Thêm `FINALIZED`: không (A), tự động (B), người bấm (C)? | "Q97: duyệt A" |
| Q98 | srs-08 UP-CLR-14, 08 §4.10 | Kỳ khi có sao kê `DISPUTED`: về `DRAFT` (A), giữ `CALCULATED` (B), trạng thái mới (C)? | "Q98: duyệt" (B) |
| Q99 | 08 §4.8, §4.10, §4.12 | Giữ các cột trạng thái đang có (A) hay đổi tên, thêm cột (B)? | "Q99: duyệt" (A) |
| Q100 | 08 §4.11, Q13 | Người phải duyệt viết cứng (A) hay đọc từ `tblApprovalPolicy` (B)? (a) cột và khóa; (b) `ApprovalPolicyId` trên lượt duyệt; (c) luật chuyển trạng thái; (d) ai sửa cấu hình | "Q100: duyệt B", "Q100a-d duyệt" |
| Q101 | srs-08 UP-CLR-26, 08 §4.12 luật 7 | Lượt duyệt phát hiện `InputDataHash` lệch khi kỳ đang `PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`. (a) Từ chối ghi lượt duyệt, người duyệt phải bấm từ chối kèm lý do để kỳ `REJECTED`. (b) Hệ thống tự chuyển kỳ sang `REJECTED`, lý do "dữ liệu đầu vào đã đổi". (c) Cho người lập tính lại ngay từ hai trạng thái đó | "Q101 duyệt" (b, đề xuất). Chỗ ghi lý do chốt ở task code |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không có | | | | |

## 6. Đối chiếu spec

Skill: `unipass-review`. Task chỉ sửa tài liệu, không có mã.

Kết luận: `CHƯA CÓ MÃ`

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | | |
| Logic | | |
| Ca trong TEST.md | Chưa chạy | |
| Unit test | Chưa chạy | |

Ghi chú: không có mã nên không có ca test.
