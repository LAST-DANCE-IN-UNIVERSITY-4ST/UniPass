# REVIEW-2 (round 2, điểm nhẹ) — UNI-38: Ba màn hình hành khách

Đã đọc: `.vibe/UNI-38/SPECS.md`, `PLAN.md`, `TEST.md`, ba trang `docs/overview/.../uni-38-man-hinh-hanh-khach.md`, `REVIEW.md` (vòng 1, gồm §6 "Cập nhật docs"), `docs/api/thu.md`, và toàn bộ mã nguồn/test `PLAN.md` nêu (đọc trực tiếp từ đĩa, không dựa vào mô tả của `REVIEW.md`).

## Tổng điểm: 3/3

(Điểm chỉ để tham khảo, không chặn `approve 4`.)

| # | Tiêu chí | Kết quả | Minh chứng |
|---|---|---|---|
| 1 | Mọi Blocker/Major của `REVIEW.md` đã sửa trong mã/tài liệu, hoặc có câu trả lời người ghi lại | Đạt | R1 (CRITICAL): `frontend/src/services/ticketOrderService.ts:35` nhận `idempotencyKey` làm tham số thay vì tự sinh; `frontend/src/features/tickets/components/ProductPicker.tsx:23` `useMemo(() => ..., [selected])`, `BuyTicketFlow.tsx:27` `useMemo(() => (order ? crypto.randomUUID() : null), [order])` — key ổn định theo lựa chọn/đơn, đúng Trả lời ở `SPECS.md:42`. Đ1: `PassengerAccountServiceImpl.java:68` đã đổi `save` → `saveAndFlush`. Đ2: `TicketRecommendationServiceImpl.java:138-139` hàm `findActiveForMyAccount()` không còn `@Transactional(readOnly = true)` (chỉ còn `@Override`, dùng transaction mặc định của từng repository call), có comment giải thích đúng lý do. Đ3: `frontend/src/features/tickets/lib/ticketErrorMessage.ts:12` `"Đơn mua vé không còn ở trạng thái chờ thanh toán"` khớp đúng `server/.../ErrorCode.java:58` |
| 2 | Mọi câu hành vi của `SPECS.md` truy được tới mã và một dòng `TEST.md` Đạt | Đạt (có một lỗ hổng không chặn, xem mục 2 dưới) | §2 câu 2 → T8 (`TEST.md:29`); câu 4 → T13 (`TEST.md:39`, `QrDisplay.tsx:37` `setInterval(refresh, REFRESH_INTERVAL_MS)`); câu 5 → T11/T12 (`TEST.md:37-38`); câu 6 → T14/T15 (`TEST.md:45-46`) + T4-T6 backend (`TEST.md:15-17`); câu 7/7a → T1/T2 (`TEST.md:7-8`, `TransitAccountScenarioTest.java:21-35`); câu 8 → T3/T4 (`TEST.md:9,15`) |
| 3 | `docs/overview/`, SPECS.md §6 và `docs/api/` khớp mã hiện tại | Đạt | `docs/api/thu.md:421,458` có đúng hai endpoint mới, khớp `TransitAccountController`/`TicketRecommendationController` và `OpenApiConfig.java:113` (`/transit-accounts/**`, `/ticket-recommendations/**`); `docs/overview/chuong-3-.../uni-38...md:49,67` tả đúng cơ chế idempotency key sau khi sửa và đúng trình tự 4 lỗi đã sửa; `docs/overview/00-muc-luc.md:23` có dòng UNI-38 |

## Phát hiện mới ở vòng 2 (round 1 chưa bắt)

| # | Mức | Loại | Vị trí | Mô tả |
|---|---|---|---|---|
| N1 | Minor | Mã (thiếu test) | `frontend/tests/components/tickets/BuyTicketFlow.test.tsx` (không có dòng nào) | Bản sửa R1 (key `Idempotency-Key` ổn định khi thử lại) không có ca nào trong `TEST.md`/Vitest xác minh đúng hành vi "thử lại cùng hành động dùng lại đúng key" — ví dụ: gọi `payTicketOrder` lỗi một lần rồi bấm lại, kiểm `calls` (có sẵn hạ tầng ở `frontend/tests/support/fakeApi.ts:39-41`, đã ghi `headers`) để thấy header `Idempotency-Key` của hai lần gọi giống nhau. Hiện trạng: đọc mã xác nhận `useMemo` đúng (`ProductPicker.tsx:23`, `BuyTicketFlow.tsx:27`), nhưng không có hồi quy nào chặn một sửa đổi sau này vô tình đổi dependency của `useMemo` và làm trôi lại đúng lỗi R1. Không chặn `approve 4` (không phải Blocker/Major/CRITICAL), chỉ nêu để UniBot/người cân nhắc thêm ca test trước khi coi R1 là "đã khóa" lâu dài |
| N2 | Minor | Tài liệu | `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-38-man-hinh-hanh-khach.md:44` | Câu "không có thì `save` một dòng mới" còn dùng động từ `save` — mã thật đã đổi thành `saveAndFlush` (Đ1). Hành vi đích tả đúng (bắt lỗi trùng, đọc lại dòng thắng) nên không sai nghĩa, nhưng chữ `save` dễ hiểu nhầm là tên hàm `save()` cũ. Không bắt buộc sửa (không đổi hành vi bên ngoài), nêu để tiện nếu có lượt cập nhật docs khác |

## Câu hỏi cho người

Không có câu hỏi CRITICAL nào còn mở. R1 (CRITICAL, vòng 1) đã có Trả lời ở `SPECS.md:42` và đã sửa đúng theo Trả lời đó (xác nhận lại bằng đọc mã ở trên).
