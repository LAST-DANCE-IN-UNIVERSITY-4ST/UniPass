# Spec: UNI-73 — Đồng bộ module Chia và Duyệt với quy trình nghiệp vụ kỳ, xác nhận sao kê, duyệt hai cấp

Status: `DRAFT`
Database: `docs/database/08-revenue-clearing.md` §4.8, §4.10, §4.11, §4.12, §4.14, §9; `docs/database/01-iam-rbac.md`; `docs/database/02-organization-network.md` (tổ chức seed)
P0: có. `tblSettlementRun`, `tblOperatorStatement`, `tblSettlementApproval`, `tblApprovalPolicy`, `tblStatementEvidence` thuộc P0 (`docs/specs/kien/srs-08-bu-tru.md` §3.1). Bảng mới cho tệp của người duyệt (Q4) **chưa** thuộc P0, nên chờ câu trả lời.

Nguồn đích: `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` (gọi tắt là **Tài liệu quy trình**), người phụ trách đã chốt các quyết định ở §13.1 và §13.2 của tài liệu đó. Mã `QT §x` bên dưới chỉ mục của tài liệu đó.

Ghi chú: không có `docs/specs/backend`. Phần backend liên quan nằm ở `docs/specs/kien/` và `server/`.

## 1. Behavior

Chỉ ghi câu có nguồn. Cột "Hiện tại" là kết quả đọc mã và SRS ngày 04/11/2026.

### 1.1 Cơ quan duyệt cấp 2 là Sở Giao thông Vận tải

| # | Hành vi | Nguồn | Hiện tại |
|---|---|---|---|
| B1 | Cơ quan duyệt cấp 2 (quản lý chuyên ngành) là Sở Giao thông Vận tải, thay cho Sở Xây dựng, ở mọi tài liệu và dữ liệu mẫu của module | QT §13.1 mục 7; QT §4 | Sai. Tên "Sở Xây dựng" nằm ở `V17__iam_seed.sql` dòng 22, 102; `StaffSeeder.java` dòng 50, 51, 65; srs-01, srs-08, 00-module-chia, 08, 01, 02, 00, README, overview uni-13/44/64/68, `docs/report/01-mo-dau.md`; các test dùng `sxd.*`, `SXD` |
| B2 | Quy tắc duyệt không đổi: vai trò `REGULATOR_APPROVER`, loại tổ chức `REGULATOR`. Cấp 2 chỉ cần cơ quan này khi kỳ không có trợ giá; thêm Sở Tài chính khi có trợ giá, thứ tự nào cũng được | QT §7 bước 7; srs-08 UP-CLR-06, 28 | Đúng, giữ nguyên |

### 1.2 Sao kê tự xác nhận sau 5 ngày

| # | Hành vi | Nguồn | Hiện tại |
|---|---|---|---|
| B3 | Sao kê có thêm trạng thái `AUTO_CONFIRMED` ("Tự xác nhận") | QT §6.2 | Chưa có. `OperatorStatementStatus` có `DRAFT, CONFIRMED, DISPUTED, SUPERSEDED, FINAL, PAYOUT_SCHEDULED, PAID, PARTIALLY_PAID`; CHECK ở V20 dòng 27 |
| B4 | Sao kê ở `DRAFT` quá **5 ngày** kể từ lúc sao kê được sinh (kỳ vừa `CALCULATED`), đơn vị không xác nhận cũng không từ chối, thì hệ thống chuyển sang `AUTO_CONFIRMED`. 5 ngày đếm liên tục theo lịch, chưa loại ngày nghỉ, lễ | QT §7 bước 3; QT §13.1 mục 1; QT §13.2 dòng a, a2, b | Chưa có. Không có việc chạy theo thời gian (`@Scheduled` không có trong `server/src/main`) |
| B5 | Hạn 5 ngày tính lại từ đầu cho bộ sao kê của phiên bản mới | QT §9; QT §13.2 dòng c | Chưa có (chưa có hạn) |
| B6 | Sao kê `AUTO_CONFIRMED` tính như đã xác nhận để trình duyệt: kỳ được `submit` khi mọi sao kê của phiên bản hiện tại là `CONFIRMED` hoặc `AUTO_CONFIRMED` | QT §7 bước 5; QT §6.1 | Sai. `submitRun` chỉ chấp nhận `CONFIRMED` (`SettlementRunServiceImpl` dòng 404) |
| B7 | Sau khi sao kê đã `AUTO_CONFIRMED`, đơn vị không còn từ chối (và không xác nhận lại) được sao kê đó. Muốn sửa phải do người duyệt từ chối kỳ rồi tính lại | QT §7 bước 3; QT §13.2 dòng d | Đã đúng về hành vi: `confirmStatement`, `disputeStatement` chỉ nhận `DRAFT` (`STATEMENT_NOT_DRAFT`, 409) |
| B8 | Khi kỳ `APPROVED`, sao kê `CONFIRMED` và `AUTO_CONFIRMED` đều chuyển `FINAL` | QT §6.2 (`FINAL`) | Chỉ `CONFIRMED` (`SettlementRunServiceImpl` dòng 525). Trigger V20 dòng 236 chỉ cho `CONFIRMED → FINAL` |
| B9 | Sao kê tự xác nhận được ghi riêng để người duyệt thấy rõ sao kê nào do hệ thống tự xác nhận | QT §11 (hàng "Tự xác nhận có dấu vết"); QT §8.3 | Chưa có |
| B10 | Sao kê hiển thị thời hạn còn lại để xác nhận hoặc từ chối (đồng hồ đếm ngược) | QT §7 bước 3; QT §8.1; QT §8.2 | Chưa có |

