# TEST: UNI-79

Số kỳ vọng lấy từ `SPECS.md` (Answer của người dùng) và tài liệu nguồn đã dẫn; không có công thức giá/phân bổ mới. Số khoá cần trích: Metro 2A ga 1→2 = 8.595, ga 1→12 = 18.625 (chạy lại ca có sẵn sau khi đổi dữ liệu mạng lưới, không tính lại). Các ca ⛔ chờ Q26–Q28.

## Generated cases (T) — chạy qua HTTP thật

| # | API | Input | Expected | Spec | Result |
|---|---|---|---|---|---|
| T1 | `POST /wallets/{id}/top-up-requests` | Ví `ACTIVE`, PIN đúng, `amountVnd=100000`, có `Idempotency-Key` | 200; có `tblPayment` `PENDING`, `Method=PAYMENT_GATEWAY`, `ProviderCode=ZALOPAY`, `Purpose=WALLET_TOPUP`; thân tạo đơn gửi `amount=100000` (VND, không nhân 100) và `expire_duration_seconds=960`; `sandbox=true` vì host là `sb-openapi.zalopay.vn`; số dư **không đổi**, chưa có dòng sổ cái | Q11, Q29, ZaloPay create | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T2 | `POST /wallets/{id}/top-up-requests` | `amountVnd` = 9.000 / 10.500 / 20.000.001 | Cả ba: 400 `INVALID_MONEY_AMOUNT`, không tạo `tblPayment` | Q11 (10.000–20.000.000, bội số 1.000, UNI-75 Q10) | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T3 | `POST /wallets/{id}/top-up-requests` | PIN sai | 400 `WALLET_PIN_INCORRECT`, không tạo `tblPayment` | Q11, UNI-75 Q8 | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T4 | `POST /payments/zalopay/callback` | Đơn `PENDING`, `mac` đúng với key2, `amount` khớp | `return_code=1`; `tblPayment=SUCCEEDED`; số dư tăng đúng số tiền; có đúng một dòng sổ cái `TOPUP` | Q11, ZaloPay callback | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T5 | `POST /payments/zalopay/callback` | Gọi lại đúng callback của T4 | `return_code=2`; số dư và sổ cái **không đổi** | Q12 (idempotent), ZaloPay callback | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T6 | `POST /payments/zalopay/callback` | `mac` sai | `return_code=-1`; đơn vẫn `PENDING`, số dư không đổi | ZaloPay callback | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T7 | `POST /payments/zalopay/callback` | `mac` đúng nhưng `amount` khác số tiền đơn | `return_code=-1`; đơn vẫn `PENDING`, số dư không đổi | Q12 (lệch số tiền → từ chối) | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T8 | `GET /payments/zalopay/return` | Query giả báo `return_code=2` | Đơn `FAILED`, số dư không đổi. ZaloPay không có callback huỷ như mã 24 của VNPay | ZaloPay query | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T9 | `GET /payments/zalopay/return` | Query giả báo `return_code=1`, số tiền khớp | Đơn `SUCCEEDED`, số dư tăng đúng một lần; gọi lại không cộng thêm | Q23, ZaloPay query | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T10 | `GET /payments/zalopay/return` | Query giả báo `return_code=3` (đang xử lý) | Đơn vẫn `PENDING`, số dư không đổi (không tin redirect) | ZaloPay query | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T11 | `GET /wallets/{id}/top-up-requests/{paymentId}` | Đơn `PENDING` quá 15 phút kể từ `CreatedAt` (đồng hồ giả) | Đơn `FAILED`, số dư không đổi (không có mã lỗi riêng, vì lý do hết hạn không được lưu) | Q12 | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T12 | `GET /wallets/{id}/top-up-requests/{paymentId}` | `paymentId` của người khác | 404 (không lộ đơn của người khác) | UNI-75 Q4 (cùng quy tắc sở hữu) | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T13 | `POST /wallets/{id}/top-up` (trực tiếp) | Cờ `PAYMENT_DIRECT_TOPUP_ENABLED` mặc định (tắt) | Từ chối `DIRECT_TOPUP_DISABLED`, số dư không đổi; khi bật cờ, hành vi như UNI-72/75 (các ca có sẵn vẫn đạt) | Q22 = B | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T14 | `POST /wallets/{id}/top-up-requests` | Thiếu `Idempotency-Key`; rồi gửi hai lần cùng key và cùng số tiền | 400 `IDEMPOTENCY_KEY_INVALID`; hai lần cùng key trả cùng `paymentId`, chỉ một dòng `tblPayment` | UNI-72 Q8 | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T15 | Giá Metro 2A sau khi cập nhật dữ liệu mạng lưới | Chạy lại các ca giá có sẵn của Tuấn Anh | Ga 1→2 = 8.595 VND; ga 1→12 = 18.625 VND | Số khoá `CLAUDE.md` | Chưa chạy |
| T16 | `NetworkDemoSeeder` | Chạy seed hai lần với JSON toạ độ ga thật | Ga đã có được cập nhật tên/toạ độ, `StopId` và `cumulativeM` không đổi; lần hai không tạo thêm dòng | Q18 | Chưa chạy |
| T17 | `NetworkDemoSeeder` | Sau seed, so từng ga metro 2A/3.1 với `hanoi-metro-stations.json` | `Latitude/Longitude` bằng giá trị nguồn OSM (sai số ≤ 0,000001°) | Q24 (nguồn: `hanoi_metro.geojson`) | Chưa chạy |
| T18 | `GET /rides/mine` | Chuyến có điểm lên/xuống | `originLatitude/Longitude`, `destinationLatitude/Longitude` bằng `tblStop` của điểm đó; `null` khi không ghi điểm | Q20 | Chưa chạy |
| T19 ⛔ | Đổi mã điểm | Sau khi có quy tắc ở Q26 | Mọi lớp kiểm thử tham chiếu mã mới, số kỳ vọng không đổi | Q25, Q26 | Chờ Q26 |
| T20 ⛔ | Tuyến demo không thật | Theo Q27 | Chờ trả lời | Q27 | Chờ Q27 |
| T21 ⛔ | Toạ độ ga bus Transerco/BRT | Theo Q28 | Toạ độ bằng dữ liệu nguồn người dùng gửi | Q28 | Chờ Q28 |
| T22 | `POST /payments/zalopay/callback` | `mac` đúng, `app_id` khác app đang cấu hình | `return_code=-1`; đơn vẫn `PENDING`, số dư không đổi | Q30, callback overview | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T23 | `POST /payments/zalopay/callback` | Đơn đã `FAILED` vì quá 15 phút, rồi callback hợp lệ, số tiền khớp, `app_id` khớp | `return_code=1`, đơn `SUCCEEDED`, số dư tăng đúng một lần; callback lặp `return_code=2` | Q30 | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |
| T24 | `GET /payments/zalopay/return` | Query mã 2 đóng `FAILED`, sau đó query mã 1 cùng số tiền | Đơn `SUCCEEDED`, số dư tăng đúng một lần; lần hỏi sau không cộng thêm | Q30 | Đạt — `ZaloPayTopUpScenarioTest` (2026-11-11) |

