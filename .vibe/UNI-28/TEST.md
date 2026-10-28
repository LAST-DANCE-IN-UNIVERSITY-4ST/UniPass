# Tests: UNI-28

Status: `APPROVED` (auto-advance từ approve 1, 28/10/2026); kết quả bước 4: tất cả đạt (T1 đến T20, U1 đến U8), 28/10/2026

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung:
- Ca T chạy toàn ứng dụng trên PostgreSQL thật đã qua Flyway (V01 đến V18), database `unipass_wallet_test` (dùng lại `WalletScenarioSupport`). T1 đến T15, T17 và T19 gọi `FareMediumService` trực tiếp (hàm Java, không đăng nhập); T16 và T18 đi qua HTTP với phiên đăng nhập của hành khách; T20 là review tĩnh. Ca U là hàm thuần, không Spring. `DisplayName` bắt đầu bằng `UNI-28 T…` hoặc `UNI-28 U…`.
- Khóa Ed25519, khóa công khai và pepper của test do `TestQrKeys` sinh bằng JDK và đặt vào cấu hình; có cặp khóa thứ hai làm QR giả. Không dùng khóa thật.
- "Ví A" = ví `ACTIVE` của một hành khách mới (`newWallet`), mỗi ca dùng ví và UID riêng nên không dọn giữa các ca. "UID" là chuỗi do test đặt, ví dụ `04A1B2C3`.
- Con số duy nhất là **30 giây** (05 §4.3, ticket, Q8). Đồng hồ là `MutableClock` của test: `issuedAt` là giây epoch của giờ cấp, tuổi QR = giờ kiểm tra − `issuedAt`. Không có số tiền.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | 1.1, 1.6, Q4, D9, D10 | function | `activateCard(Ví A, APP_QR)` | Một dòng `tblFareMedium` của ví A: `MediumType = APP_QR`, `Status = ACTIVE`, `IssuedAt` = giờ đồng hồ test, `ExpiresAt`, `BlockedAt` trống, `KeyRef` = mã khóa cấu hình, `TokenHash` khác trống và không bằng id, `TokenLast4` = 4 ký tự cuối của `FareMediumId` | Đạt |
| T2 | 1.1, UP-WAL-02, ticket "Xong khi" | function | Ví A có `APP_QR` đang `ACTIVE`. Kích hoạt tiếp (a) `APP_QR`, (b) `NFC_CARD` UID `04A1B2C3` | Cả hai: `ACTIVE_CARD_ALREADY_EXISTS` (409). Vẫn đúng một dòng của ví A, vẫn `ACTIVE`; không có dòng `NFC_CARD` | Đạt |
| T3 | 1.3, UP-WAL-04 | function | (a) Ví A kích hoạt `CCCD_CHIP` UID `C1`, rồi `APP_QR`. (b) Ví B kích hoạt `NFC_CARD` UID `N1`, rồi `CCCD_CHIP` UID `C2` | Cả bốn kích hoạt thành công; ví A có `CCCD_CHIP` và `APP_QR` cùng `ACTIVE`; ví B có `NFC_CARD` và `CCCD_CHIP` cùng `ACTIVE` | Đạt |
| T4 | 1.2, UP-WAL-03 | function | Ví A có `APP_QR` đang `ACTIVE`. `switchCard(Ví A, NFC_CARD, UID "04A1B2C3", "đổi sang thẻ cứng")` | Thẻ `APP_QR` cũ: `Status = BLOCKED`, `BlockedAt` có giá trị, `BlockReason = "đổi sang thẻ cứng"`. Thẻ `NFC_CARD` mới: `ACTIVE`. Ví A còn đúng một thẻ `APP_QR` hoặc `NFC_CARD` ở `ACTIVE` | Đạt |
| T5 | 1.2, Q5 (b) | function | Ví B đã gắn `NFC_CARD` UID `04A1B2C3`. Ví A có `APP_QR` đang `ACTIVE`; `switchCard(Ví A, NFC_CARD, UID "04A1B2C3", …)` | `FARE_MEDIUM_ALREADY_BOUND` (409). Thẻ `APP_QR` của ví A **vẫn `ACTIVE`** (giao dịch bị hủy cả khóa lẫn kích hoạt), không có dòng mới | Đạt |
| T6 | 1.2, Q5 (b) | function | Ví A chưa có thẻ nào. `switchCard(Ví A, APP_QR, trống, "lần đầu")` | Thành công: một thẻ `APP_QR` `ACTIVE`; không có dòng `BLOCKED` | Đạt |
| T7 | Q5 (a), (c) | function | Ví A có `NFC_CARD` UID `04A1B2C3` `ACTIVE`. (a) `blockMedium(thẻ, BLOCKED, "mất thẻ")`. (b) Khóa lại thẻ đó. (c) `blockMedium(thẻ khác, LOST, "báo mất")`. (d) lý do trống. (e) id không có. (f) kích hoạt lại UID `04A1B2C3` sau (a) | (a) `Status = BLOCKED`, `BlockedAt` và `BlockReason` có giá trị. (b) `FARE_MEDIUM_NOT_ACTIVE` (422). (c) `Status = LOST`. (d) `BLOCK_REASON_REQUIRED` (400), thẻ không đổi. (e) `FARE_MEDIUM_NOT_FOUND` (404). (f) `FARE_MEDIUM_ALREADY_BOUND` (409): thẻ đã khóa không kích hoạt lại, dòng cũ vẫn `BLOCKED` | Đạt |
| T8 | Q4 | function | `activateCard` cho (a) tài khoản không có, (b) ví `SUSPENDED`, (c) ví `CLOSED` | (a) `WALLET_NOT_FOUND` (404). (b), (c) `WALLET_NOT_ACTIVE` (422). Không dòng nào được thêm | Đạt |
| T9 | 1.6, D9 | function | `activateCard(Ví A, NFC_CARD, "04A1B2C3")`; rồi cùng UID cho ví B | Dòng của ví A: `TokenHash` khác trống và **khác** các byte của UID, `TokenLast4 = "B2C3"`. Ví B: `FARE_MEDIUM_ALREADY_BOUND` (409) dù thẻ A còn `ACTIVE`. Bảng không chứa chuỗi `04A1B2C3` ở cột nào | Đạt |
| T10 | 1.4, Q6, Q7, Q8 | function | Ví A có `APP_QR`. Đồng hồ ở giờ `t`. `issueQr(thẻ)` | `qrCode` có dạng `UP1.<FareMediumId>.<giây epoch của t>.<chữ ký>`; `issuedAt = t`, `expiresAt = t + 30 giây`. Chữ ký kiểm được bằng khóa công khai trả về từ `qrPublicKey()` trên chuỗi `UP1|<FareMediumId>|<giây epoch>` | Đạt |
| T11 | 1.5, Q7 | function | Ví A có `APP_QR`; `findByQr(issueQr(thẻ).qrCode)` ngay sau khi cấp | `{fareMediumId = thẻ, transitAccountId = ví A, mediumType = APP_QR}` | Đạt |
| T12 | 1.4, ticket "Xong khi", Q8 | function | QR cấp lúc `t`. Kiểm ở `t + 29 giây`, `t + 30 giây`, `t + 31 giây` và ở `t − 1 giây` | `t + 29`: tìm ra thẻ. `t + 30`: `QR_CODE_EXPIRED` (422). `t + 31`: `QR_CODE_EXPIRED`. `t − 1` (thời điểm ở tương lai): `QR_CODE_EXPIRED` | Đạt |
| T13 | 1.5, D6 | function | (a) chuỗi rác `abc`; (b) đổi một ký tự của id; (c) đổi `issuedAt`; (d) đổi chữ ký; (e) QR ký bằng cặp khóa **khác**; (f) QR sai tiền tố `UP2` | Cả sáu: `QR_CODE_INVALID` (400), kể cả khi QR đó đã quá 30 giây tuổi (chữ ký được kiểm trước tuổi) | Đạt |
| T14 | 1.5, Q9 | function | QR hợp lệ còn tươi của (a) thẻ đã `BLOCKED`, (b) thẻ `LOST`, (c) thẻ có `ExpiresAt` trong quá khứ, (d) id hợp lệ chữ ký đúng nhưng không có dòng nào trong bảng, (e) id của một thẻ `NFC_CARD` được ký đúng | (a), (b), (c): `FARE_MEDIUM_NOT_ACTIVE` (422). (d): `FARE_MEDIUM_NOT_FOUND` (404). (e): `QR_CODE_INVALID` (QR chỉ thuộc `APP_QR`) | Đạt |
| T15 | 1.4, Q8 | function | `issueQr` ở `t` và ở `t + 30 giây` cho cùng một thẻ; kiểm cả hai ở `t + 31 giây` | Hai chuỗi QR khác nhau. Ở `t + 31`: QR cấp lúc `t` là `QR_CODE_EXPIRED` (đã 31 giây), QR cấp lúc `t + 30` dùng được (tuổi 1 giây). QR cũ không bị thu hồi trước khi hết 30 giây của nó: ở `t + 29` QR cấp lúc `t` vẫn dùng được dù đã có QR mới | Đạt |
| T16 | 1.7, Q2, Q3 | function | Hành khách A và B, mỗi người đăng nhập. A: `POST /fare-media/app-qr` cho ví của A; `GET /fare-media/mine`; `GET /fare-media/{id}/qr`; B: `GET /fare-media/{thẻ của A}/qr` và `POST …/block`; A: `POST …/block` với lý do | A: 200 và thẻ `ACTIVE`; `mine` chỉ có thẻ của A (không có thẻ của B); `qr` trả `qrCode`, `issuedAt`, `expiresAt`; B nhận 403 `UNAUTHORIZED` cho cả hai lời gọi, thẻ vẫn `ACTIVE`; A khóa được: 200, `Status = BLOCKED`, và `GET …/qr` sau đó là 422 `FARE_MEDIUM_NOT_ACTIVE` | Đạt |
| T17 | 1.1, Q4 | function | Bốn luồng cùng `activateCard(Ví A, APP_QR)` | Đúng một luồng thành công; ba luồng còn lại `ACTIVE_CARD_ALREADY_EXISTS`. Trong bảng đúng một thẻ `ACTIVE` của ví A | Đạt |
| T18 | 1.7, D2, D5 | function | (a) Không đăng nhập gọi bốn endpoint. (b) Hành khách chưa có tài khoản đi lại gọi `mine`. (c) `GET /fare-media/{id không có}/qr`. (d) `GET …/qr` của một thẻ `NFC_CARD` của chính mình. (e) `POST /fare-media/app-qr` cho ví của người khác | (a) 401 cả bốn. (b) 200, danh sách rỗng. (c) 404 `FARE_MEDIUM_NOT_FOUND`. (d) 404 `FARE_MEDIUM_NOT_FOUND` (thông điệp "Thẻ này không có mã QR"). (e) 403 `UNAUTHORIZED`, không dòng mới | Đạt |
| T19 | 1.8, 1.6 | function | Sau các lời từ chối của T12 đến T14, đọc `tblSystemLog` | Có dòng `WARN` cho các lần từ chối; **không** dòng nào chứa chuỗi `UP1.`, UID hay chữ ký; có dòng `INFO` cho lần kích hoạt và lần khóa | Đạt |
| T20 | 1.6, Q6 | function | Đọc `server/src/main` và cấu hình | Khóa ký, khóa công khai và pepper chỉ đến từ `unipass.fare-medium.*` (biến `FARE_MEDIUM_*`), không có giá trị mặc định trong `application.properties` hay `@Value`; không có `Math.random`/`new Random`; không có `/api/v1` trong controller; không có thư viện mới trong `pom.xml` (kiểm bằng review/grep, không bằng test động) | Đạt (grep: ba khóa và pepper chỉ ở `application.properties` dạng `${FARE_MEDIUM_*}` không mặc định; không `Math.random`/`new Random`; không `/api/v1` trong controller; `pom.xml` không đổi; không dòng log nào in qrCode, uid hay khóa) |