### 1.3 Tệp đính kèm khi xác nhận, duyệt, từ chối

| # | Hành vi | Nguồn | Hiện tại |
|---|---|---|---|
| B11 | Loại tệp: PDF, DOCX, XLSX, CSV, PNG, JPG. Tối đa 5 MB mỗi tệp, tối đa 5 tệp mỗi lần | QT §3 nguyên tắc 8; QT §7 bước 3; QT §10; QT §13.1 mục 4 | Sai. `EvidenceValidator` và CHECK V20 dòng 115 chỉ nhận PDF, PNG, JPEG; `.docx` bị từ chối (UP-CLR-29). Cột `ContentType` là `varchar(50)` (V20 dòng 106), tên loại `.docx` dài 71 ký tự |
| B12 | Nhà vận hành từ chối sao kê: bắt buộc lý do **và** ít nhất 1 tệp. Thiếu một trong hai thì không từ chối được | QT §7 bước 3; QT §10; QT §13.1 mục 4 | Chỉ bắt buộc lý do. Tệp tùy chọn (`disputeStatement`, dòng 130–133) |
| B13 | Nhà vận hành xác nhận sao kê: tệp tùy chọn | QT §7 bước 3; QT §8.1 | Tệp gắn với sao kê chỉ khi `DRAFT`, có thể tải trước khi xác nhận. Giữ được |
| B14 | Người duyệt (cấp 1, cấp 2) từ chối kỳ: bắt buộc lý do (≤ 500 ký tự) **và** ít nhất 1 tệp | QT §7 bước 6, 7; QT §10 | Chỉ bắt buộc lý do (`rejectRun`, dòng 565). Người duyệt chưa có chỗ lưu tệp |
| B15 | Người duyệt duyệt kỳ: tệp tùy chọn | QT §7 bước 6, 7; QT §8.3 | Chưa có chỗ lưu tệp |
| B16 | Sau khi gửi quyết định, không xóa, không thay tệp. Hệ thống lưu mã băm SHA-256 từng tệp. Tệp đi theo phiên bản | QT §7 bước 3; srs-08 UP-CLR-29 | Đúng cho sao kê. Chưa có cho quyết định của người duyệt |
| B17 | Kỳ bị hệ thống tự từ chối vì dữ liệu đầu vào đã đổi: không có tệp | QT §3 nguyên tắc 8; QT §10 | Đúng (không có người đính kèm) |

### 1.4 So sánh hai phiên bản và danh sách việc chờ

| # | Hành vi | Nguồn | Hiện tại |
|---|---|---|---|
| B18 | Có thao tác xem so sánh phiên bản hiện tại với phiên bản trước của kỳ: đơn vị nào, tuyến nào đổi số và đổi bao nhiêu. Người lập kỳ và người duyệt xem toàn kỳ; nhà vận hành chỉ xem đơn vị mình | QT §13.1 mục 5 (B); QT §8.1, 8.2, 8.3 | Chưa có. Đọc từ hai bộ `tblSettlementLine`, không thêm bảng |
| B19 | Có "danh sách việc chờ theo vai trò", không gửi thư hay tin nhắn: nhà vận hành thấy sao kê đang chờ mình; người lập thấy kỳ cần tính lại hoặc sẵn sàng trình duyệt; người duyệt thấy kỳ đang chờ cấp của mình | QT §13.1 mục 6 (B); QT §7 bước 3; QT §8 | Chưa có |

### 1.5 Phần không đổi (đã khớp, chỉ kiểm lại)

| # | Hành vi | Nguồn | Hiện tại |
|---|---|---|---|
| B20 | Trình duyệt: người lập, kỳ `CALCULATED`, hash không đổi. Duyệt cấp 1 rồi cấp 2, người lập không tự duyệt, mỗi người một lượt trong một phiên bản, đúng vai trò và loại tổ chức, hash kiểm trước mỗi lượt, hash lệch thì hệ thống tự `REJECTED` | QT §3, §7 bước 5–7, §11 | Đúng (UNI-68) |
| B21 | Tính lại: sao kê phiên bản cũ thành `SUPERSEDED`, bộ mới `DRAFT`, mọi đơn vị xác nhận lại, lượt duyệt cũ mất giá trị | QT §9 | Đúng (UNI-66, 67) |
| B22 | Không tách khoản tranh chấp. Không "xác nhận nhanh" khi tính lại. Chưa làm chữ ký số. Không MFA riêng cho thao tác duyệt | QT §13.1 mục 2, 3, 8; QT §2.2 trụ cột 2 | Đúng (không làm) |

## 2. Out of scope

