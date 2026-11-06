# Session

- Jira: UNI-73
- Title: Đồng bộ specs, docs, code module Chia và Duyệt với quy trình nghiệp vụ kỳ - duyệt sao kê
- Session: 2026-11-04
- Status: done
- Updated: 2026-11-04

## Task

Người yêu cầu: Kiên (chủ module Chia và Duyệt).
Nội dung: "phân tích docs/specs/backend hiện có hoặc liên quan và sửa lại specs, docs, code liên quan cho đúng với tài liệu docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md. Skills áp dụng: .cursor/".

Ghi chú về phạm vi: không có thư mục `docs/specs/backend`. Phần liên quan nằm ở `docs/specs/kien/` (srs-08, 00-module-chia, srs-01), `docs/database/08-revenue-clearing.md`, `docs/database/01-iam-rbac.md`, `docs/overview/**/kien/uni-64..68`, `docs/api/chia-duyet.md` và mã `server/` (clearing, IAM seed).

"Xong" nghĩa là: mọi quyết định đã chốt trong `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` (§13.1, §13.2) có chỗ tương ứng trong SRS, tài liệu thiết kế, mã, test và tài liệu API. Điểm nào tài liệu quy trình ghi "tạm thời chưa làm" thì ghi là thiết kế, chưa xây dựng.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-04 | 1 | opened | Nhánh `feat/UNI-73`. Gate `mode: auto`. |
| 2026-11-04 | 1 | spec-written | `SPECS.md` có 12 câu hỏi, chờ Answer và `approve 1`. |
| 2026-11-04 | 1 | approve 1 | Q9 = A. 12/12 Answer đã có. |
| 2026-11-04 | 2 | plan-written | `PLAN.md`, `TEST.md` (34 ca, 13 hành vi unit). Q2: hạn tính từ `CalculatedAt` của kỳ (ghi ở PLAN). |
| 2026-11-04 | 3 | auto-advance | covered by approve 1 (`approvedThrough` 1 → 2). |
| 2026-11-04 | 3 | implemented | Code backend + V26 + cấu hình xong; `./mvnw -o compile` đạt. Static review: `CHƯA CHẠY TEST`, không Blocker. |
| 2026-11-04 | 4 | auto-advance | covered by approve 1 (`approvedThrough` 2 → 3). |
| 2026-11-04 | 4 | review-1 | `auto-review` → `REVIEW.md`: `KHÔNG KHỚP` (ca có CSDL chưa chạy), 0 Blocker, 3 Major (F1 email demo `sxd.*`, F2 tự xác nhận một giao dịch, F3 kết quả test). Đã sửa F1, F2, F4 và biên dịch lại. 5 câu CRITICAL R1–R5 hỏi người dùng, chờ trả lời. |
| 2026-11-04 | 4 | review-answers | R1–R4 "Đồng ý đề xuất", R5 "duyệt" (SPECS Q13–Q17). Thêm `CONCURRENT_UPDATE` (409) cho R4. |
| 2026-11-04 | 4 | review-chain-done | `auto-review-docs` xong; `auto-review-round2` → `REVIEW-2.md`: 0/3 (chỉ vì ca có CSDL T1–T34 và `docs/api` chưa chạy được ở máy này), 0 Blocker, 0 Major mới. Đã sửa N1, N4. Chờ `approve 4`. |
| 2026-11-04 | 4 | ui-text | Người dùng đồng ý đổi hai dòng chữ giao diện (`profile/page.tsx:271`, `vi.json`/`en.json:256`). JSON hợp lệ; chưa chạy lint, `check-i18n` (chỉ đổi chữ, không thêm khóa). |
| 2026-11-04 | 4 | ui-text-2 | Người dùng yêu cầu đổi cả chân trang, "department", "copyright": 4 file frontend (`Footer.tsx`, `LoginForm.tsx`, `vi.json`, `en.json`). Không còn "Xây dựng" hay "of Construction" trong `frontend/src`. JSON hợp lệ. |
| 2026-11-04 | 5 | approve 4 | Người dùng gửi `approve 4`. |
| 2026-11-04 | 5 | delivered | `DELIVERY.md` viết xong; 78 file đã stage (không có `.env`, `agent-gate.json`, `frontend/.next`). Chờ người dùng commit rồi `approve 5`. |
| 2026-11-04 | 5 | tests-run | Người dùng bật Docker. Chạy 191 ca kịch bản (cơ sở dữ liệu riêng) và 51 ca unit: đạt. Sửa 1 lỗi thật (quyền tải tệp quyết định, 403 thành 422) và các ca test (đồng hồ, T4, T30). Tạo lại `docs/api` (check đạt). `SPECS.md` §6: `KHỚP SPEC`. Đã stage lại. |
| 2026-11-05 | 5 | merge-develop | Người dùng kéo `develop` về, 11 file xung đột. Đã giải quyết: giữ cả hai bên ở cấu hình (`docker-compose.yml`, `application.properties`, `AppConfig`, `OpenApiConfig`, `ErrorCode`, `00-muc-luc`), `README` (Q8–Q11 của nhóm, Q12 của Kiên), lấy bản `develop` cho `AllocationBucket`, `NotConnectedRideQuery`; `RideQuery` = bản `develop` + hàm `default singleRideFares`. Migration V21 đổi thành **V26** (develop có V21 AI đến V25). Chuyển task, so sánh, phản hồi tệp sang MapStruct theo quy tắc mới. `docs/api` tạo lại. 293 ca (clearing, IAM, schema, unit) đạt. Các lớp `TicketPriceScenarioTest`, `NetworkCatalogScenarioTest`, `NetworkDemoSeederTest`, `PassAllocationScenarioTest` lỗi y hệt trên `develop` gốc (không do UNI-73). |
| 2026-11-05 | 5 | approve 5 | Người dùng gửi `approve 5`. Task đóng, `agent-gate.json` đặt lại rỗng. |
| 2026-11-04 | 3 | scope | Người dùng: làm đúng phạm vi của Kiên, không làm phần của Tuấn Anh. PLAN và SPECS đã ghi bảng "không đụng". B18 chỉ so sánh số tiền. |
| 2026-11-04 | 1 | answers | Q1–Q8, Q10–Q12 đã có Answer. Q9: người dùng "chưa hiểu", đã giải thích lại, chờ Answer. |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Quy trình đích | `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` | Nguồn của task. 8 quyết định ở §13.1, chi tiết hạn xác nhận ở §13.2 |
| SRS hiện tại | `docs/specs/kien/srs-08-bu-tru.md`, `00-module-chia.md`, `srs-01-dang-nhap.md` | Chưa có `AUTO_CONFIRMED`, tệp chỉ cho nhà vận hành, "Sở Xây dựng" |
| Thiết kế bảng | `docs/database/08-revenue-clearing.md` §4.8–§4.14, §9 | Trạng thái sao kê, bằng chứng, nhật ký thay đổi thiết kế |
| Mã | `server/.../OperatorStatementServiceImpl`, `SettlementRunServiceImpl`, `EvidenceValidator`, `V17`, `V20`, `StaffSeeder` | Xem bảng đối chiếu ở `SPECS.md` §1 |
| Màn hình | `frontend/src/app/(dashboard)/statements`, `settlement` | Còn là `PagePlaceholder` |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Spring `@Scheduled`, `@EnableScheduling` (có sẵn trong Spring Framework, không thêm thư viện) | tool | https://docs.spring.io/spring-framework/reference/integration/scheduling.html | Hỏi ở Q3 | Chờ trả lời |

