# UNI-78 — Bàn giao (Step 5: Delivery)

## 1. Tóm tắt công việc (Task Summary)
Task **UNI-78** giải quyết toàn diện việc nâng cấp giao diện, nghiệp vụ sao kê và tính năng in ấn đối soát bù trừ doanh thu (Module Chia & Duyệt):
1. **Thanh tiến độ bù trừ 7 bước trên chi tiết sao kê (`statements/[statementId]`)**:
   - Tích hợp `RunProgressSteps` hiển thị trực quan 7 mốc tiến trình bù trừ (Tạo kỳ → Tính toán → Nhà vận hành xác nhận / Khiếu nại → Trình duyệt → Duyệt cấp 1 FMC → Duyệt cấp 2 Sở GTVT → Thanh toán).
   - Nạp tiến độ thông qua trường `progress` trong DTO trả về, kế toán nhà vận hành chỉ xem tiến độ và sao kê của đơn vị mình, không rò rỉ lượt duyệt nội bộ.
   - Khi mở sao kê phiên bản cũ (V1) của một kỳ đã tính lại (V2), thanh tiến độ phản ánh đúng hiện trạng của kỳ đang xử lý (V2).
2. **Bảng so sánh phiên bản sao kê (`Vn-1 → Vn`)**:
   - Hiển thị bảng đối chiếu số liệu điều chỉnh doanh thu, trợ giá và số tiền thực nhận giữa các phiên bản khi `runVersion >= 2`.
   - Danh sách sao kê (`statements`) hỗ trợ lọc và xem sao kê ở mọi phiên bản, loại bỏ các bản ghi `SUPERSEDED` khỏi tổng số tiền chờ duyệt.
3. **Mô-đun In báo cáo PDF chuẩn mẫu (thư viện `pdfmake@0.3.12`)**:
   - Định dạng chuẩn tài liệu theo pháp lý: trích dẫn đầy đủ Căn cứ pháp lý (QĐ 3316/QĐ-UBND, QĐ 3553/QĐ-UBND, Luật Kế toán...), Công thức phân bổ DTi (giá vé lượt trần, phần dư lớn nhất), Nguồn số liệu AFC.
   - Thống kê chi tiết theo tuyến, cự ly và lượt đi lại; xử lý dữ liệu khuyết hiển thị dấu `-`.
   - Cung cấp Modal xem trước (Preview) cho phép kiểm tra tài liệu trực quan trước khi nhấn In hoặc Tải xuống.
   - Thay thế các nút xuất CSV cũ bằng nút In PDF chuẩn ở các màn hình bù trừ và sao kê.
4. **Tối ưu hóa UI/UX & Sửa lỗi**:
   - Sửa dứt điểm lỗi vòng lặp re-render `Maximum update depth exceeded` trong modal từ chối và khiếu nại (`RejectRunModal`, `DisputeStatementModal`).
   - Xóa bỏ toàn bộ các cảnh báo Ant Design deprecation (`Timeline`, `Modal`, `Alert`, `Descriptions`).
   - Sửa lỗi step bị kẹt ở trạng thái "Từ chối" sau khi tính lại kỳ bằng cách lọc trạng thái và lượt duyệt đúng theo `runVersion`.

---

## 2. Danh sách tệp bàn giao (Staged Files)

### Backend (Spring Boot):
- `server/src/main/java/vn/unipass/dto/response/clearing/StatementProgressResponse.java`
- `server/src/main/java/vn/unipass/dto/response/clearing/StatementDetailResponse.java`
- `server/src/main/java/vn/unipass/dto/response/clearing/OperatorStatementResponse.java`
- `server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java`
- `server/src/main/java/vn/unipass/service/impl/OperatorStatementServiceImpl.java`
- `server/src/test/java/vn/unipass/auth/AuthScenarioSupport.java`
- `server/src/test/java/vn/unipass/clearing/OperatorStatementScenarioTest.java`

### Frontend (Next.js):
- `frontend/package.json`
- `frontend/package-lock.json`
- `frontend/src/types/clearing.ts`
- `frontend/src/types/pdfmake.d.ts`
- `frontend/src/services/clearingService.ts`
- `frontend/src/lib/i18n/dictionaries/vi.json`
- `frontend/src/lib/i18n/dictionaries/en.json`
- `frontend/src/features/clearing/components/PrintReportButton.tsx`
- `frontend/src/features/clearing/components/RunDetailView.tsx`
- `frontend/src/features/clearing/components/SettlementBreakdownTreeTable.tsx`
- `frontend/src/features/clearing/components/SettlementRunTable.tsx`
- `frontend/src/features/clearing/components/SettlementScreen.tsx`
- `frontend/src/features/clearing/components/VersionComparisonModal.tsx`
- `frontend/src/features/clearing/components/VersionComparisonTables.tsx`
- `frontend/src/features/clearing/lib/pdfReport.ts`
- `frontend/src/features/clearing/lib/reportBasis.ts`
- `frontend/src/features/clearing/lib/reportDocs.ts`
- `frontend/src/features/clearing/lib/runReportDocs.ts`
- `frontend/src/features/approvals/components/ApprovalDetailScreen.tsx`
- `frontend/src/features/statements/components/StatementDetailScreen.tsx`
- `frontend/src/features/statements/components/StatementListScreen.tsx`
- `frontend/src/features/statements/components/StatementVersionComparison.tsx`
- `frontend/src/features/statements/lib/statementProgress.ts`
- `frontend/tests/components/common/Footer.test.tsx`
- `frontend/tests/unit/clearing/reportDocs.test.ts`
- `frontend/tests/unit/statements/statementProgress.test.ts`

### Vibe & Specs:
- `.vibe/UNI-78/PLAN.md`
- `.vibe/UNI-78/SESSION.md`
- `.vibe/UNI-78/SPECS.md`
- `.vibe/UNI-78/TEST.md`
- `.vibe/UNI-78/REVIEW.md`
- `.vibe/UNI-78/REVIEW-2.md`
- `.vibe/UNI-78/DELIVERY.md`

---

## 3. Thông điệp Commit đề xuất (Commit Message)
```text
UNI-78: Statement progress steps, version comparison and PDF report generation
```

---

## 4. Hướng dẫn chạy và triển khai (Run & Deployment Instructions)
1. **Backend**:
   ```bash
   cd server
   ./mvnw spring-boot:run
   ```
2. **Frontend**:
   ```bash
   cd frontend
   npm run build
   npm run start
   ```

---

## 5. Danh sách biến môi trường (Environment Variables)
Không bổ sung biến môi trường mới. Sử dụng các biến hiện có:
- `NEXT_PUBLIC_API_URL`: URL API gateway / backend Spring Boot.
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`: Cấu hình kết nối cơ sở dữ liệu PostgreSQL.

---

## 6. Kết quả kiểm thử Bước 4 (Test Results)
- **Backend Tests**: 46/46 PASS (`OperatorStatementScenarioTest`).
- **Frontend Unit Tests**: 7/7 PASS (`statementProgress.test.ts`, `reportDocs.test.ts`, `Footer.test.tsx`).
- **Type Check & Linting**: 0 lỗi (`npx tsc --noEmit`, `npm run lint`).
- **i18n Check**: 778 keys hoàn toàn đồng bộ (`check-i18n.mjs`).
- **Build Status**: 24/24 routes hoàn tất tối ưu hóa (Static & Partial Prerendering).

