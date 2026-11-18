# REVIEW-2 UNI-80 (vòng 2, auto-review-round2)

Không chạy test, không sửa mã, không đọc `.env`. Chỉ đọc kết quả đã ghi trong `TEST.md` và đối chiếu mã. Không tin kết luận vòng 1: đã kiểm lại từng Major trong mã hiện tại.

## 1. Tổng điểm: 0/3

Điểm chỉ để tham khảo. Điều chặn `approve 4` là: còn Major mở (F1, F3) và CRITICAL chưa có câu trả lời (R1, R4).

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker và Major của `REVIEW.md` đã sửa hoặc có câu trả lời của người | Chưa đạt | F2 đã sửa (`SPECS.md:116`). Nhưng F1 và F3 vẫn mở, chưa có Answer: `TopUpPaymentServiceImpl.java:98` (`@Transactional`) và `:167` (`gatewayClient.createOrder` trong giao dịch); `PLAN.md:95-96`; `SPECS.md:128-129` ghi "Chờ người". Q16 đã đồng ý "từng mục đề xuất", trong đó có "tách lời gọi mạng ra ngoài giao dịch DB" |
| 2 | Mỗi câu hành vi trong `SPECS.md` có mã và dòng `TEST.md` đạt | Chưa đạt | Q16 (tách lời gọi mạng) không có mã và không có ca: `TEST.md:31` "Đạt một phần". T22 vẫn "Chưa có ca" (`TEST.md:30`). S15 "Chưa test" (`TEST.md:59`). S10 và S12 chưa chụp lại (`TEST.md:54,56`), mà Q10 và Q9 nằm trong các dòng này. Q15 (truy cập) chưa kiểm |
| 3 | `docs/overview/`, mục 6 `SPECS.md`, `docs/api/` khớp mã | Chưa đạt | Tài liệu ghi trung thực các việc còn mở (`SPECS.md:101-120`, đúng với mã). Nhưng có chỗ mâu thuẫn và chưa đồng bộ, xem N1, N2. `docs/api` `check=ok` (`TEST.md:87`) |

Ghi chú công bằng: các phần đã làm đúng và có ca đạt gồm lọc sổ cái theo `category` (T1-T9), lọc lịch sử chuyến (T10-T16), `/return` thu hẹp (T24-T26), chốt chặn host (T27), `topUpChannel` (T31). Số khoá 8.595 / 18.625 / 4.000 / 216.585 + 83.415 không đổi (`TEST.md:89-96`). `TapRideScenarioTest.T6` lỗi do mã ga cũ từ UNI-79, nằm ngoài UNI-80 như `TEST.md:98-106` ghi.

## 2. Xác nhận lại các phát hiện vòng 1 (vẫn đúng trong mã hiện tại)

| # | Trạng thái hiện tại | Căn cứ |
|---|---|---|
| F1 | Mở. Chưa có quyết định | `PLAN.md:95` |
| F3 / R1 | Mở. Lời gọi cổng vẫn trong giao dịch | `TopUpPaymentServiceImpl.java:98,167` |
| F4 | Mở. `queryWindowOpen` ghi mốc 2 giây trước khi hỏi cổng, và `removeIf` quét cả map mỗi lượt gọi | `TopUpPaymentServiceImpl.java:205, 213-225` |
| F6 | Mở. `ISSUED` có `validTo` đã qua vẫn là "Đang dùng", trái G8 | `ticketGrouping.ts:15-18` (chỉ nhánh `ACTIVE` xét `validTo`) |
| F7 | Mở. `ModeId = 2` cứng, `BUS` là `ModeId <> 2` | `RideJdbcRepository.java:188-192` |
| F9 | Mở. Nhánh 400 chỉ `log.warn`, không ghi `tblSystemLog` | `WalletServiceImpl.java:195-198`, `RideHistoryServiceImpl.java:103-105, 111-115` |

## 3. Phát hiện mới vòng 1 bỏ sót

