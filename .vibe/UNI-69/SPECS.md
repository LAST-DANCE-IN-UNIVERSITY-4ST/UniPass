# Đặc tả: UNI-69 — Màn hình chốt kỳ, sao kê và duyệt bù trừ

Status: `APPROVED`  
Tài liệu nguồn:  
- Form thiết kế từ người dùng (2 ảnh: `media_1793816228726_2460cc89.jpg`, `media_1793816239574_6e953150.jpg`)
- Bàn giao màn hình: `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §1..§8
- Đặc tả nghiệp vụ: `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-13..33
- API contract: `docs/api/chia-duyet.md`
- Phân quyền: `frontend/src/components/layout/navConfig.ts`, `ProtectedRoute.tsx`

---

## 1. Hành vi (Behavior)

### 1.1 Quy ước chung & Hiển thị số liệu
| # | Hành vi | Nguồn |
|---|---|---|
| B1 | Mọi số tiền hiển thị là số nguyên VND API trả về kèm đơn vị `đ` (hoặc `VND`), định dạng ngăn cách hàng nghìn bằng dấu chấm (VD: `8.500.000.000 đ`). Giao diện **không bao giờ tự tính toán, chia, cộng, làm tròn** hay suy đoán số tiền nào | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` dòng 13; `CLAUDE.md` (Locked business rules) |
| B2 | Mọi chữ hiển thị đều qua `t(key, { fallback })`, có khóa ở cả `vi.json` và `en.json`, mặc định tiếng Việt | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` dòng 14 |
| B3 | Màu sắc, bo góc, bóng sử dụng design tokens của hệ thống (`tokens.css`, `antd-theme.ts`), màu buýt `bus`, màu metro `metro` | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` dòng 11 |
| B4 | Mọi màn hình đều có đủ 4 trạng thái: Đang tải (Skeleton/Spin), Dữ liệu rỗng (Empty state), Lỗi (Alert/Button thử lại), Không đủ quyền (`403`) | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §7 |
| B5 | Mã lỗi từ API backend (`message`) được hiển thị rõ ràng cho người dùng, không tự bóp méo mã lỗi | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` dòng 16 |

---

### 1.2 Phân quyền & Ẩn trang theo vai trò
| # | Hành vi | Nguồn |
|---|---|---|
| B6 | Trang không thuộc phạm vi quyền của vai trò sẽ bị ẩn trên menu sidebar và nếu truy cập trực tiếp bằng URL sẽ bị chuyển hướng về `/dashboard` | `frontend/src/components/layout/ProtectedRoute.tsx`, `navConfig.ts` |
| B7 | `CLEARING_OPERATOR` (Người lập kỳ): Có quyền truy cập `/dashboard`, `/settlement`, `/statements`; không truy cập `/approvals`, `/staff` | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §1; `V17__iam_seed.sql` |
| B8 | `CLEARING_APPROVER` (Người duyệt bước 1): Có quyền truy cập `/dashboard`, `/statements`, `/approvals`, `/fraud-alerts`; không truy cập `/settlement`, `/staff` | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §1 |
| B9 | `REGULATOR_APPROVER` / `FINANCE_APPROVER` (Người duyệt bước 2): Có quyền truy cập `/dashboard`, `/statements`, `/approvals`, `/fraud-alerts`; không truy cập `/settlement`, `/staff` | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §1 |
| B10 | `OPERATOR_ACCOUNTANT` (Kế toán nhà vận hành): Có quyền truy cập `/dashboard`, `/statements`; không truy cập `/settlement`, `/approvals`, `/staff` | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §1 |

---

