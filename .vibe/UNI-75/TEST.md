# TEST: UNI-75

Mọi số liệu kỳ vọng lấy từ `SPECS.md` (các Answer "theo đề xuất") — không có công thức giá/phân bổ mới nên không cần trích số liệu khóa (8.595/18.625/4.000/216.585+83.415).

## Generated cases (T) — chạy qua HTTP thật, backend + frontend

| # | Màn/API | Input | Expected | Spec | Result |
|---|---|---|---|---|---|
| T1 | `POST /passenger-tickets/{id}/cancel` | Vé `ISSUED`, `AllocationStatus=NOT_REQUIRED`, của đúng người gọi | 200; `tblPassengerTicket.Status=CANCELLED`; `tblLedgerEntry` có dòng `REFUND` chiều `CR` đúng `PricePaidVnd`; `tblPayment` có dòng `purpose=REFUND, direction=OUT, status=SUCCEEDED, amountVnd=PricePaidVnd`; số dư ví tăng đúng `PricePaidVnd` | SPECS Q1, Q2 | |
| T2 | `POST /passenger-tickets/{id}/cancel` | Vé `ACTIVE` (đã kích hoạt) | 409 `TICKET_NOT_CANCELLABLE` | SPECS Q2 | |
| T3 | `POST /passenger-tickets/{id}/cancel` | Vé `ISSUED` nhưng `AllocationStatus=FINALIZED` | 409 `TICKET_ALLOCATION_LOCKED` | SPECS Q3 | |
| T4 | `POST /passenger-tickets/{id}/cancel` | Vé của tài khoản khác | 404 `PASSENGER_TICKET_NOT_FOUND` (không lộ vé người khác tồn tại) | SPECS Q4 | |
| T5 | `POST /passenger-tickets/{id}/cancel` | Gọi lại đúng `Idempotency-Key` sau khi đã hủy thành công | 200, trả lại đúng kết quả cũ, **không** tạo thêm dòng `REFUND` thứ hai (đếm số dòng ledger trước/sau bằng nhau) | SPECS Q1 (áp dụng mẫu chống nạp đôi UNI-72) | |
| T6 | `POST /passenger-tickets/{id}/cancel` | Gọi lại với `Idempotency-Key` khác sau khi đã `CANCELLED` | 409 `TICKET_NOT_CANCELLABLE` (trạng thái đã đổi, không hoàn đôi) | SPECS Q1, Q2 | |
| T7 | `POST /wallets/{id}/pin` | Chưa có PIN, `newPin=123456` | 200, `GET /wallets/{id}/pin` sau đó trả `isSet=true` | SPECS Q8 | |
| T8 | `POST /wallets/{id}/pin` | Đã có PIN, `currentPin` sai | 400 `CURRENT_PIN_INCORRECT` | SPECS Q8 | |
| T9 | `POST /wallets/{id}/top-up` | Chưa từng đặt PIN, body có `pin="123456"` | 409 `WALLET_PIN_NOT_SET` | SPECS Q8, Q9 | |
| T10 | `POST /wallets/{id}/top-up` | Đã đặt PIN, body `pin` sai | 400 `WALLET_PIN_INCORRECT`; `tblWalletPin.FailedAttempts` tăng 1 | SPECS Q8 | |
| T11 | `POST /wallets/{id}/top-up` | Sai PIN liên tiếp đủ 5 lần, lần thứ 6 gửi đúng PIN | 409 `WALLET_PIN_LOCKED` (vẫn khóa dù PIN đúng) | SPECS Q8 (khóa 15 phút sau 5 lần sai) | |
| T12 | `POST /wallets/{id}/top-up` | PIN đúng, `amountVnd=50000` | 200, số dư tăng đúng 50.000đ (hành vi idempotency giữ nguyên như UNI-72) | SPECS Q9 | |
| T13 | `POST /wallets/{id}/top-up` | `amountVnd=5000` (dưới tối thiểu) | 400 | SPECS Q10 | |
| T14 | `POST /wallets/{id}/top-up` | `amountVnd=10500` (không phải bội số 1.000) | 400 | SPECS Q10 | |
| T15 | `POST /wallets/{id}/top-up` | `amountVnd=25000000` (vượt tối đa) | 400 | SPECS Q10 | |
| T16 | `GET /rides/mine` | Tài khoản có N chuyến `COMPLETED` | 200, danh sách N phần tử, sắp xếp `BoardedAt` mới nhất trước, đủ trường tuyến/ga/giờ/cước | SPECS Q7 | |
| T17 | `GET /rides/mine` | Tài khoản chưa có chuyến nào | 200, danh sách rỗng (không lỗi) | SPECS Q7 | |
| S1 | Màn Ví điện tử | Mở lần đầu, chưa đặt PIN | Hiện banner `HeroBanner` theo thiết kế mới; bấm "Nạp tiền" → bắt đặt PIN trước khi nhập số tiền | SPECS Q9, Q12 | |
| S2 | Màn Ví điện tử | Đã có PIN, nạp 50.000đ | Modal nhập PIN 6 số kiểu MoMo (`Input.OTP`) hiện ra trước khi gửi API | SPECS Q9 | |
| S3 | Màn Vé của tôi | Vé `ISSUED` | Hiện nút "Hủy vé"; bấm → `Popconfirm` ghi rõ số tiền hoàn → hủy thành công cập nhật trạng thái tại chỗ | SPECS Q2 | |
| S4 | Màn Vé của tôi | Vé `ACTIVE`/`EXPIRED` | Không hiện nút "Hủy vé" | SPECS Q2 | |
| S5 | Màn Lịch sử chuyến đi | Có dữ liệu `tblRide` | Thay placeholder "Đang phát triển" bằng danh sách thật theo thiết kế mới | SPECS Q7, Q12 | |
| S6 | Màn Chốt kỳ bù trừ (`/settlement`) | Người dùng có quyền `SETTLEMENT:RUN` | Thay `PagePlaceholder` bằng `SettlementJobsPanel`: danh sách kỳ, nút Tính toán/Tính lại theo đúng trạng thái | SPECS Q5, Q6 | |
| S7 | Màn Chốt kỳ bù trừ (`/settlement`) | Người dùng không có quyền nào trong 3 quyền liên quan | Vẫn hiện `PagePlaceholder` kèm dòng giải thích cần quyền | SPECS Q6 | |

## Unit-test run (U) — domain, không boot Spring

| # | Hành vi | Input → Output | Spec | Result |
|---|---|---|---|---|
| U1 | `WalletPinMapper.toResponse` | `WalletPin(pinHash, pinSetAt, lockedUntil=null)` → `WalletPinStatusResponse(isSet=true, lockedUntil=null)`; `null` entity → `isSet=false` | SPECS Q8 | |
| U2 | `RideHistoryMapper.toResponse` | `RideRecord` + map tên tuyến/ga → đủ trường hiển thị, không tự tính lại cước (chỉ copy `FareAmountVnd` đã có) | SPECS Q7 | |

## Ghi chú

- Không có test nào cần trích số liệu khóa 8.595/18.625/4.000/216.585+83.415 vì task không đổi công thức giá/phân bổ.
- T5/T6 là trọng tâm "làm cẩn thận" theo yêu cầu #5 của người dùng — bắt buộc phải chạy thật (không chỉ đọc code) trước khi báo Đạt, học từ lỗi F1 UNI-72 (idempotency key không được tái dùng đúng).
