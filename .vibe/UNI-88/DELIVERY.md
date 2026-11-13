# Delivery: UNI-88

## What landed

Người lập kỳ hủy được một kỳ bù trừ ở **mọi trạng thái** để tạo lại và tính lại khi demo. Hủy là đổi sang `VOID`, không xóa dòng nào.

- **Nút "Hủy kỳ"** trong menu Thao tác của chi tiết kỳ, có popup xác nhận. Chỉ hiện khi server báo `voidable = true` (công tắc bật, người dùng có quyền, kỳ chưa `VOID`).
- **`POST /settlement-runs/{id}/void`** (quyền `SETTLEMENT:VOID`): một giao dịch, đổi kỳ sang `VOID` và nhả các phân bổ vé thời gian của kỳ về `CALCULATED` để kỳ mới cùng tháng dùng lại. Sao kê, dòng kỳ, lượt duyệt, tệp bằng chứng giữ nguyên. Ghi một dòng `tblSystemLog` "Settlement run voided".
- **Kỳ `VOID` chỉ xem được**: 12 thao tác ghi (tính, tính lại, trình duyệt, duyệt, từ chối, job phân bổ, tệp quyết định, xác nhận/khiếu nại sao kê, tệp sao kê) trả `422 SETTLEMENT_RUN_VOIDED`. Giao diện hiện nhãn "Đã hủy", banner "Kỳ đã hủy" ở sao kê, ẩn nút xác nhận và khiếu nại.
- **Chặn hủy** khi còn kỳ `ADJUSTMENT` chưa `VOID` trỏ về kỳ đó (`422 SETTLEMENT_RUN_HAS_ADJUSTMENT`).
- **Công tắc `SETTLEMENT_RUN_VOID_ENABLED`** (mặc định `false`): tắt thì `403 SETTLEMENT_RUN_VOID_DISABLED`. Chức năng chỉ dành cho demo.
- Không thêm bảng, không đổi cột, không có công thức tiền mới.

## Files to add

Đã `git add` bởi UniBot (bước 5):