- Giao diện web: `frontend/.../statements` và `settlement` còn là `PagePlaceholder`. Task này chỉ làm backend, tài liệu, test, trừ khi Q12 chọn khác.
- Lịch làm việc, ngày nghỉ, ngày lễ (QT §13.2 dòng a).
- Tách khoản tranh chấp, xác nhận nhanh khi tính lại, dung sai, kết chuyển T+1, chữ ký số, MFA riêng cho thao tác duyệt, thông báo gửi đi, giải quyết tranh chấp chính thức (domain 09).
- Chi trả (`tblPayout`), kỳ `ADJUSTMENT`, doanh thu thẻ miễn phí.
- Đổi tên bảng hoặc cột. Task này không xóa, không đổi tên, không chuyển bảng hay cột nào.
- Phần của người khác (yêu cầu 04/11/2026): chỉ làm phạm vi của Kiên. Không sửa phân bổ DTi, `tblPassAllocation*` và tài liệu của Tuấn Anh; không sửa mạng lưới, chuyến và tài liệu của Bảo (`docs/specs/bao/`, `docs/database/02`). Chỗ nào nhắc "Sở Xây dựng" trong phần của họ thì ghi vào `DELIVERY.md` để họ đổi. B18 chỉ so sánh số tiền (lượt lên, cự ly thuộc `tblPassAllocationLine` của Tuấn Anh, không lưu theo phiên bản của kỳ).

## 3. Data

Chỉ liệt kê bảng và cột đọc hoặc ghi. Chưa viết migration; phương án chờ Answer.

| Bảng | Thay đổi dự kiến | Câu hỏi |
|---|---|---|
| `tblOperatorStatement` | Thêm giá trị `AUTO_CONFIRMED` vào CHECK `Status`; sửa CHECK `ConfirmedBy/ConfirmedAt`; có thể thêm cột hạn xác nhận; trigger khóa cho phép `DRAFT → AUTO_CONFIRMED` và `AUTO_CONFIRMED → FINAL` | Q2 |
| `tblStatementEvidence` | `ContentType` `varchar(50)` → `varchar(100)`; CHECK loại tệp thêm DOCX, XLSX, CSV | Q5 |
| Bảng lưu tệp của người duyệt | Mới, hoặc tổng quát hóa `tblStatementEvidence` | Q4 |
| `tblOrganization`, `tblRole`, `tblStaff`, `tblUserAccount` | Cập nhật `OrganizationName` và mô tả vai trò (migration mới, không sửa V17 đã chạy); có thể đổi mã tổ chức và tài khoản mẫu | Q1 |
| `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementRun` | Chỉ đọc cho so sánh phiên bản | Q9 |
| `tblSystemLog` | Ghi sự kiện tự xác nhận | Q2, Q3 |

## 4. Questions