## Screen cases (S) — người dùng xem trên trình duyệt

| # | Màn | Thao tác | Expected | Spec | Result |
|---|---|---|---|---|---|
| S1 | Bù trừ: thẻ nhiệm vụ | Có nhiệm vụ của kỳ 10/2026 | Dòng "Tháng 10/2026", không chuỗi `{{…}}` hay `{MM/yyyy}` | Q1 | Chưa test |
| S2 | Bù trừ: chi tiết kỳ | Vào xem kỳ vừa tạo | Tiêu đề "Kỳ bù trừ tháng 10/2026" | Q1 | Chưa test |
| S3 | Bù trừ: dòng thời gian (`OverviewTab`) | Kỳ có sao kê | Chỉ các mốc backend trả; mốc thiếu hiện "—", không có mốc cộng thêm giây/phút | Q4 | Chưa test |
| S4 | Bù trừ, sao kê, phê duyệt | Mở bảng chi tiết | Mọi số tiền dạng `1.234.567 đ`; ngày dạng `dd/MM/yyyy` | Q3, Q5 | Chưa test |
| S5 | Ví: nạp tiền | Nhập 100.000, PIN | Nhãn SANDBOX chỉ hiện khi response `sandbox=true`; chuyển sang trang ZaloPay Sandbox; số dư chưa đổi trước khi quay về | Q11, Q13, Q29 | Chưa test |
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
| U7 | `ZaloPaySigner.createMac` và `queryMac` với bộ tham số trên tài liệu ZaloPay | Hai chuỗi hex tính bằng `openssl dgst -sha256 -hmac` (không lấy mac in trên trang, vì mac đó không khớp key) | Sai thứ tự trường, nhân 100 | Đạt — `ZaloPaySignerTest` (4 ca, 2026-11-11) |
| U8 | `ZaloPaySigner.callbackValid` khi đổi `data` | `false` | Chấp nhận callback bị sửa | Đạt — `ZaloPaySignerTest` |
| U9 | Số tiền gửi sang ZaloPay khi đơn 100.000 VND | `100000` kiểu số nguyên VND (ZaloPay không nhân 100) | Nhân 100 như VNPay | Đạt — T1 `gateway.lastAmount` trong `ZaloPayTopUpScenarioTest` (2026-11-11) |
| U10 | `TopUpPaymentMapper.toResponse` | Mỗi trường đích bằng trường nguồn, không lộ `ProviderCode`/bí mật | Sót hoặc lộ trường | Đạt — `TopUpPaymentMapperTest` |
| U11 | `mapGeometry.boundsOf(stops)` | Khung chứa mọi điểm; một điểm đơn lẻ vẫn trả khung hợp lệ | Khung rỗng, chia 0 | Đạt — `mapGeometry.test.ts` |
| U12 | `mapGeometry.isValidCoordinate` | `false` với NaN, vĩ độ ngoài [-90, 90], kinh độ ngoài [-180, 180] | Vẽ điểm sai chỗ | Đạt — `mapGeometry.test.ts` |
| U13 | `ZaloPayEndpoints.sandboxApi` | `true` chỉ với `https://sb-openapi.zalopay.vn`; `false` với `openapi.zalopay.vn`, host giả, và `http` | Nhãn SANDBOX khi URL chỉ chứa chữ `sb-openapi` | Đạt — `ZaloPayEndpointsTest` (2026-11-11) |
| U14 | `ZaloPayEndpoints.orderLifetimeSeconds(15)` | `960` (15 phút + 1 phút), kẹp trong 300–2.592.000 của tài liệu ZaloPay | Đơn ZaloPay hết hạn cùng lúc với cửa sổ của mình | Đạt — `ZaloPayEndpointsTest` |