- Mã backend: `server/src/main/java/vn/unipass/` (`config/ClearingProperties`, `constant/ResponseMessage`, `controller/SettlementRunController`, `dto/response/clearing/SettlementRunDetailResponse`, `exception/ErrorCode`, `repository/PassAllocationJdbcRepository`, `repository/SettlementRunRepository`, `service/PassAllocation`, `service/SettlementRunService`, `service/impl/OperatorStatementServiceImpl`, `service/impl/SettlementRunServiceImpl`, `service/impl/TemporaryPassAllocation`, mới: `service/impl/SettlementRunGuards`), `server/src/main/resources/application.properties`, mới: `server/src/main/resources/db/migration/V41__settlement_run_void.sql`.
- Cấu hình: `.env.example`, `docker-compose.yml`, `scripts/init-env.mjs`.
- Frontend: `RunDetailView.tsx`, `RunStatusTag.tsx`, `StatementDetailScreen.tsx`, `StatementListScreen.tsx`, `accessLabel.ts`, `clearingService.ts`, `types/clearing.ts`, `vi.json`, `en.json`.
- Test: `AuthScenarioSupport`, `EntitlementScenarioSupport`, `FakePassAllocation`, `ClearingSchemaScenarioTest` (sửa); mới: `SettlementRunVoidScenarioTest`, `SettlementRunVoidDisabledScenarioTest`, `SettlementRunGuardsTest`, `frontend/tests/features/clearing/voidRun.test.tsx`.
- Tài liệu sinh từ mã: `docs/api/chia-duyet.md`, `docs/api/openapi.json`.
- Nhật ký task: cả thư mục `.vibe/UNI-88/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `DELIVERY.md`). Không có `REVIEW.md`, `REVIEW-2.md` (người dùng bỏ qua).

Không có `.env` và `.cursor/agent-gate.json`.

## Commit message

```
UNI-88: let the maker void a settlement run in any status (VOID) so the month can be opened and calculated again
```

## Human does this

1. Kiểm `git status`, tạo commit với thông điệp ở trên (nhánh hiện tại là `feat/UNI-88`), rồi push.
2. Thêm vào `.env` dòng `SETTLEMENT_RUN_VOID_ENABLED=true` cho môi trường demo. Không có dòng này server **không khởi động** (không có giá trị mặc định). Môi trường thật để `false` hoặc không dùng.
3. Triển khai lại server để migration `V41` chạy.
4. Gõ `approve 5` sau khi commit.

## Run

```
docker compose up -d --build server
```

Migration `V41` chạy tự động khi server khởi động. Frontend: `npm run dev` hoặc build như thường lệ.

## Config

| Biến | Nơi | Giá trị mẫu | Ghi chú |
|---|---|---|---|
| `SETTLEMENT_RUN_VOID_ENABLED` | `.env.example`, `scripts/init-env.mjs` (`KEYS`), `docker-compose.yml` (`${...:-false}`), `application.properties` (`unipass.clearing.void-enabled`) | `false` | `true` cho phép người có `SETTLEMENT:VOID` hủy kỳ. Chỉ dành cho demo |

## Tests that passed

Chi tiết và lệnh chạy ở `TEST.md` §Unit-test run.

- Backend mới: `SettlementRunVoidScenarioTest` (42 ca kể cả ca tham số), `SettlementRunVoidDisabledScenarioTest` (2), `SettlementRunGuardsTest` (9). Đạt.
- Hồi quy clearing: `SettlementRunScenarioTest`, `SettlementApprovalScenarioTest`, `OperatorStatementScenarioTest`, `NotificationSettlementScenarioTest`, `SettlementCalculatorTest`, `ClearingSchemaScenarioTest` (74/74 sau khi viết lại ca `t52`). Các ca khóa 8.595, 216.585 + 83.415 và bus hold/release không đổi, đạt.
- Frontend mới: `voidRun.test.tsx` 9/9. `tsc`, `eslint` (0 lỗi), `check-i18n`, `npm run build` đạt.
- `docs/api/` xuất lại, `check` up to date.

## Việc người dùng phải kiểm tay (chưa chạy)

- Chạy lại `docker compose up -d --build server` sau commit cuối và thử nút "Hủy kỳ" trên một kỳ thật của tài khoản `CLEARING_OPERATOR`: hủy kỳ `CALCULATED`, tạo lại kỳ cùng tháng, bấm "Tính kỳ", thấy phần vé thời gian quay lại.
- Thử hủy kỳ đã `APPROVED` và xem nhãn "Đã hủy" ở danh sách kỳ.

## Điều cần biết và rủi ro còn mở

- **Mã khác tài liệu thiết kế.** `docs/database/08-revenue-clearing.md` và `srs-08-bu-tru.md` (UP-CLR-20) còn viết kỳ đã duyệt "không sửa, không xóa". Từ task này kỳ `APPROVED`, `PAYOUT_IN_PROGRESS`, `CLOSED` đổi được sang `VOID` và phân bổ của kỳ đó được nhả ra. Người dùng chọn không sửa `docs/`.
- **Một ca test cũ bị đảo có chủ ý**: `ClearingSchemaScenarioTest#t52` (UNI-64 Q2: kỳ `APPROVED` không thể `VOID`) viết lại theo SPECS Q1, Q10.
- **13 ca frontend hỏng sẵn ở 7 tệp không thuộc task** (`navConfig`, `demoStaffEmails`, `NotificationBell`, `NotificationInbox`, `LoginForm`, `EntitlementApplyForm`, `RecommendationCard`). Chưa xử lý.
- Công tắc và quyền chặn ở service và `@PreAuthorize`. Ở tầng DB, trigger không biết công tắc: bất kỳ câu SQL nào của vai ứng dụng cũng đổi được kỳ sang `VOID`. Các luật khóa khác (sửa số, xóa kỳ đã duyệt, đổi `VOID` sang trạng thái khác, xóa dòng kỳ, sao kê, lượt duyệt, tệp) vẫn do trigger chặn.
- Hủy kỳ không gửi thông báo.
- Kỳ `APPROVED` bị hủy vẫn giữ lượt duyệt hai cấp làm chứng cứ nhưng phân bổ của nó trở lại `CALCULATED`; kỳ mới phải duyệt lại từ đầu.

## Thay đổi thiết kế cần báo team

- **Kiên (Chia & Duyệt):** trigger `TRG_tblSettlementRun_Lock` (V20) đổi qua migration `V41`: cho `→ VOID` từ mọi trạng thái, `VOID` là trạng thái cuối. Thêm quyền `SETTLEMENT:VOID` (nhạy cảm) cho vai `CLEARING_OPERATOR`. Chưa ghi vào `docs/database/` (theo yêu cầu người dùng).
- **Tuấn Anh (Thu, phân bổ DTi):** interface `PassAllocation` thêm hàm `releaseFromRun(UUID)`, cài ở `TemporaryPassAllocation` và `PassAllocationJdbcRepository`. Khi cài bản thật phải cài hàm này.
