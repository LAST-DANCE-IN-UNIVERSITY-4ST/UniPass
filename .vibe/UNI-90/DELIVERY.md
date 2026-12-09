# DELIVERY — UNI-90, phần C: bỏ luồng hoàn tiền, chặn mua vé tháng khi hồ sơ miễn giảm đang chờ duyệt

Ngày: 08/12/2026. Phần B (hoàn tiền chênh lệch khi duyệt hồ sơ) đã rút hoàn toàn vì không có căn cứ chính thức. Phần C thay thế.

## 1. Tóm tắt

- **Bỏ luồng hoàn tiền** (người vận hành chốt 08/12/2026): mã, test, màn hình, API `GET /refund-receipts/{id}`, thông báo và mail hoàn tiền. Cơ sở dữ liệu bỏ bằng migration mới **V56** (không sửa V49): xóa thông báo và mẫu `TICKET_CONCESSION_REFUND`, bỏ `tblConcessionRefundLine`, `tblConcessionRefundReceipt`, sequence `SEQ_ConcessionRefundReceiptNo`, ràng buộc `CK_tblPassengerTicket_Refunded`, cột `RefundedVnd`, `RefundEffectiveFrom`.
- **Chặn mua vé THÁNG khi có hồ sơ PENDING** (mọi loại hồ sơ): 409 `ENTITLEMENT_REVIEW_PENDING` ở `createOrder` và `payOrder`. Vé ngày và tuần vẫn mua được. Đơn hỗn hợp bị từ chối cả đơn. Kiểm tra FREE (`ACTIVE_FREE_ENTITLEMENT_EXISTS`) vẫn đi trước. Mở khóa khi hồ sơ được duyệt hoặc từ chối.
- **Kệ vé** trả thêm `blockedByPendingReview`; màn chọn vé khóa thẻ vé tháng ("Đang chờ duyệt hồ sơ") và tự chuyển thẻ đang chọn.
- **Khóa một hồ sơ PENDING giữ nguyên** (E8): lần nộp thứ hai vẫn 409 `ENTITLEMENT_PENDING_EXISTS`, câu chữ mới, màn nộp có ghi chú hồ sơ đã nộp không hủy được.
- **Giữ nguyên:** `cancelTicket` hoàn `PricePaidVnd`, chia DTi 216.585 + 83.415 = 300.000, quy tắc Ring 1, lịch sử thanh toán và sổ cái đã ghi.
- **Chưa xây (GAP-01):** khách rút hồ sơ đang chờ (TC-08 `@Disabled`). Thiết kế đã ghi ở SPECS 4e E7.

## 2. File đã stage

Danh sách chính xác: `git diff --cached --name-status`. Gồm:
- Backend `server/src/main` (V56, `ErrorCode`, `TicketOrderServiceImpl`, `EntitlementService(Impl)`, `TicketPriceServiceImpl`, `TicketShelfPrice`, các file bỏ phần hoàn tiền) và `server/src/test` (`TicketOrderPendingReviewScenarioTest`, `EntitlementPendingApplicationTest`, `SchemaMigrationTest`, support và các test đã sửa).
- Web `frontend/src` (`ProductPicker`, `EntitlementApplyForm`, `PurchaseBenefitStep`, `ticketErrorMessage`, từ điển vi/en, các file hoàn tiền đã xóa) và `frontend/tests`.
- `docs/api/` (xuất lại, `check=ok`), `docs/database/06-ticket-sales.md` và `08-revenue-clearing.md` (nhật ký thay đổi 08/12/2026), ba trang overview `uni-90-hoan-tien-mien-giam.md`, `docs/overview/00-muc-luc.md`.
- Cả thư mục `.vibe/UNI-90/`.

Không stage: `.env`, `.cursor/agent-gate.json`, `node_modules`, và các file `docs/report/**`, `frontend/package-lock.json` không thuộc task.

## 3. Câu commit đề xuất

```
UNI-90: remove the concession refund flow (V56), block month passes while a concession application is pending

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>
```

Nhánh hiện tại là `feat/UNI-97_AI_AnhNT9`. Bạn kiểm tra nhánh trước khi commit.

## 4. Chạy và triển khai

1. Khởi động server (`bash scripts/unipass.sh start`): Flyway chạy V56 lúc khởi động. **V56 chưa áp dụng trên DB dev của bạn**, chỉ trên DB test mới. Backup trước nếu DB dev có dữ liệu hoàn tiền: V56 xóa vĩnh viễn hóa đơn hoàn tiền và thông báo của chúng.
2. Web: `cd frontend && npm run dev`.
3. Biến môi trường: không thêm biến nào.

## 5. Kết quả kiểm thử (chi tiết trong TEST.md)

| Phạm vi | Kết quả |
|---|---|
| `TicketOrderPendingReviewScenarioTest` | 11 ca, 0 lỗi, 1 bỏ qua (TC-08, GAP-01) |
| `EntitlementPendingApplicationTest` | 4 đạt |
| `SchemaMigrationTest` (V56) | đạt |
| Cả backend, 08/12/2026 | 1546 test, 7 lỗi + 4 lỗi chạy, đều ở `TicketDemoSeedScenarioTest` và `Uni95Journey*` (file task không sửa; chưa chạy trên HEAD sạch) |
| Frontend | `tsc` sạch; test mới `ProductPickerPendingReview` 4 đạt; `vitest related` còn 11 lỗi ở file không sửa (menu hành khách, NotificationBell/Inbox, LoginForm), chưa chạy trên HEAD sạch |
| `docs/api` | `check=ok` |
| Review | REVIEW.md: KHÔNG KHỚP SPEC (còn hàng chờ). REVIEW-2.md: **1/3** (chỉ tham khảo) |

Sáu hàng "Chờ người chạy": TC-11, TC-20, TC-23 (V56 trên dữ liệu V49), TC-25, TC-27, TC-28. Không dùng chữ KHỚP SPEC.

## 6. Việc còn lại và lưu ý

- **Báo Tuấn Anh** (chủ bảng): hai bảng và hai cột V49 đã bỏ bằng V56.
- ERD và sơ đồ lớp trong `docs/specs/db/**` và `docs/report/doc-sections/3-3-2-*` còn vẽ các bảng đã bỏ (do công cụ sinh, chưa chạy lại).
- Câu hỏi E4 (tên Sở: CLAUDE.md ghi Sở Giao thông Vận tải, trang soxaydung.hanoi.gov.vn ghi Sở Xây dựng) còn mở.
- Minor từ REVIEW-2: N1 (`payOrder` kiểm tra hồ sơ chờ trước idempotency, gửi lại cùng khóa sau khi hồ sơ mới nộp thì nhận 409 thay vì phản hồi đã lưu; đề xuất phát lại phản hồi), N4 (xem kệ vé ghi một dòng `tblSystemLog` mỗi lần).
- Thẻ vé tháng đang chọn ban đầu ở `ProductPicker` (Cm3) đã xử lý bằng tự chuyển thẻ; test TC-20, TC-23, TC-25 chưa viết.
- Rút hồ sơ (GAP-01) là việc tương lai.
