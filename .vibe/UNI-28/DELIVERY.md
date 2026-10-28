# Delivery: UNI-28

## What landed

FareMedium: một thẻ đang dùng và QR 30 giây (module Thu, Tuấn Anh). Spec: `.vibe/UNI-28/SPECS.md` (Q1 đến Q9 có Answer; Q1 "A2" không tìm thấy trong repo, được coi là bao phủ bởi Q4, Q6, Q7). Kết quả: 344/344 test đạt, 54 test của UNI-28.

- **Một thẻ đang dùng (UP-WAL-02).** Một tài khoản có tối đa một `APP_QR` hoặc `NFC_CARD` ở `ACTIVE`. Kích hoạt thẻ thứ hai bị từ chối `ACTIVE_CARD_ALREADY_EXISTS` (409). Hai yêu cầu đồng thời: chỉ mục duy nhất của V07 phân xử, lỗi đổi sang 409.
- **Đổi loại thẻ (UP-WAL-03).** `switchCard` khóa thẻ cũ (`BLOCKED`, kèm lý do) rồi kích hoạt thẻ mới trong một transaction; thẻ mới lỗi thì thẻ cũ vẫn `ACTIVE`. `blockMedium` đặt `BLOCKED` hoặc `LOST`, lý do bắt buộc. Thẻ đã khóa không kích hoạt lại.
- **CCCD không tính (UP-WAL-04).** `CCCD_CHIP` ở `ACTIVE` không chiếm chỗ của thẻ.
- **QR 30 giây.** `UP1.<id thẻ>.<giây epoch>.<chữ ký Ed25519>`; dùng được khi tuổi từ 0 đến 29 giây; từ 30 giây hoặc ở tương lai là `QR_CODE_EXPIRED` (422). Chữ ký được kiểm trước tuổi; sai định dạng hay sai chữ ký là `QR_CODE_INVALID` (400). QR cũ không bị thu hồi.
- **Tra từ QR ra tài khoản và thẻ.** `FareMediumService.findByQr` trả `{fareMediumId, transitAccountId, mediumType}` cho Bảo (hàm Java, không HTTP). Tra bằng `FareMediumId` trong QR (Q7 a); `TokenHash` là HMAC-SHA256 có pepper, dùng cho UID thẻ NFC và CCCD.
- **API hành khách** (đăng nhập, chỉ chủ tài khoản, không quyền mới): `GET /api/v1/fare-media/mine`, `POST /api/v1/fare-media/app-qr`, `POST /api/v1/fare-media/{id}/block`, `GET /api/v1/fare-media/{id}/qr`. Thẻ NFC và CCCD chỉ có hàm Java.
- Chữ ký Ed25519 và HMAC dùng JDK; không thư viện mới, không migration. UID thẻ không lưu dạng thô, không vào nhật ký.

Quyết định thiết kế chờ nhóm biết (PLAN §3): D1 thêm biến `FARE_MEDIUM_QR_PUBLIC_KEY` (JDK không suy được khóa công khai từ khóa riêng); D2 `mine` trả danh sách rỗng khi chưa có ví; D3 QR của thẻ không phải `APP_QR` là 404 kèm thông điệp riêng; D4 hàm Java không phiên ghi người tạo là `SYSTEM`; D5 thứ tự lỗi 401, 404, 403, 422; D6 chữ ký kiểm trước tuổi; D7 hai service tách nhau; D8 lý do khóa tối đa 200 ký tự; D9 `TokenLast4` của `APP_QR` là 4 ký tự cuối id thẻ; D10 `KeyRef` ghi nhãn khóa cho `APP_QR`; D11 người dùng chạy `init-env`.

Việc cần báo Bảo: hàm `findByQr` và `qrPublicKey` là giao diện `FareMedium`; thiết bị cổng cần khóa công khai (xem mục Config); QR không có số dùng một lần, nên cổng nên nhớ QR đã quẹt trong 30 giây; quyền kiểm CCCD theo tuổi và đối tượng là của Bảo.

Chưa làm (đề xuất, SPECS §6): G1 chống dùng lại QR trong 30 giây; G2 endpoint công khai trả khóa công khai; G3 API cho nhân viên cấp thẻ NFC cùng quyền mới (task hồ sơ thẻ cứng); G4 xoay khóa ký mà không làm hỏng QR đang dùng; G5 giới hạn tần suất cấp QR.

## Files to add

Danh sách đầy đủ ở mục "Files staged".

## Files staged