### 1.3 Màn hình `/settlement` — Danh sách kỳ & Việc cần xử lý (Theo Form Ảnh 1)
| # | Hành vi | Nguồn |
|---|---|---|
| B11 | Đầu trang hiển thị Breadcrumb (`Trang chủ > Kỳ bù trừ`), Tiêu đề `Chốt kỳ bù trừ`, phụ đề `Quản lý, tính toán và phê duyệt kỳ bù trừ doanh thu vé liên thông Bus – Metro`, cùng banner minh họa tàu xe | Ảnh 1 (`media_1793816228726_2460cc89.jpg`) |
| B12 | **Khối Việc cần xử lý**: Gọi `GET /api/v1/settlement-tasks`. Hiển thị 5 thẻ KPI có icon, số lượng và nhãn:<br>1. *Kỳ chờ duyệt* (icon lịch)<br>2. *Sao kê chờ xác nhận* (icon tick xanh)<br>3. *Sao kê tranh chấp* (icon cảnh báo cam)<br>4. *Kỳ sắp đến hạn* (icon đồng hồ tím)<br>5. *Kỳ đã hoàn tất* (icon cờ xanh)<br>Bấm vào từng thẻ sẽ lọc danh sách hoặc điều hướng tới việc tương ứng | Ảnh 1; `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §2 |
| B13 | **Khối Bộ lọc tìm kiếm**: Cho phép thu gọn/mở rộng. Gồm:<br>- Tháng / Năm (`DatePicker` chọn tháng)<br>- Trạng thái kỳ (`Select` Tất cả, DRAFT, CALCULATED, PENDING_APPROVAL, LEVEL_1_APPROVED, APPROVED, REJECTED)<br>- Loại kỳ (`Select` Tất cả, Có trợ giá, Không trợ giá)<br>- Đơn vị vận hành (`Select` Tất cả, Transerco, Metro Hà Nội)<br>- Ô nhập: `Tìm theo mã kỳ...`<br>- Nút `Đặt lại` và nút `Lọc` | Ảnh 1 |
| B14 | **Bảng danh sách kỳ bù trừ**: Gọi `GET /api/v1/settlement-runs`. Gồm các cột:<br>- Mã kỳ (`runNo`, VD: `CLR-2026-10-001`)<br>- Kỳ đối soát (`periodStart` -> `MM/yyyy`)<br>- Phiên bản (`runVersion`, VD: `V1`, `V2`)<br>- Loại kỳ (Tag `Có trợ giá` hoặc `Không trợ giá`)<br>- Tổng doanh thu (`totalGrossRevenueVnd`)<br>- Tổng phân bổ (`totalNetPayableVnd` hoặc phân bổ từ API)<br>- Sao kê (tỷ lệ sao kê, VD: `3/3`, `2/3`)<br>- Tranh chấp (số lượng sao kê DISPUTED, VD: `0`, `1`)<br>- Trạng thái (`status` với màu tương ứng: `Đã phê duyệt`, `Có tranh chấp`, `Chờ duyệt`, `Đã duyệt cấp 1`, `Đã chốt`, `Bản nháp`, `Đã tính`)<br>- Cập nhật gần nhất (`updatedAt` dạng `dd/MM/yyyy HH:mm`)<br>- Thao tác: Menu / Link `Xem chi tiết` điều hướng tới `/settlement/[runId]` | Ảnh 1; `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §3 |
| B15 | Nút **`+ Tạo kỳ mới`**: Chỉ hiển thị với `CLEARING_OPERATOR` (`SETTLEMENT:RUN`). Mở modal chọn tháng `yyyy-MM` và gửi `POST /api/v1/settlement-runs`. Xử lý lỗi `422` (tháng tương lai), `409` (tháng đã tồn tại kỳ) | Ảnh 1; `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §3 |
| B16 | Nút **`Xuất danh sách`**: Cho phép xuất dữ liệu bảng ra file CSV (UTF-8 with BOM) | Ảnh 1 |

---

### 1.4 Màn hình `/settlement/[runId]` — Chi tiết kỳ bù trừ (Theo Form Ảnh 2)
| # | Hành vi | Nguồn |
|---|---|---|
| B17 | **Header chi tiết**: Icon lịch, Tiêu đề `Kỳ bù trừ tháng MM/yyyy`, Tag trạng thái kỳ (VD: `Đã tính toán`), Subtitle `Phiên bản: Vn • Loại kỳ: Có trợ giá (Q93)` | Ảnh 2 (`media_1793816239574_6e953150.jpg`) |
| B18 | **Thanh nút hành động** (góc trên bên phải):<br>- `Tải báo cáo` (In / Tải PDF/CSV)<br>- Dropdown `Thao tác`: Dành cho người lập gồm *Tính kỳ* (`POST /calculations`), *Tính lại* (`POST /recalculations`), *Trình duyệt* (`POST /submit`). Nút chỉ bật khi đúng trạng thái | Ảnh 2; `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §3 |
| B19 | **5 thẻ tổng quan (KPI)**:<br>1. *Tổng doanh thu* (`totalGrossRevenueVnd`)<br>2. *Tổng phân bổ* (`totalNetPayableVnd` / theo phân bổ)<br>3. *Tổng trợ giá* (`totalSubsidyVnd`)<br>4. *Chênh lệch* (hoặc khấu trừ `totalDeductionVnd`)<br>5. *Sao kê* (số sao kê đã xác nhận / tổng số sao kê, VD: `5/5 Đã xác nhận`) | Ảnh 2 |
| B20 | **Tiến trình kỳ bù trừ (Steps 6 bước)**:<br>1. `Lập kỳ` (thời gian tạo)<br>2. `Tính toán` (thời gian tính)<br>3. `Trình duyệt` (thời gian submit)<br>4. `Duyệt cấp 1` (thời gian duyệt cấp 1 FMC)<br>5. `Duyệt cấp 2` (thời gian duyệt cấp 2 SGTVT & STC)<br>6. `Chốt kỳ` (APPROVED / khóa số) | Ảnh 2 |
| B21 | **Hệ thống 6 Tab chi tiết**:<br>- **Tab 1: Tổng quan** (mặc định)<br>- **Tab 2: Sao kê (N)** (danh sách sao kê các đơn vị)<br>- **Tab 3: Tính toán** (chi tiết các dòng doanh thu single, multi-pass, metro, bus)<br>- **Tab 4: Tranh chấp (N)** (danh sách và chi tiết các sao kê bị từ chối/khiếu nại)<br>- **Tab 5: Phê duyệt** (lịch sử duyệt, người duyệt, ý kiến và tệp bằng chứng quyết định)<br>- **Tab 6: Lịch sử phiên bản** (so sánh các version 1, 2... qua API `/comparisons`) | Ảnh 2; `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §3, §5, §6 |
| B22 | **Nội dung Tab Tổng quan**:<br>- *Bảng Kết quả phân bổ doanh thu*: Hiển thị từng đơn vị vận hành (Transerco, Metro Hà Nội) gồm Doanh thu gốc, Điều chỉnh, Trợ giá, Tổng phân bổ, Chênh lệch; có dòng Tổng cộng.<br>- *Hộp Cảnh báo & Thông tin quan trọng*: Hiển thị banner màu vàng cam khi kỳ có sao kê tranh chấp hoặc lưu ý quan trọng.<br>- *Tiến độ xác nhận sao kê*: Biểu đồ donut tròn hiển thị % sao kê đã xác nhận (VD: 100% Đã xác nhận).<br>- *Thông tin kỳ*: Mã kỳ, tháng đối soát, loại kỳ, thời gian bắt đầu - kết thúc, người lập, ngày tạo, cập nhật gần nhất; Banner thông báo trạng thái hiện tại (VD: `Kỳ đang chờ duyệt cấp 2`). | Ảnh 2 |

---

### 1.5 Màn hình `/statements` & `/statements/[statementId]` — Sao kê đơn vị
| # | Hành vi | Nguồn |
|---|---|---|
| B23 | Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`) chỉ nhìn thấy và đối soát các sao kê thuộc đơn vị của mình | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §1, §4 |
| B24 | Chi tiết sao kê gồm thông tin đầu kỳ, tổng tiền, bảng `routeItems` phân theo tuyến và phương tiện, cự ly và doanh thu | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §4 |
| B25 | **Đồng hồ đếm ngược** đến `confirmDeadlineAt` khi sao kê ở trạng thái `DRAFT`. Quá hạn hiển thị thông báo "Hệ thống đã tự xác nhận" | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §4 |
| B26 | Hành động **Xác nhận**: Gửi `POST /api/v1/operator-statements/{id}/confirm`, có thể nhập ghi chú tùy chọn | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §4 |
| B27 | Hành động **Từ chối / Khiếu nại**: Mở modal bắt buộc nhập lý do (≤ 500 ký tự) và **bắt buộc tải lên ít nhất 1 tệp bằng chứng** (`POST /evidence`). Nút "Gửi từ chối" bị khóa đến khi đủ lý do và tệp | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §4 |