Mỗi dòng có đề xuất. Điền Answer bằng lời của bạn (ví dụ "A", "duyệt", hoặc nêu cách khác). Dòng Answer trống thì chưa `approve 1`.

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | QT §13.1 mục 7; `V17__iam_seed.sql` dòng 22, 102; `StaffSeeder.java` dòng 50–65; `IamSeedScenarioTest`; srs-01 §3.3, §5.1 (Q12, Q58); 02-organization-network.md | Đổi sang Sở Giao thông Vận tải đến mức nào? Dữ liệu mẫu hiện có mã tổ chức `SXD`, nhân viên `SXD-001`, `SXD-002`, email `sxd.org-admin`, `sxd.regulator-approver`, mô tả vai trò "Sở Xây dựng – duyệt bước 2". **(A)** Chỉ đổi tên hiển thị và mô tả (`OrganizationName`, mô tả vai trò, tài liệu), giữ mã `SXD` và tài khoản mẫu, bằng migration mới `V26`. **(B)** Đổi cả mã thành `SGTVT`, mã nhân viên `SGTVT-00n`, email `sgtvt.*`, sửa seeder và test. **(C)** Giữ nguyên dữ liệu, chỉ sửa tài liệu. Đề xuất **A**: mã chỉ là khóa kỹ thuật, đổi mã làm đổi tài khoản đăng nhập của cả nhóm và 5 test. Footer "Sở Xây dựng Hà Nội" trong `frontend/` là tên đơn vị công bố của cổng thông tin, ngoài task này | Đổi ở tất cả các tài liệu liên quan + tài khoản được seed trong server. (Hiểu theo phương án B: tên, mã tổ chức, mã nhân viên và email tài khoản mẫu cùng đổi; footer frontend chưa nói tới nên giữ ngoài task.) |
| Q2 | QT §6.2, §13.1 mục 1, §13.2; `V20__clearing_approval.sql` dòng 26–34, 235–238; srs-08 UP-CLR-14, 20; `OperatorStatement.java` | Lưu `AUTO_CONFIRMED` thế nào? (a) **Hạn xác nhận:** **(A)** tính khi đọc, = `CreatedAt` của sao kê + 5 ngày, không thêm cột; **(B)** thêm cột `ConfirmDeadlineAt` ghi lúc sinh sao kê. (b) **Người xác nhận:** CHECK hiện bắt `ConfirmedBy`, `ConfirmedAt` khác NULL khi `CONFIRMED` hoặc `DISPUTED`. Với `AUTO_CONFIRMED`: **(A)** `ConfirmedBy` = tài khoản `SYSTEM`, `ConfirmedAt` = lúc chạy, `ConfirmComment` ghi "Hệ thống tự xác nhận sau 5 ngày"; **(B)** `ConfirmedBy` để NULL, nới CHECK. Đề xuất (a) **A** (đỡ thêm cột, hạn tính lại tự đúng khi phiên bản mới vì sao kê mới có `CreatedAt` mới), (b) **A** (có người thực hiện rõ ràng, tài khoản `SYSTEM` đã có trong seed). Cần xác nhận tài khoản `SYSTEM` còn dùng được | Đồng ý. (Đã kiểm: `V17__iam_seed.sql` dòng 1, 5 và `UserAccount.SYSTEM_ACCOUNT_ID` có tài khoản `SYSTEM`, không đăng nhập được.) |
| Q3 | QT §7 bước 3, §13.2; `server/src/main` chưa có `@Scheduled`; `docs/agent/orchestrator.md` (danh sách thư viện được duyệt) | Việc tự xác nhận chạy theo thời gian: dùng `@Scheduled` và `@EnableScheduling` có sẵn trong Spring Framework (không thêm thư viện), quét sao kê `DRAFT` của phiên bản hiện tại, kỳ `CALCULATED`, quá hạn thì chuyển `AUTO_CONFIRMED`, ghi `tblSystemLog`. Cấu hình `.env`: số ngày hạn (5) và chu kỳ quét, không có giá trị mặc định trong mã. Bạn có duyệt dùng `@Scheduled` và hai biến `.env` mới (`STATEMENT_AUTO_CONFIRM_DAYS`, `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL`) không? Chỉ quét kỳ `CALCULATED` và sao kê cùng `RunVersion` hiện tại; kỳ đã `REJECTED`, đã trình duyệt thì không | Duyệt |
| Q4 | QT §3 nguyên tắc 8, §7 bước 6–7, §10; `tblStatementEvidence` (08 §4.14); `docs/database/00-danh-gia-va-pham-vi.md` (P0) | Chỗ lưu tệp của người duyệt (duyệt tùy chọn, từ chối bắt buộc). Hiện chỉ có `tblStatementEvidence` gắn với sao kê. **(A)** Bảng mới `tblApprovalEvidence` gắn `SettlementApprovalId` (cùng cột `FileName`, `ContentType`, `SizeBytes`, `StorageKey`, `Sha256`, `UploadedBy`...), và endpoint duyệt, từ chối nhận `multipart/form-data` (lý do + 1 đến 5 tệp trong cùng một lần gửi, lưu nguyên tử). Đổi hợp đồng API hiện tại (JSON). **(B)** Bảng mới như (A) nhưng giữ JSON: tải tệp trước vào "lượt chờ quyết định" của kỳ rồi gọi duyệt, từ chối; cần trạng thái chờ. **(C)** Tổng quát hóa `tblStatementEvidence` (thêm cột `SettlementApprovalId` NULL, nới khóa `OperatorStatementId` thành NULL, CHECK đúng một khóa). Đề xuất **A**: một lần gửi, không có tệp mồ côi, không cần trạng thái chờ. Bảng mới ngoài danh sách P0 hiện tại, nên cần bạn duyệt và ghi vào `00-danh-gia-va-pham-vi.md` | Dùng chung chỗ lưu tệp như cách gửi tệp khi từ chối (hiện code server đã có cho phần từ chối implement sao cho tối ưu cho cả 2). (Hiểu theo phương án C: một nơi lưu chung, tái dùng `EvidenceStorage`, `EvidenceValidator` và cách tải tệp trước rồi gửi quyết định đã có ở UNI-67. Thiết kế chi tiết nằm ở PLAN.md.) |
| Q5 | QT §13.1 mục 4; `V20` dòng 106, 115; srs-08 UP-CLR-29; 08 §4.14 | Thêm DOCX, XLSX, CSV: tên loại tệp `.docx` dài 71 ký tự, vượt `varchar(50)`. **(A)** Nới `ContentType` thành `varchar(100)` (như UNI-64 đã nới `StatementNo`) và thêm các loại vào CHECK: `application/vnd.openxmlformats-officedocument.wordprocessingml.document`, `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`, `text/csv`. **(B)** Lưu loại tệp rút gọn (`PDF`, `DOCX`, `XLSX`, `CSV`, `PNG`, `JPG`) thay cho MIME. Với CSV, nhiều trình duyệt gửi `application/vnd.ms-excel`; kiểm theo cả đuôi tệp. Đề xuất **A**, kiểm cả loại MIME và đuôi tệp (`.pdf .docx .xlsx .csv .png .jpg .jpeg`), không nhận `.xlsm`, `.doc`, `.xls`. Tài liệu gốc có "quét virus, macro": chưa làm, ghi là thiết kế | Đồng ý |
| Q6 | QT §13.1 mục 4; `.env.example` dòng 65–66 (`EVIDENCE_MAX_FILE_SIZE_BYTES`, `EVIDENCE_MAX_FILES_PER_STATEMENT`) | "5 tệp mỗi lần" hiểu thế nào? Với sao kê: 5 tệp mỗi sao kê mỗi phiên bản (đúng hiện tại). Với người duyệt: 5 tệp mỗi lượt quyết định. Dùng một biến `.env` chung hay thêm `EVIDENCE_MAX_FILES_PER_DECISION`? Đề xuất: thêm biến riêng cho lượt quyết định, cùng giá trị 5, giữ nguyên tên biến cũ | Đồng ý (check .env đã có biến này). (Đã kiểm `.env.example` dòng 65–66: có `EVIDENCE_MAX_FILE_SIZE_BYTES` và `EVIDENCE_MAX_FILES_PER_STATEMENT`. Hiểu là dùng lại hai biến này, không thêm biến mới.) |
| Q7 | QT §7 bước 3, 6, 7; `ErrorCode.java`; `ResponseMessage.java`; `.claude/rules/unipass-backend.md` (bảng HTTP) | Mã lỗi mới khi từ chối mà thiếu tệp: `STATEMENT_DISPUTE_EVIDENCE_REQUIRED` (400) cho nhà vận hành và `APPROVAL_REJECT_EVIDENCE_REQUIRED` (400) cho người duyệt; và `EVIDENCE_NOT_ALLOWED_AFTER_AUTO_CONFIRM` không cần thêm vì `STATEMENT_NOT_DRAFT` (409) đã chặn. Bạn có đồng ý hai mã mới (400) không? Đề xuất: đồng ý | Đồng ý |
| Q8 | QT §13.1 mục 5 (B), §8; `tblSettlementLine` (08 §4.9), srs-08 UP-CLR-19 | Hình dạng so sánh hai phiên bản: **(A)** Theo đơn vị, rồi theo tuyến và phương thức: số tiền, số lượt lên, cự ly của phiên bản trước, hiện tại và chênh lệch (số nguyên VND, mét), chỉ đọc, không thêm bảng. **(B)** Chỉ theo đơn vị (tổng tiền). Mặc định so sánh phiên bản hiện tại với phiên bản liền trước; có tham số chọn hai phiên bản bất kỳ không? Đề xuất **A**, mặc định hiện tại so với liền trước, có tham số `fromVersion`, `toVersion` tùy chọn. Phép trừ này không chia hay làm tròn tiền | Đồng ý |
| Q9 | QT §13.1 mục 6 (B), §8.1–8.3 | Danh sách việc chờ: **(A)** một endpoint `GET /settlement-tasks` trả về theo vai trò của người gọi (nhà vận hành: sao kê `DRAFT` cùng hạn còn lại; người lập: kỳ cần tính lại, kỳ sẵn sàng trình; người duyệt: kỳ đang chờ cấp của mình, kèm sao kê nào là tự xác nhận). **(B)** Thêm bộ lọc vào hai API danh sách hiện có (`GET /settlement-runs`, `GET /settlement-runs/{id}/statements`). Đề xuất **A**, chỉ đọc, không thêm bảng, không gửi thư | A |
| Q10 | QT §13.1 mục 1, §8.1; `OperatorStatementResponse` | Phản hồi API sao kê thêm trường nào để hiển thị đồng hồ đếm ngược và dấu "tự xác nhận"? Đề xuất: `confirmDeadlineAt` (thời điểm hết hạn, phía máy khách tự đếm), `autoConfirmed` (boolean). Danh sách người duyệt đọc được từ `status = AUTO_CONFIRMED`, không cần trường riêng. Duyệt không? | Duyệt |
| Q11 | srs-08 §5.1 (Q1–Q101); `docs/database/08-revenue-clearing.md` §9; `CLAUDE.md` (quy tắc đổi schema) | Cách ghi quyết định vào tài liệu: câu trả lời của task này ghi thành `Q102…` trong srs-08 §5.1, các yêu cầu mới (`UP-CLR-30…`) thêm vào srs-08 §3, thay đổi bảng ghi vào 08 §9 "Nhật ký thay đổi thiết kế", cùng `SPECS.md`, `DELIVERY.md`, overview chương 2 mục "Thay đổi so với thiết kế gốc". Các yêu cầu cũ bị thay (UP-CLR-13 tệp tùy chọn, UP-CLR-14 mọi sao kê `CONFIRMED`, UP-CLR-29 loại tệp và chỉ nhà vận hành, srs-08 §3.3 trạng thái sao kê) được sửa tại chỗ, kèm ghi chú "đổi ngày 04/11/2026 (UNI-73, QT §13.1)", không xóa dòng. Duyệt không? | Duyệt |
| Q12 | `frontend/src/app/(dashboard)/statements/page.tsx`, `settlement/page.tsx` (placeholder); `00-module-chia.md` §6 | Có làm màn hình trong task này không? **(A)** Không: backend, tài liệu, test, OpenAPI. Màn hình làm ở task khác. **(B)** Có làm màn hình sao kê, kỳ, duyệt. Đề xuất **A**: hai màn hình còn trống, làm màn hình cần task riêng có `approve ui`. Tài liệu quy trình (§8) vẫn là yêu cầu cho task màn hình | Duyệt: task khác sẽ làm, nhưng phải miêu tả rõ để task sau cũng có thể hiểu specs để code màn. (Thêm sản phẩm của task này: tài liệu bàn giao màn hình, ghi rõ từng màn, route, vai trò, dữ liệu API, trạng thái, hành động, lỗi.) |
| Q13 | `.vibe/UNI-73/REVIEW.md` R1: hạn tính từ `CalculatedAt` của kỳ, không phải `CreatedAt` của sao kê; đúng 5×24 giờ có quá hạn không | Giữ `CalculatedAt`; quá hạn từ đúng 5×24 giờ | Đồng ý đề xuất của R1-4 |
| Q14 | R2: kế toán nhà vận hành có xem được lý do và tệp quyết định của người duyệt không | Không, giữ như hiện tại | Đồng ý đề xuất của R1-4 |
| Q15 | R3: duyệt gắn mọi tệp người đó đã tải trước, kể cả tệp định dùng để từ chối | Chấp nhận | Đồng ý đề xuất của R1-4 |
| Q16 | R4: kế toán và hệ thống xác nhận cùng lúc | Bên ghi trước thắng, bên sau nhận 409 `CONCURRENT_UPDATE`, không mất dữ liệu | Đồng ý đề xuất của R1-4. (Thực hiện: `GlobalExceptionHandler` trả 409 khi xung đột khóa lạc quan) |
| Q17 | R5: tệp đã tải nhưng không có quyết định | Để nguyên, ghi là thiết kế chưa làm | R5 duyệt |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Spring `@Scheduled`, `@EnableScheduling` (Spring Framework, không thêm thư viện) | tool | https://docs.spring.io/spring-framework/reference/integration/scheduling.html | Q3 | Chờ trả lời |
| Spring `MultipartFile` (Spring Web, đang dùng ở UNI-67) | tool | https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart-forms.html | Q4 | Dùng sẵn, chờ Q4 |
| Tài liệu quy trình | tài liệu nội bộ | `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` | Người phụ trách đã chốt | Nguồn của task |