## Unit behaviors

Hàng U1 và U2 nằm trong `QrCodeFormatTest`, U3 và U4 trong `QrFreshnessTest`, U5 và U6 (khóa ký, khóa công khai) trong `QrCodeSignerTest`, U7 và U8 trong `TokenHasherTest` (U6 cho pepper ngắn cũng nằm ở đây). Tất cả hàm thuần, không Spring, không DB.

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | 1.4, Q7 | Id thẻ, giây epoch và chữ ký | Dựng chuỗi QR rồi tách lại | Dạng `UP1.<id>.<epoch>.<chữ ký>`; tách ra đúng ba phần ban đầu; tải trọng cần ký là `UP1|<id>|<epoch>` | Q6, Q7 (05 §4.3: mã chứa id, thời điểm, chữ ký) | Ký trên chuỗi khác với chuỗi kiểm; mất một trường khi tách |
| U2 | 1.5 | `abc`, rỗng, 3 phần, 5 phần, id không phải UUID, epoch không phải số, tiền tố `UP2` | Tách | Mỗi trường hợp báo `QR_CODE_INVALID`, không ném lỗi khác | Q7, Q9 | Lỗi `NumberFormatException` hoặc `IllegalArgumentException` lọt ra thành 500 |
| U3 | 1.4, ticket "Xong khi", Q8 | `issuedAt` và giờ kiểm tra cách nhau −1, 0, 29, 30, 31 giây | Kiểm độ tươi | −1: `QR_CODE_EXPIRED`; 0 và 29: đạt; 30 và 31: `QR_CODE_EXPIRED` | Q8: `0 ≤ tuổi < 30`, đúng 30 giây là hết hạn | Dùng `<=` thay `<` (QR sống 31 giây); nhận QR từ tương lai |
| U4 | Q8 | Cùng `issuedAt`, giờ kiểm tra khác ngày | Kiểm độ tươi | Tuổi tính bằng giây epoch, nên qua nửa đêm hay đổi múi giờ không đổi kết quả | Q8 | Dùng ngày hoặc múi giờ thay vì giây epoch |
| U5 | 1.4, Q6 | Cặp khóa A, tải trọng bất kỳ | Ký bằng khóa riêng A, xác minh bằng khóa công khai A; rồi xác minh với khóa công khai B, với tải trọng đổi 1 ký tự, với chữ ký đổi 1 ký tự | Chỉ lần đầu đạt; ba lần còn lại sai | Q6 (Ed25519) | Xác minh luôn đúng; xác minh bằng khóa khác |
| U6 | 1.6, Q6 | Khóa trống, khóa không phải Base64, pepper ngắn dưới 32 byte, khóa công khai không khớp khóa riêng | Dựng `QrCodeSigner` / `TokenHasher` | Mỗi trường hợp ném `IllegalStateException` (ứng dụng không khởi động) | `unipass-backend`: thiếu bí mật thì dừng khởi động; Q6 | Chạy tiếp với khóa rỗng, QR ký bằng khóa yếu |
| U7 | 1.6, 05 §4.3 | Pepper P, UID `04A1B2C3` | Băm hai lần; băm UID khác; băm với pepper khác | Hai lần đầu bằng nhau; UID khác và pepper khác cho kết quả khác; độ dài 32 byte (HMAC-SHA256) | 05 §4.3: `TokenHash` là HMAC | Băm không có pepper (SHA-256 thường); kết quả ngẫu nhiên mỗi lần |
| U8 | 1.6 | `TokenHash` của UID | Đọc `TokenHash` | Không chứa các byte của UID gốc | 05 §4.3 | Lưu UID dạng thô vào cột băm |

