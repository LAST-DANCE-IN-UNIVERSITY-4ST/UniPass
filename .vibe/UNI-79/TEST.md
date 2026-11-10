# TEST: UNI-79

Số kỳ vọng lấy từ `SPECS.md` (Answer của người dùng) và tài liệu nguồn đã dẫn; không có công thức giá/phân bổ mới. Số khoá cần trích: Metro 2A ga 1→2 = 8.595, ga 1→12 = 18.625 (chạy lại ca có sẵn sau khi đổi dữ liệu mạng lưới, không tính lại). Các ca ⛔ chờ Q26–Q28.

## Generated cases (T) — chạy qua HTTP thật

| # | API | Input | Expected | Spec | Result |
|---|---|---|---|---|---|
| T1 | `POST /wallets/{id}/top-up-requests` | Ví `ACTIVE`, PIN đúng, `amountVnd=100000`, có `Idempotency-Key` | 200; có `tblPayment` `PENDING`, `Method=PAYMENT_GATEWAY`, `ProviderCode=VNPAY`, `Purpose=WALLET_TOPUP`; `paymentUrl` chứa `vnp_Amount=10000000`; số dư **không đổi**, chưa có dòng sổ cái | Q11, RESEARCH §5 | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T2 | `POST /wallets/{id}/top-up-requests` | `amountVnd` = 9.000 / 10.500 / 20.000.001 | Cả ba: 400 `INVALID_MONEY_AMOUNT`, không tạo `tblPayment` | Q11 (10.000–20.000.000, bội số 1.000, UNI-75 Q10) | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T3 | `POST /wallets/{id}/top-up-requests` | PIN sai | 400 `WALLET_PIN_INCORRECT`, không tạo `tblPayment` | Q11, UNI-75 Q8 | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T4 | `GET /payments/vnpay/ipn` | Đơn `PENDING`, chữ ký đúng, số tiền khớp, `vnp_ResponseCode=00`, `vnp_TransactionStatus=00` | `RspCode=00`; `tblPayment=SUCCEEDED`, `ProviderTxnId` có giá trị; số dư tăng đúng số tiền; có đúng một dòng sổ cái `TOPUP` | Q11, VNPay IPN | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T5 | `GET /payments/vnpay/ipn` | Gọi lại đúng IPN của T4 | `RspCode=02`; số dư và sổ cái **không đổi** (không cộng đôi) | Q12 (idempotent), VNPay IPN | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T6 | `GET /payments/vnpay/ipn` | Chữ ký sai | `RspCode=97`; đơn vẫn `PENDING`, số dư không đổi | VNPay IPN | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T7 | `GET /payments/vnpay/ipn` | Chữ ký đúng nhưng `vnp_Amount` khác số tiền đơn | `RspCode=04`; đơn không `SUCCEEDED`, số dư không đổi, có dòng `tblSystemLog` | Q12 (lệch số tiền → từ chối) | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T8 | `GET /payments/vnpay/ipn` | Chữ ký đúng, `vnp_ResponseCode=24` (khách huỷ) | `RspCode=00`; đơn `CANCELLED`, số dư không đổi | VNPay response codes | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T9 | `GET /payments/vnpay/return` | Không có IPN; QueryDr giả báo `ResponseCode=00`, `TransactionStatus=00`, số tiền khớp | Đơn `SUCCEEDED`, số dư tăng đúng một lần; gọi lại Return không cộng thêm | Q23 (D1), RESEARCH §5 bước 4 | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T10 | `GET /payments/vnpay/return` | Tham số trên URL báo thành công nhưng QueryDr giả báo `TransactionStatus=01` | Đơn vẫn `PENDING`, số dư không đổi (không tin tham số URL) | VNPay: Return URL không được cập nhật đơn | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T11 | `GET /wallets/{id}/top-up-requests/{paymentId}` | Đơn `PENDING` quá 15 phút kể từ `CreatedAt` (đồng hồ giả) | Đơn `FAILED`, số dư không đổi (không có mã lỗi riêng, vì lý do hết hạn không được lưu) | Q12 | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T12 | `GET /wallets/{id}/top-up-requests/{paymentId}` | `paymentId` của người khác | 404 (không lộ đơn của người khác) | UNI-75 Q4 (cùng quy tắc sở hữu) | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T13 | `POST /wallets/{id}/top-up` (trực tiếp) | Cờ `PAYMENT_DIRECT_TOPUP_ENABLED` mặc định (tắt) | Từ chối `DIRECT_TOPUP_DISABLED`, số dư không đổi; khi bật cờ, hành vi như UNI-72/75 (các ca có sẵn vẫn đạt) | Q22 = B | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T14 | `POST /wallets/{id}/top-up-requests` | Thiếu `Idempotency-Key`; rồi gửi hai lần cùng key và cùng số tiền | 400 `IDEMPOTENCY_KEY_INVALID`; hai lần cùng key trả cùng `paymentId`, chỉ một dòng `tblPayment` | UNI-72 Q8 | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T15 | Giá Metro 2A sau khi cập nhật dữ liệu mạng lưới | Chạy lại các ca giá có sẵn của Tuấn Anh | Ga 1→2 = 8.595 VND; ga 1→12 = 18.625 VND | Số khoá `CLAUDE.md` | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T16 | `NetworkDemoSeeder` | Chạy seed hai lần với JSON toạ độ ga thật | Ga đã có được cập nhật tên/toạ độ, `StopId` và `cumulativeM` không đổi; lần hai không tạo thêm dòng | Q18 | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T17 | `NetworkDemoSeeder` | Sau seed, so từng ga metro 2A/3.1 với `hanoi-metro-stations.json` | `Latitude/Longitude` bằng giá trị nguồn OSM (sai số ≤ 0,000001°) | Q24 (nguồn: `hanoi_metro.geojson`) | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T18 | `GET /rides/mine` | Chuyến có điểm lên/xuống | `originLatitude/Longitude`, `destinationLatitude/Longitude` bằng `tblStop` của điểm đó; `null` khi không ghi điểm | Q20 | Chưa chạy được: `.env` thiếu khoá, xem SESSION |
| T19 ⛔ | Đổi mã điểm | Sau khi có quy tắc ở Q26 | Mọi lớp kiểm thử tham chiếu mã mới, số kỳ vọng không đổi | Q25, Q26 | Chờ Q26 |
| T20 ⛔ | Tuyến demo không thật | Theo Q27 | Chờ trả lời | Q27 | Chờ Q27 |
| T21 ⛔ | Toạ độ ga bus Transerco/BRT | Theo Q28 | Toạ độ bằng dữ liệu nguồn người dùng gửi | Q28 | Chờ Q28 |

