# Plan: UNI-28 — FareMedium: một thẻ đang dùng và QR 30 giây

Status: `APPROVED` (auto-advance từ approve 1, 28/10/2026)
Spec: `.vibe/UNI-28/SPECS.md` (APPROVED 28/10/2026)
Framework: Spring Boot 3.4, Java 21, PostgreSQL 16 (`unipass-spring-boot`, `unipass-backend`). Không migration (V07 đã có bảng và hai chỉ mục), không thư viện mới: chữ ký Ed25519 và HMAC dùng JDK (`java.security`, `javax.crypto`).
Số cố định (8.595, 18.625, hold/release, 216.585 + 83.415): task này **không** chạm giá, cước hay phân bổ, nên không có ca cố định nào. Con số duy nhất là 30 giây của QR, nguồn 05 §4.3, ticket "QR hết 30 giây thì không dùng được nữa" và Q8.

## 1. Files

| # | File (dưới `server/src/main/java/vn/unipass/`) | Làm gì | Spec |
|---|---|---|---|
| F1 | `enums/MediumType.java`, `enums/FareMediumStatus.java` (mới) | Sáu loại thẻ và bốn trạng thái đúng CHECK của V07 | 1.1, Q4 |
| F2 | `entity/FareMedium.java` (mới) | Entity `tblFareMedium` (kế thừa `BaseEntity`, id gán từ mã, không `@GeneratedValue`, vì `TokenHash` của `APP_QR` tính từ id) | 1.1 đến 1.6, Q4 |
| F3 | `repository/TransitAccountRepository.java` (sửa: thêm `findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc`, tài khoản đang mở của hành khách), `repository/FareMediumRepository.java` (mới) | `findByTransitAccountIdOrderByIssuedAtDesc`, `findActiveCard(account)` (`ACTIVE` và `APP_QR` hoặc `NFC_CARD`), `findByMediumTypeAndTokenHash` | 1.1, Q4, Q5 |
| F4 | `config/FareMediumProperties.java` (mới), `config/AppConfig.java` (sửa một dòng), `resources/application.properties` (sửa, bốn dòng) | Cấu hình `unipass.fare-medium.*` đọc từ `.env`, không giá trị mặc định: `${FARE_MEDIUM_QR_SIGNING_KEY}`, `${FARE_MEDIUM_QR_PUBLIC_KEY}`, `${FARE_MEDIUM_TOKEN_PEPPER}`, `${FARE_MEDIUM_QR_KEY_REF}` | 1.6, Q6 |
| F5 | `security/QrCodeSigner.java`, `security/TokenHasher.java` (mới) | `QrCodeSigner`: ký và xác minh Ed25519, trả khóa công khai; thiếu hoặc sai khóa thì ứng dụng không khởi động. `TokenHasher`: HMAC-SHA256 với pepper (≥ 32 byte) | 1.4, 1.6, Q6 |
| F6 | `service/calculator/QrCodeFormat.java`, `service/calculator/QrFreshness.java` (mới) | Hàm thuần: dựng và tách chuỗi `UP1.<FareMediumId>.<giây epoch>.<chữ ký>`; quy tắc tuổi QR (`0 ≤ tuổi < 30` giây, ngoài đó `QR_CODE_EXPIRED`) | 1.4, 1.5, Q7, Q8 |
| F7 | `service/FareMediumService.java`, `service/impl/FareMediumServiceImpl.java` (mới) | Giao diện `FareMedium` cho Bảo và các nơi gọi hệ thống: `activateCard`, `blockMedium`, `switchCard`, `issueQr`, `findByQr`, `qrPublicKey`. Không kiểm người đăng nhập | 1.1 đến 1.8, Q2, Q4 đến Q9 |
| F8 | `service/PassengerFareMediumService.java`, `service/impl/PassengerFareMediumServiceImpl.java` (mới) | Hàm cho hành khách: `listMine`, `activateAppQr`, `block`, `currentQr`; kiểm chủ tài khoản bằng `AccountOwnership`, rồi gọi `FareMediumService` | 1.7, Q2, Q3 |
| F9 | `dto/request/wallet/ActivateAppQrRequest.java`, `BlockFareMediumRequest.java` (mới); `dto/response/wallet/FareMediumResponse.java`, `QrCodeResponse.java`, `FareMediumLookup.java` (mới) | `ActivateAppQrRequest(transitAccountId)`; `BlockFareMediumRequest(lost, reason)` (`@Size(max=200)`); `FareMediumResponse` (id, tài khoản, loại, trạng thái, 4 ký tự cuối, giờ cấp, giờ khóa); `QrCodeResponse(fareMediumId, qrCode, issuedAt, expiresAt)`; `FareMediumLookup(fareMediumId, transitAccountId, mediumType)` | Q2 |
| F10 | `controller/FareMediumController.java` (mới), `config/OpenApiConfig.java` (sửa: nhóm `1-thu` thêm `/fare-media/**` và tag `FareMedium`), `constant/ResponseMessage.java` (sửa: bốn thông điệp) | Bốn endpoint của hành khách (mục 5) | Q2, Q3 |
| F11 | `exception/ErrorCode.java` (sửa) | Thêm sáu mã: `FARE_MEDIUM_NOT_FOUND` 404, `FARE_MEDIUM_NOT_ACTIVE` 422, `QR_CODE_INVALID` 400, `QR_CODE_EXPIRED` 422, `FARE_MEDIUM_ALREADY_BOUND` 409, `BLOCK_REASON_REQUIRED` 400 | Q9 |
| F12 | `docker-compose.yml` (sửa: bốn dòng `environment` của `server`), `scripts/init-env.mjs` (sửa: bốn khóa mới, kiểu sinh `ed25519`) | Đưa bốn biến vào container; `node scripts/init-env.mjs` tự sinh cặp khóa Ed25519 và pepper ngẫu nhiên vào `.env` của người chạy, không in giá trị, và thêm tên khóa (giá trị trống) vào `.env.example` | Q6 |
| F13 | `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/tuan-anh/uni-28-the-va-qr.md` (mới, 3 file) và `docs/overview/00-muc-luc.md` | Trang overview, viết sau khi test đạt (bước 4) | `unipass-overview-docs` |
| F14 | `docs/api/thu.md`, `docs/api/openapi.json` (sinh lại) | Bước 4: `scripts/unipass.sh docs` | `unipass-api-docs` |