## Unit-test run

| Lệnh | Ngày | Kết quả |
|---|---|---|
| `scripts/unipass.sh test FareMediumScenarioTest,FareMediumHttpScenarioTest,QrCodeFormatTest,QrFreshnessTest,QrCodeSignerTest,TokenHasherTest` | 28/10/2026 | 54 test, 0 lỗi, 0 bỏ qua: `BUILD SUCCESS` (17 + 2 + 14 + 8 + 7 + 6) |
| `scripts/unipass.sh test` (cả bộ) | 28/10/2026 | 344 test, 0 lỗi, 0 bỏ qua: `BUILD SUCCESS` |
| `scripts/unipass.sh docs` | 28/10/2026 | `export=ok`, `check=ok`; `docs/api/thu.md` và `docs/api/openapi.json` thêm bốn endpoint `fare-media` |

Kiểm `scripts/init-env.mjs` (F12) trong thư mục tạm: lần đầu sinh `FARE_MEDIUM_QR_SIGNING_KEY` và `FARE_MEDIUM_TOKEN_PEPPER` (ngẫu nhiên) cùng khóa công khai và nhãn khóa; lần hai không sinh gì (giữ nguyên giá trị). Khóa Ed25519 sinh bằng Node dùng được trong JDK (đã kiểm riêng).

Ghi chú chạy: bốn biến `FARE_MEDIUM_*` được đặt tạm trong tiến trình bằng khóa sinh ngẫu nhiên lúc chạy (không ghi vào file nào, không in); `.env` của người dùng không được đọc hay sửa. Người dùng cần chạy `node scripts/init-env.mjs` một lần để có bốn biến thật trong `.env`.

## Fix log

Không có vòng sửa: lần chạy đầu của 54 test mới đạt hết.