---

### 1.6 Màn hình `/approvals` & `/approvals/[runId]` — Phê duyệt bù trừ
| # | Hành vi | Nguồn |
|---|---|---|
| B28 | Người duyệt (`CLEARING_APPROVER`, `REGULATOR_APPROVER`, `FINANCE_APPROVER`) xem danh sách các kỳ đang chờ duyệt ở cấp của mình | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §5 |
| B29 | Chi tiết kỳ duyệt hiển thị đầy đủ thông tin M3 chỉ đọc, kèm bảng quyết định duyệt / từ chối | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §5 |
| B30 | Hành động **Phê duyệt**: Gửi `POST /api/v1/settlement-runs/{id}/approve`, tệp đính kèm tùy chọn | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §5 |
| B31 | Hành động **Từ chối**: Gửi `POST /api/v1/settlement-runs/{id}/reject`, bắt buộc có lý do (≤ 500 ký tự) và **bắt buộc có ít nhất 1 tệp bằng chứng quyết định** (`POST /decision-evidence`) | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §5 |
| B32 | Người lập kỳ không thể tự duyệt kỳ của mình (backend trả `422 MAKER_CANNOT_APPROVE`) | `CLAUDE.md` (Locked business rules); `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §5 |

---

## 2. Ngoài phạm vi (Out of Scope)
Trích dẫn từ `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §9:
- Chữ ký số điện tử của người duyệt (tạm thời chưa làm trong bản giao diện này).
- Tách khoản tranh chấp (dispute carve-out).
- Tạm ứng tài chính, thông báo gửi thư điện tử/SMS ra ngoài hệ thống.
- Không tự suy diễn hay tính toán tiền ở client.

