# Kế hoạch thực hiện: UNI-69

Framework: Next.js App Router (16.4.3), React 19, Ant Design (6.6.6), Tailwind CSS 4, TypeScript 5 (Strict).

Phạm vi ưu tiên: Màn hình cho role `CLEARING_OPERATOR` (Người lập kỳ) gồm trang danh sách kỳ `/settlement` (Ảnh 1) và chi tiết kỳ `/settlement/[runId]` (Ảnh 2).

---

## 1. Danh sách tệp tạo mới & cập nhật

### DTO Types & Services:
1. `frontend/src/types/clearing.ts`: DTOs kỳ bù trừ, sao kê, công việc chờ, lịch sử duyệt, so sánh phiên bản.
2. `frontend/src/services/clearingService.ts`: Các hàm gọi API tới `/api/v1/settlement-*` và `/api/v1/operator-statements`.
3. `frontend/src/features/clearing/lib/clearingFormat.ts`: Định dạng VND nguyên (`8.500.000.000 đ`), định dạng ngày giờ, định dạng km.
4. `frontend/src/features/clearing/lib/clearingErrorMessage.ts`: Bắt và hiển thị thông điệp lỗi API.
5. `frontend/src/features/clearing/lib/exportCsv.ts`: Xuất CSV UTF-8 có BOM cho danh sách kỳ và báo cáo.

### Giao diện `/settlement` (Ảnh 1):
6. `frontend/src/features/clearing/components/SettlementTaskList.tsx`: 5 thẻ KPI việc cần xử lý (Kỳ chờ duyệt, Sao kê chờ xác nhận, Sao kê tranh chấp, Kỳ sắp đến hạn, Kỳ đã hoàn tất).
7. `frontend/src/features/clearing/components/SettlementTaskCardList.tsx`: Thẻ công việc cụ thể (M1) cho các vai trò (Xác nhận sao kê, Tính kỳ, Tính lại, Trình duyệt, Thẩm định) với đồng hồ đếm ngược và nhãn tự xác nhận.
8. `frontend/src/features/clearing/components/SettlementFilterCard.tsx`: Bộ lọc tìm kiếm (Tháng/Năm, Trạng thái, Loại kỳ, Đơn vị vận hành, Tìm theo mã, nút Lọc & Đặt lại).
9. `frontend/src/features/clearing/components/SettlementRunTable.tsx`: Bảng danh sách kỳ đối soát, mã kỳ, phiên bản, tổng tiền, sao kê, tranh chấp, trạng thái, phân trang.
10. `frontend/src/features/clearing/components/CreateRunModal.tsx`: Hộp thoại mở kỳ bù trừ mới (chọn tháng `yyyy-MM`).
11. `frontend/src/features/clearing/components/RunStatusTag.tsx`: Tag trạng thái kỳ chuẩn màu.
12. `frontend/src/app/(dashboard)/settlement/page.tsx`: Ghép nối các component thành màn hình chốt kỳ hoàn chỉnh theo Ảnh 1.

### Giao diện `/settlement/[runId]` (Ảnh 2):
13. `frontend/src/features/clearing/components/RunProgressSteps.tsx`: Thanh tiến trình 6 bước (Lập kỳ → Tính toán → Trình duyệt → Duyệt cấp 1 → Duyệt cấp 2 → Chốt kỳ).
14. `frontend/src/features/clearing/components/RunKpiCards.tsx`: 5 thẻ KPI tổng quan (Tổng doanh thu, Tổng phân bổ, Tổng trợ giá, Chênh lệch, Tỷ lệ sao kê). Ẩn khối tổng đối với kế toán nhà vận hành theo Spec §3.
15. `frontend/src/features/clearing/components/tab/OverviewTab.tsx`: Tab Tổng quan (Bảng phân bổ Transerco & Metro, Cảnh báo tranh chấp, Donut chart tiến độ sao kê, Thẻ Thông tin kỳ).
16. `frontend/src/features/clearing/components/tab/StatementsTab.tsx`: Tab Danh sách sao kê các đơn vị kèm liên kết chi tiết và lý do khiếu nại.
17. `frontend/src/features/clearing/components/tab/CalculationsTab.tsx`: Tab Chi tiết các dòng tính toán doanh thu.
18. `frontend/src/features/clearing/components/tab/DisputesTab.tsx`: Tab Danh sách sao kê tranh chấp / khiếu nại kèm liên kết chi tiết.
19. `frontend/src/features/clearing/components/tab/ApprovalsTab.tsx`: Tab Lịch sử phê duyệt & tệp đính kèm.
20. `frontend/src/features/clearing/components/tab/VersionsTab.tsx`: Tab So sánh lịch sử phiên bản (`/comparisons`).
21. `frontend/src/features/clearing/components/VersionComparisonModal.tsx`: Modal so sánh phiên bản (M6) hỗ trợ lọc theo đơn vị vận hành.
22. `frontend/src/features/clearing/components/RunDetailView.tsx`: Khung xem chi tiết kết nối các tab và thanh dropdown Thao tác (Tính kỳ, Tính lại, Trình duyệt).
23. `frontend/src/app/(dashboard)/settlement/[runId]/page.tsx`: Trang chi tiết kỳ bù trừ theo Ảnh 2.

### Giao diện `/statements` & `/statements/[statementId]` (Kế toán nhà vận hành):
24. `frontend/src/features/statements/components/StatementListScreen.tsx`: Danh sách sao kê, thẻ KPI và việc cần xác nhận (M1).
25. `frontend/src/features/statements/components/StatementDetailScreen.tsx`: Chi tiết sao kê, cự ly km (1 chữ số thập phân), số lượt lên, nút so sánh phiên bản (M6), duyệt/khiếu nại kèm tệp bằng chứng bắt buộc.

### Giao diện `/approvals` & `/approvals/[runId]` (Cấp thẩm định):
26. `frontend/src/features/approvals/components/ApprovalsListScreen.tsx`: Danh sách kỳ cần duyệt (Cấp 1 & Cấp 2), thẻ việc chờ duyệt (M1).
27. `frontend/src/features/approvals/components/ApprovalDetailScreen.tsx`: Hồ sơ thẩm định, kiểm tra mã băm SHA-256, sao kê tự xác nhận, kiểm soát chéo người lập không tự duyệt, từ chối bắt buộc có lý do và ít nhất 1 tệp.

### Màn hình Dashboard:
28. `frontend/src/app/(dashboard)/dashboard/page.tsx`: Bảng điều khiển nhân viên tích hợp danh sách việc chờ (M1) và lối tắt nghiệp vụ theo role.

### Ngôn ngữ (i18n):
22. `frontend/src/lib/i18n/dictionaries/vi.json`: Thêm các khóa nhãn cho kỳ bù trừ, trạng thái, bước tiến trình, bảng và tab.
23. `frontend/src/lib/i18n/dictionaries/en.json`: Tương ứng cho tiếng Anh.

---

## 2. Kiểm thử (Test Command)
Lệnh kiểm thử unit & component test:
```bash
cd frontend && npm test
```
Kiểm tra kiểu:
```bash
cd frontend && npx tsc --noEmit
```
Kiểm tra lint:
```bash
cd frontend && npm run lint
```