## 6. Đối chiếu spec

Skill: `unipass-review`. Bước 3 đọc tĩnh; bước 4 chạy ca kịch bản và unit test ngày 04/11/2026.

Kết luận: `KHỚP SPEC` (51 ca unit và 191 ca kịch bản có CSDL đạt)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B1 (Sở GTVT) | `V26` mục 3, `StaffSeeder` | T31, T32, U13 | Đạt (tĩnh) | Đạt |
| B3–B5 (hạn, `AUTO_CONFIRMED`) | `V26` mục 1, `OperatorStatementStatus`, `StatementDeadlineCalculator`, `OperatorStatementServiceImpl.autoConfirmOverdueStatements`, `StatementAutoConfirmScheduler`, `ClearingProperties` | T1–T4, U1–U4 | Đạt (tĩnh) | Đạt |
| B6, B8 (trình duyệt, `FINAL`) | `SettlementRunServiceImpl.submitRun`, `approveRun`, `V26` trigger | T5, T6, T9 | Đạt (tĩnh) | Đạt |
| B7 (không từ chối sau tự xác nhận) | `OperatorStatementServiceImpl` (chỉ nhận `DRAFT`, đã có) | T7, T8 | Đạt (tĩnh) | Đạt |
| B9, B10 (dấu tự xác nhận, hạn) | `OperatorStatementResponse`, `SettlementRunMapper`, `deadlineOf` | T10 | Đạt (tĩnh) | Đạt |
| B11 (loại tệp) | `EvidenceValidator`, `V26` mục 2 | T11, T12, U5–U8 | Đạt (tĩnh) | Đạt |
| B12, B13 (từ chối sao kê cần tệp) | `OperatorStatementServiceImpl.disputeStatement` | T13–T15 | Đạt (tĩnh) | Đạt |
| B14–B17 (tệp của người duyệt) | `SettlementRunServiceImpl` (`uploadDecisionEvidence`, `deleteDecisionEvidence`, `downloadDecisionEvidence`, `rejectRun`, `approveRun`, `listApprovals`), `EvidenceFileStore`, `StatementEvidence`, `V26` trigger | T16–T22 | Đạt (tĩnh) | Đạt |
| B18 (so sánh phiên bản) | `SettlementRunServiceImpl.compareVersions`, `SettlementVersionComparator` | T23–T25, U9–U11 | Đạt (tĩnh) | Đạt |
| B19 (việc chờ) | `SettlementTaskServiceImpl`, `SettlementTaskController` | T26–T30 | Đạt (tĩnh) | Đạt |
| B20–B22 (giữ nguyên) | không đổi | T33, T34, U12 | Đạt (tĩnh) | Đạt |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| Quy ước | Đạt: một bình luận mỗi hàm, `AppException`, `ApiResponse`, đọc cấu hình từ `.env` không giá trị mặc định, một hàm tính ở `service.calculator` | Đạt |
| Logic | Đạt (tĩnh), có 3 điểm lưu ý bên dưới | Đạt (sau khi sửa quyền tải tệp quyết định của người lập kỳ, 403 thành 422) |
| Ca trong TEST.md | Chưa chạy | Đạt: T1–T34 (kịch bản có CSDL) đạt, xem `TEST.md` |
| Unit test | Chưa chạy | Đạt 51/51: `StatementDeadlineCalculatorTest` 7, `SettlementVersionComparatorTest` 5, `EvidenceValidatorTest` 22, `SettlementApprovalCalculatorTest` 17 (surefire) |