| # | Mức | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|
| N1 | Minor | Tài liệu | `PLAN.md:89` so với `TEST.md:30` | Q16 | `PLAN.md` mục 5 nói "Ca T22 vẫn kiểm không kẹt `PENDING`", còn `TEST.md` T22 ghi "Chưa có ca" vì cổng giả luôn nhận đơn. Hai tài liệu nói ngược nhau; T22 là ca duy nhất chứng minh bản ghi `PENDING` bị huỷ khi cổng từ chối, đúng lý do `PLAN.md:89` dùng để bỏ việc tách giao dịch | Thêm chế độ từ chối vào `FakeZaloPayGatewayClient` và ca T22, hoặc sửa PLAN cho đúng thực tế |
| N2 | Minor | Mã | `TopUpPaymentServiceImpl.java:198` | G7, Q16 | `confirmFromReturn` nhận `clientIp` nhưng không dùng. Giới hạn 2 giây chỉ theo `app_trans_id`, nên một người gọi liên tục với nhiều `app_trans_id` hợp lệ vẫn gọi cổng không giới hạn tổng, và map `lastReturnQuery` chỉ được dọn khi có lượt gọi mới | Dùng `clientIp` hoặc bỏ tham số; ghi giới hạn vào tài liệu |
| N3 | Minor | Tài liệu | `TEST.md:27` (T19), `PLAN.md:15` (G5) | G5 | G5 và Q16 = A nói đơn `CANCELLED` cũng được cộng, nhưng T19 "Không áp dụng". Nhánh `CANCELLED` còn trong mã chưa có ca và chưa có đường đặt trạng thái; spec và test không khớp (REVIEW P5 chưa xử lý) | Ghi vào `SPECS.md` mục 6 là nhánh dự phòng hoặc bỏ nhánh |
| N4 | Minor | Mã | `RideJdbcRepository.java:182-185` | Q8, T12 | `to` là 23:59:59.999 theo `rideFilter`, còn `BoardedAt <= ?` so với mốc có độ chính xác micro giây; chuyến lên lúc 23:59:59.9995 bị loại. Hiếm, và T12 chỉ thử 23:59 | Dùng `BoardedAt < ngày kế tiếp 00:00` ở mức truy vấn |

## 4. Câu hỏi cho người (CRITICAL chưa có trả lời)

| # | Mức | Câu hỏi | Đề xuất |
|---|---|---|---|
| R1 | CRITICAL | Q16 đã đồng ý "tách lời gọi mạng ra ngoài giao dịch DB", nhưng mã chưa làm (`TopUpPaymentServiceImpl.java:98,167`). Làm đúng Q16 hay bỏ mục này và ghi lý do vào Answer? | Quyết định thuộc về người. Nếu bỏ, ghi rõ vào Answer Q16 và bổ sung ca T22 |
| R4 | CRITICAL | G1-G12 của `PLAN.md` đều là giả định chờ xác nhận (`PLAN.md:5-7`). `SESSION.md` ghi "G1-G12 chưa được người dùng xác nhận". G2, G5, G6, G7 chạm tiền và quyền. Người xác nhận chưa? | Ghi nguyên văn câu trả lời vào `PLAN.md` hoặc `SESSION.md` |
| R5 | CRITICAL | F1: để trống `ZALOPAY_KEY1/2` và bỏ fallback sau dấu `:` (`PLAN.md:39,95`) hay giữ giá trị sandbox công khai? Đổi sẽ làm `.env` hiện có không khởi động | Người quyết định; nếu giữ thì ghi Answer |

R2 và R3 đã được xử lý bằng sửa mã (bỏ dòng phí, dùng `paidAt`), nhưng người chưa trả lời nguyên văn (`SPECS.md:131`).

## 5. Cần làm trước `approve 4`

1. Người trả lời R1, R4, R5.
2. Thêm ca T22 (cổng giả từ chối), chụp S10 và S12, chạy hoặc ghi lý do bỏ S15.
3. UniBot sửa F4, F6, F7, F9, F10 (Minor, không chặn nhưng rẻ).