Không đụng: migration, `WalletService`, `RideWalletService`, `LedgerService`, `AccountOwnership`, `SecurityConfig` (mặc định đã bắt đăng nhập), `.env` và `.env.example` (do người dùng chạy `init-env`).

## 2. Thiết kế

**Chuỗi QR** (Q6, Q7): `UP1.<FareMediumId>.<issuedAt giây epoch>.<chữ ký Base64Url>`; chữ ký Ed25519 ký trên `UP1|<FareMediumId>|<issuedAt>`. QR không chứa bí mật (id không phải bí mật, chữ ký bảo vệ). `TokenHash` của `APP_QR` = `HMAC-SHA256(pepper, byte của FareMediumId)`; của `NFC_CARD` và `CCCD_CHIP` = `HMAC-SHA256(pepper, UID)`. UID gốc không lưu, không log.

**`activateCard(account, type, cardUid)`** (`@Transactional`; loại chỉ `APP_QR`, `NFC_CARD`, `CCCD_CHIP`; `NFC_CARD`, `CCCD_CHIP` cần `cardUid`, thiếu thì `IllegalArgumentException`):
1. Tài khoản không có → `WALLET_NOT_FOUND`; không `ACTIVE` → `WALLET_NOT_ACTIVE`.
2. `APP_QR` hoặc `NFC_CARD`: đã có thẻ `ACTIVE` của hai loại này → `ACTIVE_CARD_ALREADY_EXISTS` (409).
3. `NFC_CARD`, `CCCD_CHIP`: cặp (loại, `TokenHash`) đã có, ở trạng thái nào cũng vậy → `FARE_MEDIUM_ALREADY_BOUND` (409).
4. Thêm dòng: `Status = ACTIVE`, `IssuedAt` = giờ ghi, `ExpiresAt` trống, `KeyRef` = mã khóa cho `APP_QR`, `CreatedBy` = người đăng nhập hoặc tài khoản `SYSTEM`. `saveAndFlush` trong `try`: vi phạm chỉ mục duy nhất (hai yêu cầu đồng thời) → `ACTIVE_CARD_ALREADY_EXISTS`. Ghi `tblSystemLog` INFO (không UID).

**`blockMedium(id, status, reason)`**: `status` chỉ `BLOCKED` hoặc `LOST`; `reason` trống → `BLOCK_REASON_REQUIRED` (400); thẻ không có → `FARE_MEDIUM_NOT_FOUND`; thẻ không `ACTIVE` → `FARE_MEDIUM_NOT_ACTIVE`; ghi `Status`, `BlockedAt`, `BlockReason`. Thẻ đã khóa không kích hoạt lại (Q5 c).

