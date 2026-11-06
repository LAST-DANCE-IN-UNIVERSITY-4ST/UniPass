# Bàn giao (Delivery) - UNI-69

- **Jira Task**: UNI-69
- **Tiêu đề**: Màn hình chốt kỳ, sao kê và duyệt bù trừ (`/settlement`, `/statements`, `/approvals`)
- **Ngày hoàn thành**: 2026-11-05
- **Trạng thái**: Hoàn thành kiểm thử và sẵn sàng commit

---

## 1. Tóm tắt công việc đã thực hiện (Task Summary)

Triển khai trọn vẹn bộ màn hình và tính năng bù trừ quyết toán theo đúng chuẩn thiết kế thực tế (2 ảnh đính kèm) và đặc tả nghiệp vụ `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md`:

1. **Màn hình Danh sách kỳ chốt (`/settlement`)**:
   - Thống kê việc cần xử lý (5 thẻ KPI M1: Chờ tính, Chờ xác nhận, Có khiếu nại, Chờ duyệt cấp 1, Chờ duyệt cấp 2 kèm đồng hồ đếm ngược).
   - Bộ lọc đa tiêu chí (mã kỳ, trạng thái, tháng bù trừ, loại chu kỳ).
   - Bảng danh sách kỳ với phân trang, nút Tạo kỳ mới (Modal Tạo kỳ), xuất danh sách CSV.
   - Nút lối tắt và kiểm soát quyền hiển thị theo RBAC (`CLEARING_OPERATOR`, `CLEARING_APPROVER_L1`, `CLEARING_APPROVER_L2`, `TRANSPORT_OPERATOR`).

2. **Màn hình Chi tiết kỳ bù trừ (`/settlement/[runId]`)**:
   - Khối 5 thẻ KPI tổng quan (ẩn với vai trò kế toán đơn vị theo Spec §3).
   - Tiến trình trực quan 6 bước trạng thái bù trừ.
   - Thanh hành động nghiệp vụ theo quyền (Tính toán, Tính lại, Trình duyệt, Phê duyệt, Từ chối, Xuất báo cáo).
   - Hệ thống 6 Tabs chuyên biệt:
     - **Tab Tổng quan**: Bảng phân bổ doanh thu, dòng thời gian đa phiên bản (Run Action History & Timeline) trực quan hỗ trợ lọc theo version.
     - **Tab Sao kê**: Danh sách sao kê các đơn vị kèm trạng thái, số tiền và người phản hồi.
     - **Tab Tính toán**: Bảng phân tích phân cấp Tree Table (Cha: Mã vé `ticketNo`, Con: Tuyến lùi vào) với dữ liệu thực từ backend API, loại bỏ hoàn toàn mock và formulaNote.
     - **Tab Tranh chấp**: Danh sách các khiếu nại kèm lý do và tệp bằng chứng đính kèm (hỗ trợ xem trước và tải về).
     - **Tab Phê duyệt**: Lịch sử phê duyệt/từ chối 2 cấp kèm chữ ký và tệp quyết định.
     - **Tab Lịch sử phiên bản**: Danh sách các phiên bản (V1, V2, V3...), bảng sao kê theo phiên bản và Modal so sánh delta giữa 2 phiên bản (M6).

3. **Màn hình Sao kê đơn vị (`/statements` & `/statements/[statementId]`)**:
   - Danh sách và chi tiết sao kê cho kế toán đơn vị vận hành (Bus Transerco, Metro Hà Nội).
   - Bảng chi tiết sản lượng & doanh thu theo tuyến tái sử dụng component Tree Table `SettlementBreakdownTreeTable.tsx`.
   - Chức năng Xác nhận sao kê hoặc Khiếu nại/Từ chối bắt buộc lý do và tệp đính kèm.

4. **Màn hình Phê duyệt kỳ (`/approvals` & `/approvals/[runId]`)**:
   - Danh sách kỳ chờ thẩm định cấp 1 (Trung tâm Quản lý Giao thông) và phê duyệt cấp 2 (Sở Giao thông Vận tải).
   - Modal Phê duyệt và Từ chối (bắt buộc kèm tệp biên bản quyết định).

5. **Component dùng chung & Chuẩn hóa Backend/Frontend**:
   - Component dùng chung `SettlementBreakdownTreeTable.tsx` dùng cho cả Tab Tính toán và Chi tiết sao kê.
   - Hỗ trợ đa ngôn ngữ vi/en 100% với hơn 40 keys dịch thuật mới (tổng 625 keys đồng bộ giữa `vi.json` và `en.json`).
   - Backend Java: Bổ sung trường `lines` vào `StatementDetailResponse` và triển khai `SettlementLineEnricher` nạp chi tiết tuyến, mã vé, sản lượng từ `PassAllocationJdbcRepository` và `SettlementLineRepository`.