Kết luận bước 4 (04/11/2026): `KHỚP SPEC`. Mọi ca trong `TEST.md` đạt (51 unit, 191 kịch bản có CSDL). Chưa có ca riêng cho trigger khóa tệp đã gắn lượt duyệt và cho việc đua lúc tự xác nhận (F12).

### Phát hiện của review vòng 1 đã xử lý

| # | Trạng thái | Ghi chú |
|---|---|---|
| F1 | Đã sửa | `demoStaffEmails.ts` đổi sang `sgtvt.*` |
| F2 | Đã sửa | Tự xác nhận từng sao kê trong giao dịch riêng; khóa lạc quan trả 409 `CONCURRENT_UPDATE` (Q16) |
| F4 | Đã sửa | `ContentType` lưu chữ thường |
| F3 | Đã xử lý | Ca có CSDL đã chạy ngày 04/11/2026, đạt |
| F5 | Chưa sửa | `confirmDeadlineAt` trả cả với sao kê đã trả lời; REVIEW.md đề nghị chỉ trả khi `DRAFT` hoặc ghi vào tài liệu bàn giao màn hình; chưa có quyết định |
| F6 | Chưa sửa | N+1 ở `SettlementTaskServiceImpl`, số kỳ nhỏ, không sai kết quả (Minor) |
| F7 | Chưa sửa | Thứ tự kiểm tệp (400) trước chính sách (403) ở `rejectRun` (Minor) |
| F8 | Chưa sửa | Giới hạn 5 tệp kiểm rồi ghi, có thể vượt khi tải song song; tệp mồ côi nếu ghi CSDL lỗi; chấp nhận ở P0, ghi `DELIVERY.md` |
| F9 | Chưa sửa | Luật quá hạn có hai bản (truy vấn và `isOverdue`); REVIEW.md đề nghị gọi calculator hoặc ghi chú tương đương (Minor) |
| F10 | Chưa sửa | Tên "Sở Xây dựng" còn ở `docs/report/01-mo-dau.md` (Bảo giữ bút, không sửa) và ở trang UNI-68 chương 1, 2, 3 |
| F11 | Chưa sửa | PLAN liệt kê 4 file scenario không có; các ca nằm trong hai file sẵn có |
| F12 | Chưa sửa | Một số ca T6, T14, T15, T22, T30 chưa thấy nhãn; chưa có test cho trigger tệp và việc đua lúc tự xác nhận |
| F13 | Chưa sửa | `docker-compose.yml` của Tuấn Anh chưa liệt kê hai biến `STATEMENT_AUTO_CONFIRM_*`, vẫn chạy nhờ `env_file`; báo team qua `DELIVERY.md` |