**`switchCard(account, newType, uid, reason)`**: một transaction; thẻ đang dùng (nếu có) bị khóa `BLOCKED` kèm lý do và **flush ngay** (Hibernate chạy INSERT trước UPDATE khi flush chung, nên phải flush riêng để chỉ mục duy nhất không nổ), rồi gọi bước kích hoạt. Lỗi ở bước sau thì rollback, thẻ cũ vẫn `ACTIVE`. Loại mới chỉ `APP_QR` hoặc `NFC_CARD`.

**`issueQr(id)`**: thẻ phải là `APP_QR` (loại khác: `FARE_MEDIUM_NOT_FOUND` kèm thông điệp "Thẻ này không có mã QR"), `ACTIVE` và chưa quá `ExpiresAt` (không thì `FARE_MEDIUM_NOT_ACTIVE`). `issuedAt` = giây hiện tại của `Clock`; trả `{qrCode, issuedAt, expiresAt = issuedAt + 30 giây}`. Không lưu trạng thái QR: QR cũ không thu hồi, mỗi cái dùng được tới hết 30 giây (Q8).

**`findByQr(qr)`**: tách sai định dạng → `QR_CODE_INVALID`; kiểm chữ ký **trước** tuổi (D6) → sai thì `QR_CODE_INVALID`; `QrFreshness`: tuổi < 0 hoặc ≥ 30 giây → `QR_CODE_EXPIRED`; thẻ không có → `FARE_MEDIUM_NOT_FOUND`; không phải `APP_QR` → `QR_CODE_INVALID`; không `ACTIVE`, chưa gắn tài khoản hoặc quá `ExpiresAt` → `FARE_MEDIUM_NOT_ACTIVE`. Trả `{fareMediumId, transitAccountId, mediumType}`. Mọi lần từ chối ghi `tblSystemLog` WARN, **không** ghi chuỗi QR.

**`PassengerFareMediumService`**: lấy `userId` từ `CurrentUserService`. `listMine`: tài khoản đi lại của hành khách (nếu chưa có thì danh sách rỗng) và các thẻ của nó. `activateAppQr(account)`, `block(id, ...)`, `currentQr(id)`: thẻ không có → 404, không phải chủ → 403 (`UNAUTHORIZED`), thứ tự 404 rồi 403 như UNI-26 D1, rồi gọi `FareMediumService`. Không thêm quyền.

## 3. Quyết định thiết kế đã chọn (không phải số tiền; bạn bác ở `approve 4` nếu không đồng ý)

| # | Quyết định | Lý do |
|---|---|---|
| D1 | Thêm biến thứ tư `FARE_MEDIUM_QR_PUBLIC_KEY` (khóa công khai Ed25519, X.509 Base64) ngoài ba biến Q6 đã duyệt | JDK không tính được khóa công khai từ khóa riêng Ed25519 nếu không thêm thư viện; xác minh QR và công bố khóa công khai cho thiết bị cần nó. `init-env` sinh cả hai |
| D2 | `GET /fare-media/mine` trả danh sách rỗng khi người đăng nhập chưa có tài khoản đi lại (hoặc là nhân viên) | Chưa có thẻ để hiện; tránh 404 trên màn hình "Thẻ của tôi" |
| D3 | QR của thẻ không phải `APP_QR` báo `FARE_MEDIUM_NOT_FOUND` kèm thông điệp riêng | Q9 không có mã riêng; không thêm mã thứ bảy |
| D4 | `CreatedBy` / `UpdatedBy` là người đăng nhập, hoặc `SYSTEM` khi hàm Java được hệ thống gọi không có phiên | Cột bắt buộc có người tạo |
| D5 | Thứ tự lỗi ở API hành khách: 401, 404 (thẻ), 403 (không phải chủ), 422 | Như UNI-26 D1; cái giá: người lạ biết một id thẻ có tồn tại |
| D6 | Kiểm chữ ký trước khi kiểm tuổi | Không để người gửi QR giả biết nó "hết hạn" thay vì "sai" |
| D7 | Hai service: `FareMediumService` (hệ thống) và `PassengerFareMediumService` (hành khách) | Như `RideWalletService` / `WalletService` ở UNI-27 |
| D8 | Lý do khóa tối đa 200 ký tự (độ dài cột `BlockReason`): API trả 400, hàm Java ném `IllegalArgumentException` | V07 |
| D9 | `TokenLast4` của `APP_QR` là 4 ký tự cuối của `FareMediumId`; của `NFC_CARD` và `CCCD_CHIP` là 4 ký tự cuối của UID | Cột "Hiển thị" (05 §4.3); không lộ UID đầy đủ |
| D10 | `KeyRef` = giá trị `FARE_MEDIUM_QR_KEY_REF` cho `APP_QR`, trống cho loại khác | 05 §4.3: tham chiếu khóa ký QR |
| D11 | Người dùng chạy `node scripts/init-env.mjs` để có bốn biến trong `.env` và tên khóa trong `.env.example` | Agent không đọc hay sửa `.env*`; script không in giá trị |