---

## 3. Dữ liệu & DTOs
Đọc và ghi thông qua API client tới backend (`docs/api/chia-duyet.md`):
- `SettlementTaskResponse` (`GET /api/v1/settlement-tasks`)
- `SettlementRunSummaryResponse`, `SettlementRunDetailResponse` (`/api/v1/settlement-runs`)
- `OperatorStatementResponse`, `StatementRouteItemResponse` (`/api/v1/operator-statements`)
- `SettlementApprovalResponse` (`/api/v1/settlement-runs/{id}/approvals`)
- `SettlementComparisonResponse` (`/api/v1/settlement-runs/{id}/comparisons`)
- `StatementEvidenceResponse` (`/evidence`, `/decision-evidence`)

---

## 4. Bảng câu hỏi (Questions)

| ID | Tài liệu đối chiếu | Câu hỏi | Câu trả lời của người dùng |
|---|---|---|---|
| Q1 | Ảnh 1 (`Chốt kỳ bù trừ`) | Ở màn danh sách kỳ `/settlement`, khối 5 thẻ KPI "Việc cần xử lý" và bảng danh sách kỳ sẽ dùng API `/settlement-tasks` và `/settlement-runs` hiện có. Người dùng có đồng ý không? | 05/11/2026: "Đồng ý. Tích hợp từ /settlement-tasks và /settlement-runs" |
| Q2 | Ảnh 2 (`Chi tiết kỳ bù trừ`) | Ở màn chi tiết kỳ `/settlement/[runId]`, cấu trúc gồm 5 thẻ KPI, tiến trình 6 bước và 6 Tab (Tổng quan, Sao kê, Tính toán, Tranh chấp, Phê duyệt, Lịch sử phiên bản). Người dùng xác nhận đây là bố cục chuẩn cần triển khai? | 05/11/2026: "Đồng ý. 5 thẻ KPI, tiến trình 6 bước, 6 tab" |
| Q3 | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` §4, §5 | Khi Từ chối sao kê hoặc Từ chối duyệt kỳ, hệ thống bắt buộc nhập lý do (≤ 500 ký tự) và bắt buộc tải lên ít nhất 1 tệp bằng chứng (PDF/DOCX/PNG/JPG/XLSX/CSV ≤ 5MB) đúng theo quy trình nghiệp vụ? | 05/11/2026: "Đồng ý. Bắt buộc lý do và ít nhất 1 tệp bằng chứng khi từ chối" |

---

## 5. Tài liệu tham khảo (References)

| Tên | Loại | Nguồn | Quyết định |
|---|---|---|---|
| Next.js App Router, Ant Design, Tailwind CSS, Zustand | Library | Dự án hiện tại | Đã duyệt sử dụng |
| Form thiết kế người dùng gửi | Mockup / UI | 2 ảnh tải lên | Áp dụng chính xác làm chuẩn UI |

---

## 6. Đối chiếu spec

Kết luận: `KHỚP SPEC`

| Spec | Mã nguồn triển khai | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B1 (Màn hình chốt kỳ `/settlement`) | `frontend/src/features/clearing/components/SettlementScreen.tsx` | TC-01..TC-04 | Đã hoàn thành code & UI | PASS (clearingScenarios) |
| B2 (Việc cần xử lý M1) | `frontend/src/features/clearing/components/SettlementTaskCardList.tsx` | TC-02 | Đã hoàn thành code & UI | PASS (clearingScenarios, clearingUnit) |
| B3 (Chi tiết kỳ `/settlement/[runId]`) | `frontend/src/features/clearing/components/SettlementDetailScreen.tsx` | TC-05..TC-14 | Đã hoàn thành code & UI | PASS (clearingScenarios) |
| B4 (Tab Tổng quan & Timeline M2) | `frontend/src/features/clearing/components/tab/OverviewTab.tsx` | TC-07 | Đã hoàn thành code & UI | PASS (clearingScenarios) |
| B5 (Tab Sao kê M3) | `frontend/src/features/clearing/components/tab/StatementsTab.tsx` | TC-08 | Đã hoàn thành code & UI | PASS (clearingScenarios) |
| B6 (Tab Tính toán Tree Table & i18n) | `frontend/src/features/clearing/components/tab/CalculationsTab.tsx`, `SettlementBreakdownTreeTable.tsx` | TC-09 | Đã hoàn thành code & UI | PASS (clearingScenarios, clearingUnit) |
| B7 (Tab Tranh chấp M4) | `frontend/src/features/clearing/components/tab/DisputesTab.tsx` | TC-10 | Đã hoàn thành code & UI | PASS (clearingScenarios) |
| B8 (Tab Phê duyệt M5) | `frontend/src/features/clearing/components/tab/ApprovalsTab.tsx` | TC-11 | Đã hoàn thành code & UI | PASS (clearingScenarios) |
| B9 (Tab Phiên bản M6 & Modal so sánh) | `frontend/src/features/clearing/components/tab/VersionsTab.tsx`, `VersionComparisonModal.tsx` | TC-12 | Đã hoàn thành code & UI | PASS (clearingScenarios, clearingUnit) |
| B10 (Sao kê đơn vị `/statements/[statementId]`) | `frontend/src/features/statements/components/StatementDetailScreen.tsx`, `StatementRouteBreakdownTable.tsx` | TC-15..TC-18 | Đã hoàn thành code & UI | PASS (clearingScenarios, clearingUnit) |
| B11 (Phê duyệt kỳ `/approvals/[runId]`) | `frontend/src/features/approvals/components/ApprovalDetailScreen.tsx` | TC-19..TC-22 | Đã hoàn thành code & UI | PASS (clearingScenarios) |