Mã server (`server/src/main/java/vn/unipass/`):
- `config/{AppConfig,OpenApiConfig}.java`, `constant/ResponseMessage.java`, `exception/ErrorCode.java`, `repository/TransitAccountRepository.java` (sửa); `resources/application.properties` (thêm bốn dòng `unipass.fare-medium.*`)
- `config/FareMediumProperties.java`, `controller/FareMediumController.java`, `entity/FareMedium.java`, `enums/{MediumType,FareMediumStatus}.java`, `repository/FareMediumRepository.java` (mới)
- `security/{QrCodeSigner,TokenHasher}.java`, `service/calculator/{QrCodeFormat,QrFreshness}.java` (mới)
- `service/{FareMediumService,PassengerFareMediumService}.java`, `service/impl/{FareMediumServiceImpl,PassengerFareMediumServiceImpl}.java` (mới)
- `dto/request/wallet/{ActivateAppQrRequest,BlockFareMediumRequest}.java`, `dto/response/wallet/{FareMediumResponse,QrCodeResponse,FareMediumLookup}.java` (mới)

Test (`server/src/test/java/vn/unipass/`): `wallet/{FareMediumScenarioTest,FareMediumHttpScenarioTest,TestQrKeys}.java` (mới), `wallet/WalletScenarioSupport.java` (sửa), `service/calculator/{QrCodeFormatTest,QrFreshnessTest}.java`, `security/{QrCodeSignerTest,TokenHasherTest}.java` (mới).

Cấu hình: `docker-compose.yml` (bốn biến cho container `server`), `scripts/init-env.mjs` (bốn khóa mới, tự sinh cặp khóa Ed25519 và pepper).

Tài liệu: `docs/api/thu.md`, `docs/api/openapi.json` (bốn endpoint `fare-media`); `docs/overview/00-muc-luc.md` và ba trang `uni-28-the-va-qr.md` (chương 1, 2, 3).

Nhật ký task: cả thư mục `.vibe/UNI-28/`.

Không stage: `.mcp.json`, `.cursor/agent-gate.json`. `.env` và `.env.example` không được đụng.

## Commit message

`UNI-28: one active card per account and a signed 30-second QR for the virtual card`

## Human does this

1. **Trước khi chạy hay test:** chạy `node scripts/init-env.mjs` một lần để có bốn biến `FARE_MEDIUM_*` trong `.env` (thiếu biến thì ứng dụng không khởi động). Script giữ nguyên mọi giá trị đã có, không in giá trị, và thêm tên khóa (giá trị trống) vào `.env.example`; file `.env.example` thay đổi đó đưa vào commit.
2. Xem lại các file đã stage (`git diff --cached --stat`).
3. Commit với message ở trên.
4. Báo Bảo các việc ở mục "What landed".
5. Máy khác hoặc môi trường khác dùng `.env` riêng cũng phải chạy `init-env`; không dùng chung khóa ký giữa các môi trường.

## Run

- Test: `scripts/unipass.sh test` (cả bộ) hoặc `scripts/unipass.sh test FareMediumScenarioTest,FareMediumHttpScenarioTest,QrCodeFormatTest,QrFreshnessTest,QrCodeSignerTest,TokenHasherTest`.
- API docs: `scripts/unipass.sh docs` (kết thúc bằng `check=ok`).
- Không có migration mới.

## Config

Biến môi trường mới (tên, không có giá trị): `FARE_MEDIUM_QR_SIGNING_KEY` (khóa riêng Ed25519, PKCS#8 Base64), `FARE_MEDIUM_QR_PUBLIC_KEY` (khóa công khai X.509 Base64, đưa cho thiết bị cổng kiểm chữ ký), `FARE_MEDIUM_TOKEN_PEPPER` (bí mật ít nhất 32 ký tự), `FARE_MEDIUM_QR_KEY_REF` (nhãn phiên bản khóa, mặc định do `init-env` đặt `v1`). Không có giá trị mặc định trong `application.properties`. Docker Compose đã truyền cả bốn vào container.

## Tests that passed

`scripts/unipass.sh test` ngày 28/10/2026: **344 test, 0 lỗi, 0 bỏ qua, BUILD SUCCESS**. 54 test của UNI-28: `FareMediumScenarioTest` 17, `FareMediumHttpScenarioTest` 2, `QrCodeFormatTest` 14, `QrFreshnessTest` 8, `QrCodeSignerTest` 7, `TokenHasherTest` 6. Lần chạy đầu của 54 test mới đạt hết. Bốn biến `FARE_MEDIUM_*` khi chạy test được đặt tạm trong tiến trình bằng khóa sinh ngẫu nhiên, không ghi vào file nào. `scripts/unipass.sh docs`: `export=ok`, `check=ok`. `init-env.mjs` kiểm trong thư mục tạm: lần đầu sinh khóa, lần hai không đổi gì. Chi tiết: `.vibe/UNI-28/TEST.md`.

## Thay đổi thiết kế cần báo team

Không có bảng hay cột nào bị bỏ, đổi tên hay chuyển. Task chỉ thêm entity `FareMedium` cho `tblFareMedium` (bảng của Tuấn Anh), thêm một hàm đọc vào `TransitAccountRepository`, và thêm bốn khóa cấu hình (`FARE_MEDIUM_*`). `tblMediumBindingHistory` không làm vì srs-05 §3.1 đánh dấu "Giấy" (designed, not built).