## Screen cases (S) — người dùng xem trên trình duyệt

| # | Màn | Thao tác | Expected | Spec | Result |
|---|---|---|---|---|---|
| S1 | Bù trừ: thẻ nhiệm vụ | Có nhiệm vụ của kỳ 10/2026 | Dòng "Tháng 10/2026", không chuỗi `{{…}}` hay `{MM/yyyy}` | Q1 | Chưa test |
| S2 | Bù trừ: chi tiết kỳ | Vào xem kỳ vừa tạo | Tiêu đề "Kỳ bù trừ tháng 10/2026" | Q1 | Chưa test |
| S3 | Bù trừ: dòng thời gian (`OverviewTab`) | Kỳ có sao kê | Chỉ các mốc backend trả; mốc thiếu hiện "—", không có mốc cộng thêm giây/phút | Q4 | Chưa test |
| S4 | Bù trừ, sao kê, phê duyệt | Mở bảng chi tiết | Mọi số tiền dạng `1.234.567 đ`; ngày dạng `dd/MM/yyyy` | Q3, Q5 | Chưa test |
| S5 | Ví: nạp tiền | Nhập 100.000, PIN | Hiện nhãn "SANDBOX / TIỀN GIẢ LẬP"; chuyển sang trang VNPay Sandbox; số dư chưa đổi trước khi quay về | Q11, Q13 | Chưa test |
| S6 | Ví: kết quả nạp | Quay về sau khi thanh toán thành công / bị huỷ / chờ | Ba trạng thái hiện đúng, số dư đúng, biên lai có nhãn SANDBOX | Q12, Q13 | Chưa test |
| S7 | Chi tiết tuyến (mua vé) | Mở tuyến Metro 2A | Bản đồ nền OSM, đường tuyến qua đúng vị trí thật của từng ga, nhãn ga đọc được, ga đầu/cuối nổi bật, có "© OpenStreetMap contributors" | Q15, Q16, Q24 | Chưa test |
| S8 | Lịch sử chuyến đi | Mở chuyến đã đi có điểm lên/xuống | Hai dấu đánh dấu đúng ga lên và xuống, phân biệt được | Q20 | Chưa test |
| S9 | Bản đồ trên điện thoại (≈ 390 px) | Mở lại S7 | Không tràn ngang, thao tác chạm kéo/phóng to được | `unipass-responsive-ui` | Chưa test |