---

## 2. Danh sách tệp tin bàn giao (Staged Files)

### Frontend:
- `frontend/src/app/(dashboard)/settlement/page.tsx`
- `frontend/src/app/(dashboard)/settlement/[runId]/page.tsx`
- `frontend/src/app/(dashboard)/statements/page.tsx`
- `frontend/src/app/(dashboard)/statements/[statementId]/page.tsx`
- `frontend/src/app/(dashboard)/approvals/page.tsx`
- `frontend/src/app/(dashboard)/approvals/[runId]/page.tsx`
- `frontend/src/app/(dashboard)/dashboard/page.tsx`
- `frontend/src/components/layout/SidebarNavigation.tsx`
- `frontend/src/components/layout/ProtectedRoute.tsx`
- `frontend/src/components/layout/navConfig.ts`
- `frontend/src/components/providers/Providers.tsx`
- `frontend/src/features/clearing/**` (Screens, Tabs, Modals, Formatters, CsvExport, TreeTable, FileItemRow)
- `frontend/src/features/statements/**` (Screens, Modals, RouteBreakdown, Countdown)
- `frontend/src/features/approvals/**` (Screens, Modals, EvidenceUpload)
- `frontend/src/services/clearingService.ts`
- `frontend/src/types/clearing.ts`
- `frontend/src/lib/api/apiClient.ts`
- `frontend/src/lib/i18n/dictionaries/vi.json`
- `frontend/src/lib/i18n/dictionaries/en.json`
- `frontend/tests/features/clearing/clearingScenarios.test.tsx`
- `frontend/tests/unit/clearing/clearingUnit.test.ts`
- `frontend/tests/components/layout/SidebarNavigation.test.tsx`
- `frontend/tests/components/layout/ProtectedRoute.test.tsx`
- `frontend/tests/unit/layout/navConfig.test.ts`
- `frontend/eslint.config.mjs`

### Backend Java:
- `server/src/main/java/vn/unipass/controller/SettlementRunController.java`
- `server/src/main/java/vn/unipass/controller/OperatorStatementController.java`
- `server/src/main/java/vn/unipass/service/impl/SettlementRunServiceImpl.java`
- `server/src/main/java/vn/unipass/service/impl/OperatorStatementServiceImpl.java`
- `server/src/main/java/vn/unipass/service/impl/SettlementLineEnricher.java`
- `server/src/main/java/vn/unipass/repository/PassAllocationJdbcRepository.java`
- `server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java`
- `server/src/main/java/vn/unipass/dto/response/clearing/StatementDetailResponse.java`
- `server/src/main/java/vn/unipass/dto/response/clearing/SettlementLineResponse.java`
- `server/src/test/java/vn/unipass/service/SettlementLineEnricherTest.java`

### Task Artifacts:
- `.vibe/UNI-69/SESSION.md`
- `.vibe/UNI-69/SPECS.md`
- `.vibe/UNI-69/PLAN.md`
- `.vibe/UNI-69/TEST.md`
- `.vibe/UNI-69/REVIEW.md`
- `.vibe/UNI-69/REVIEW-2.md`
- `.vibe/UNI-69/DELIVERY.md`

---

## 3. Câu lệnh Commit đề xuất (Commit Message)

```text
UNI-69: Clearing settlement screens and shared hierarchical breakdown table
```

---

## 4. Hướng dẫn chạy và kiểm thử (Run Instructions)

### Frontend:
```bash
cd frontend
npm run lint
npx vitest run
npm run build
npm run dev
```

### Backend:
```bash
./mvnw.cmd test-compile -DskipTests
./mvnw.cmd test -Dtest=SettlementLineEnricherTest
```

---

## 5. Biến môi trường (Environment Variables)
- Không bổ sung biến môi trường bí mật mới. Dùng các biến môi trường hiện có của ứng dụng:
  - `NEXT_PUBLIC_API_URL`: URL API gateway (`http://localhost:8080` hoặc tùy cấu hình môi trường).

---

## 6. Kết quả kiểm thử Bước 4 (Verification Results)
- **Vitest Scenario Tests**: 7/7 test suites pass (100%).
- **Vitest Unit Tests**: 9/9 tests pass (100%).
- **TypeScript**: 0 errors (`npx tsc --noEmit`).
- **ESLint**: 0 errors.
- **Next.js Production Build**: Build success (24 routes static & dynamic).
- **Backend Compile & Tests**: Build success.