Q13 đến Q17 (R1 đến R5) đã có câu trả lời, ghi ở srs-08 Q114 đến Q118.

Ghi chú:

1. Biên dịch main và test thành công; `docs/api` tạo lại, `check` đạt (04/11/2026).
2. Lưu ý 1: hạn xác nhận tính từ `CalculatedAt` của kỳ, không phải `CreatedAt` của sao kê (PLAN, mục "Ghi chú về cách hiểu").
3. Lưu ý 2: so sánh phiên bản chỉ có số tiền, không có số lượt lên và cự ly (lưu ở bảng của Tuấn Anh, không theo phiên bản).
4. Lưu ý 3: tệp chờ quyết định mà người duyệt không bao giờ gửi quyết định sẽ còn lại trong kho (không xóa). Chấp nhận ở P0.
5. Không có mục CRITICAL về tiền: không có công thức chia, làm tròn hay phân bổ mới.

## 7. Bổ sung 05/11/2026: quyền đọc kỳ quyết toán

Status: `DRAFT` (chờ Answer Q18, Q19 và `approve 1`).
Nguồn: yêu cầu của người dùng 05/11/2026 (kiểm tra phân quyền), UNI-66 `SPECS.md` Q11 (c), `docs/database/01-iam-rbac.md` §7 (ma trận quyền), srs-08.

### 7.1 Behavior