## Unit behaviors (U)

| # | Hành vi | Oracle | Bug bắt được | Result |
|---|---|---|---|---|
| U1 | `formatMoneyVnd(1234567)` | `"1.234.567 đ"` (Q5) | Dấu phân cách sai, thiếu "đ" | Đạt — `clearingFormat.test.ts` U1 |
| U2 | `formatPeriodMonth("2026-10-01")` | `"10/2026"` (Q1) | Đảo tháng/năm | Đạt — `clearingFormat.test.ts` U2 |
| U3 | `formatPeriodMonth(undefined, "CLR-20261001-001")` | `"10/2026"` (Q1) | Hỏng khi chỉ có `runNo` | Đạt — `clearingFormat.test.ts` U3 |
| U4 | `formatDate("2026-10-01")` ở bất kỳ múi giờ nào | `"01/10/2026"` (Q3) | Lệch ngày do parse UTC | Đạt — `clearingFormat.test.ts` U4 |
| U5 | `formatDateTime("2026-10-31T17:30:00Z")` | `"01/11/2026 00:30"` (Q3, Asia/Ho_Chi_Minh = UTC+7) | Hiện theo múi giờ trình duyệt | Đạt — `clearingFormat.test.ts` U5 |
| U6 | Từ điển i18n `vi.json`/`en.json` | Không khoá nào bị khai trùng trong cùng nhóm (Q1) | Chuỗi `{{month}}` thế chỗ `{{period}}` | Đạt — `dictionaryKeys.test.ts` |
| U7 | `VnPaySigner.sign` với bộ tham số cố định | Chữ ký HMAC-SHA512 tính độc lập bằng `openssl` (bước 4 lưu làm fixture, không tính bằng chính hàm) | Sai thứ tự sắp xếp, sai mã hoá | Đạt — `VnPaySignerTest` (vector tính bằng `openssl`) |
| U8 | `VnPaySigner.verify` khi đổi một tham số | `false` (VNPay IPN: kiểm chữ ký) | Chấp nhận dữ liệu bị sửa | Đạt — `VnPaySignerTest` |
| U9 | `VnPaySigner.toVnpAmount(100000)` | `10000000` kiểu `long` (VNPay: nhân 100) | Dùng số thực, tràn int | Đạt — `VnPaySignerTest` |
| U10 | `TopUpPaymentMapper.toResponse` | Mỗi trường đích bằng trường nguồn, không lộ `ProviderCode`/bí mật | Sót hoặc lộ trường | Đạt — `TopUpPaymentMapperTest` |
| U11 | `mapGeometry.boundsOf(stops)` | Khung chứa mọi điểm; một điểm đơn lẻ vẫn trả khung hợp lệ | Khung rỗng, chia 0 | Đạt — `mapGeometry.test.ts` |
| U12 | `mapGeometry.isValidCoordinate` | `false` với NaN, vĩ độ ngoài [-90, 90], kinh độ ngoài [-180, 180] | Vẽ điểm sai chỗ | Đạt — `mapGeometry.test.ts` |