## Bổ sung 05/11/2026: quyền đọc kỳ quyết toán (mở lại UNI-73)

Người dùng yêu cầu làm tiếp dưới mã UNI-73 (đã đóng ở approve 5). Trạng thái cổng trước khi ghi đè (thuộc UNI-69, khôi phục khi xong): `{"task":"UNI-69","vibe":".vibe/UNI-69","step":1,"approvedThrough":0,"awaitingApproval":true,"mode":"auto"}`.

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-05 | 1 | reopened | Task bổ sung: `GET /settlement-runs`, `GET /settlement-runs/{id}` từ `SETTLEMENT:RUN` sang `SETTLEMENT:READ` có lọc `OWN_ORGANIZATION`. Căn cứ: UNI-66 Q11 (c) (31/10/2026) hoãn việc này "ở task sao kê", UNI-67, UNI-68 chưa làm. Đề xuất Q1, Q2 đã duyệt 05/11/2026. |
| 2026-11-05 | 1 | spec-written | `SPECS.md` mục 7 có Q18, Q19 chờ Answer và `approve 1`. |
| 2026-11-05 | 1 | approve 1 | Q18 = A, Q19 = B. |
| 2026-11-05 | 2 | auto-advance | covered by approve 1 (`approvedThrough` 0 → 3). |
| 2026-11-05 | 3 | implemented | Code, T11/T35–T37, docs xong; `docs/api` tạo lại (check đạt). Chuỗi `auto-review`, `auto-review-docs`, `auto-review-round2` chưa chạy cho phần bổ sung này (thay đổi nhỏ, chỉ đọc). Chờ `approve 4`. |
| 2026-11-05 | 5 | approve 4 | Người dùng gửi `approve 4`. |