| # | Hành vi | Nguồn | Hiện tại |
|---|---|---|---|
| B23 | `GET /settlement-runs` và `GET /settlement-runs/{id}` mở cho `SETTLEMENT:READ`. Người giữ `SETTLEMENT:RUN` vẫn đọc được (người lập có cả `READ`, `RUN`) | UNI-66 Q11 (c) "Mở cho `SETTLEMENT:READ` ... ở task sao kê"; 01 §7 (ma trận: `SETTLEMENT:READ` của `CLEARING_OPERATOR`, `CLEARING_APPROVER`, `REGULATOR_APPROVER`, kiểm toán, `FINANCE_VIEWER`, kế toán nhà vận hành); người dùng 05/11/2026 | Chỉ `SETTLEMENT:RUN` (`SettlementRunController` dòng 127, 137). Người duyệt (`CLEARING_APPROVER`, `REGULATOR_APPROVER`, `FINANCE_APPROVER`), kiểm toán, `FINANCE_VIEWER`, kế toán nhà vận hành bị 403 |
| B24 | Người duyệt, kiểm toán, `FINANCE_VIEWER` (quyền `SETTLEMENT:READ`, phạm vi toàn bộ) thấy chi tiết kỳ đầy đủ như người lập: đầu kỳ, tổng, mọi sao kê và mọi dòng của phiên bản hiện tại | Người dùng 05/11/2026 (đề xuất Q2 duyệt) | Bị 403 |
| B25 | Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`, phạm vi `OWN_ORGANIZATION`) đọc được kỳ: chỉ thấy đầu kỳ (số kỳ, tháng, trạng thái, phiên bản), sao kê và dòng của **đơn vị mình**, không có tổng toàn mạng | Người dùng 05/11/2026 (đề xuất Q1 duyệt); UP-IAM-11 (cách ly đơn vị); srs-08 UP-CLR-12 | Bị 403. Nếu chỉ đổi quyền mà không lọc thì kế toán Metro thấy sao kê và dòng của Transerco (UNI-66 Q11 (c)) |
| B26 | Phạm vi nhận bằng quy tắc đã dùng ở sao kê: người có tổ chức `IsSettlementParty = true` là phạm vi `OWN_ORGANIZATION` | `OperatorStatementServiceImpl.checkOrganizationReadAccess`, `SettlementRunServiceImpl.listStatements` | Đã có ở sao kê, chưa có ở kỳ |
| B27 | Test `T11` của UNI-66 (người duyệt và kế toán gọi `GET` kỳ bị 403) đổi theo B23–B25; ca 403 cho `POST` tạo, tính, trình duyệt vẫn giữ | UNI-66 Q11 (c) (thay đổi có chủ đích, người dùng 05/11/2026) | Ca đang khẳng định 403 |
| B28 | Tài liệu cho khớp: `01-iam-rbac.md` §7 (ghi rõ endpoint đọc kỳ), srs-08 (yêu cầu mới UP-CLR-35), `man-hinh-ky-duyet-sao-ke.md` M2, M3, `docs/api` | Yêu cầu của người dùng | M2, M3 đã ghi `SETTLEMENT:READ` nhưng code đang `RUN` (lệch) |

Giữ nguyên (đã đúng): `approve`, `reject`, `approvals`, `comparisons`, `settlement-tasks`, `decision-evidence`, `statements` (đã lọc theo tổ chức).

### 7.2 Out of scope

Đổi seed vai trò (`V17`, `V20` không đổi, mọi vai trò đã có `SETTLEMENT:READ`). Đổi API duyệt, từ chối. Màn hình. Quyền xem lịch sử duyệt của kế toán (đã chốt Q14: không).

### 7.3 Data

Chỉ đọc: `tblSettlementRun`, `tblOperatorStatement`, `tblSettlementLine`, `tblOrganization`. Không đổi bảng, cột, migration.

### 7.4 Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q18 | `SettlementRunSummaryResponse` (có 5 tổng tiền kiểu `Long`, `inputDataHash`, `calculatedBy`, `notes`); `.claude/rules/unipass-backend.md` (trường tiền bắt buộc là số, không `null`); Q14 (kế toán không đọc lý do, tệp của người duyệt) | Kế toán nhà vận hành đọc kỳ: đầu kỳ trả những trường nào, và hiển thị "không có tổng" thế nào? **(A)** Cùng kiểu phản hồi `SettlementRunDetailResponse`; với kế toán, các trường **bị bỏ khỏi JSON** (không phải số 0, không phải `null` rõ ràng): 5 tổng tiền, `inputDataHash`, `calculatedBy` (người lập), `notes` (lý do bị từ chối, theo Q14). Còn lại: `settlementRunId`, `runNo`, `runType`, `periodType`, `periodStart`, `periodEnd`, `runVersion`, `status`, `formulaVersion`, `calculatedAt`, `createdAt`. **(B)** Kiểu phản hồi riêng cho kế toán (đầu kỳ không có các trường trên), hai kiểu trả về từ một endpoint nên không có kiểu duy nhất cho OpenAPI. **(C)** Để số 0 cho các tổng (dễ nhầm là kỳ rỗng). Đề xuất **A**: một kiểu, tài liệu API nêu rõ trường nào chỉ có khi giữ quyền xem toàn bộ, và không có số 0 gây hiểu lầm | Chọn A (người dùng, 05/11/2026: "Duyệt đề xuất") |
| Q19 | `SettlementRunRepository.findAllByOrderByPeriodStartDescCreatedAtDesc`; srs-08 UP-CLR-25 (mỗi đơn vị một sao kê mỗi phiên bản) | Danh sách kỳ (`GET /settlement-runs`) cho kế toán nhà vận hành: **(A)** mọi kỳ, mỗi kỳ chỉ đầu kỳ (theo Q18); **(B)** chỉ kỳ đã có sao kê của đơn vị mình (kỳ `DRAFT` chưa tính thì không hiện). Đề xuất **B**: kế toán chỉ thấy kỳ liên quan tới đơn vị mình, không biết kỳ nháp của người lập. Cần thêm một truy vấn (đọc, không đổi bảng) | Chọn B (người dùng, 05/11/2026: "Duyệt đề xuất") |