## 4. Test

| Việc | Giá trị |
|---|---|
| Khóa test | `server/src/test/java/vn/unipass/wallet/TestQrKeys.java` (mới): sinh cặp Ed25519 và pepper bằng JDK; `WalletScenarioSupport` (sửa) đặt chúng vào `unipass.fare-medium.*` để cả lớp test ví dùng một context và biết khóa công khai, và có cặp khóa thứ hai để làm QR giả |
| Scenario | `server/src/test/java/vn/unipass/wallet/FareMediumScenarioTest.java` (mới): gọi `FareMediumService` trực tiếp, ca T1 đến T15, T17, T19 (T20 là review tĩnh) |
| Scenario HTTP | `server/src/test/java/vn/unipass/wallet/FareMediumHttpScenarioTest.java` (mới): đăng nhập hành khách, ca T16, T18 |
| Unit | `service/calculator/QrCodeFormatTest.java`, `QrFreshnessTest.java`, `security/QrCodeSignerTest.java`, `security/TokenHasherTest.java` (mới, không Spring), hàng U1 đến U8 |
| Điều kiện chạy | `.env` và Postgres local, **kèm bốn biến `FARE_MEDIUM_*`** (chạy `node scripts/init-env.mjs` một lần). Người dùng (hoặc UniBot, bằng khóa tạm chỉ đặt trong tiến trình) chạy `scripts/unipass.sh test FareMediumScenarioTest,FareMediumHttpScenarioTest,QrCodeFormatTest,QrFreshnessTest,QrCodeSignerTest,TokenHasherTest`, rồi `scripts/unipass.sh test` (cả bộ) |

## 5. API docs (`unipass-api-docs`)

| Endpoint | Tag | Công khai | Lỗi nghiệp vụ trong `@ApiResponses` |
|---|---|---|---|
| `GET /api/v1/fare-media/mine` | `FareMedium` | Không (đăng nhập) | 200 |
| `POST /api/v1/fare-media/app-qr` | `FareMedium` | Không | 200, 403 `UNAUTHORIZED`, 404 `WALLET_NOT_FOUND`, 409 `ACTIVE_CARD_ALREADY_EXISTS`, 422 `WALLET_NOT_ACTIVE` |
| `POST /api/v1/fare-media/{fareMediumId}/block` | `FareMedium` | Không | 200, 400 `BLOCK_REASON_REQUIRED`, 403, 404 `FARE_MEDIUM_NOT_FOUND`, 422 `FARE_MEDIUM_NOT_ACTIVE` |
| `GET /api/v1/fare-media/{fareMediumId}/qr` | `FareMedium` | Không | 200, 403, 404 `FARE_MEDIUM_NOT_FOUND`, 422 `FARE_MEDIUM_NOT_ACTIVE` |

Nhóm `Thu` trong `OpenApiConfig` thêm `/fare-media/**`; thêm tag `FareMedium`. DTO có `@Schema`. Tiếng Anh. Liệt kê cả phản hồi 200 (bài học UNI-24). File sinh: `docs/api/thu.md`, `docs/api/openapi.json`.

## 6. Overview (sau khi test đạt)

| File | Nội dung |
|---|---|
| chương 1 | Căn cứ: một thẻ đang dùng theo TRAMOC, vì sao QR đổi mỗi 30 giây, CCCD không tính |
| chương 2 | Thiết kế: vòng đời thẻ, định dạng và chữ ký QR, tuổi QR, hai service, quyền, quyết định D1 đến D11 |
| chương 3 | Cài đặt và kiểm thử: bảng kết quả `TEST.md`, lệnh chạy, API (`docs/api/thu.md`), cách sinh khóa |
