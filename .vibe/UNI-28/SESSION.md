# Session

- Jira: UNI-28
- Title: T6. FareMedium: một thẻ đang dùng và QR 30 giây (M–L)
- Session: 2026-10-28
- Status: done
- Updated: 2026-10-28

## Task

Người dùng giao ngày 28/10/2026 (UniBot), nhánh `feat/UNI-28`. Thuộc module Thu (Tuấn Anh).

Việc: một tài khoản chỉ một `APP_QR` hoặc `NFC_CARD` ở `ACTIVE`. Đổi loại thẻ thì khóa thẻ cũ rồi mới kích hoạt thẻ mới. Giấy tờ căn cước (CCCD) không tính vào giới hạn. Cấp QR đổi mỗi 30 giây. Hàm tra từ QR ra tài khoản và thẻ qua `TokenHash`.

Xong khi: kích hoạt thẻ thứ hai khi thẻ đầu còn `ACTIVE` thì bị từ chối. QR hết 30 giây thì không dùng được nữa.

SRS: UP-WAL-02..04. **Chặn bởi câu hỏi A2 (mục 4)** (ticket). Không tìm thấy "A2" trong repo; hỏi người dùng ở SPECS Q1.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-28 | 1 | opened | Gate `mode: auto`. Phụ thuộc UNI-26 (ví, `AccountOwnership`) đã merge |
| 2026-10-28 | 1 | awaiting approval | SPECS.md viết xong, có 9 câu hỏi (Q1 đến Q9). Q1 là câu "A2" của ticket. Chờ trả lời và `approve 1` |
| 2026-10-28 | 1 | answers | Người dùng trả lời Q2 đến Q9 (đồng ý đề xuất; Q7 chọn a). Q1 (A2): không có trong repo; người dùng chọn coi A2 bao phủ bởi Q4, Q6, Q7. Chờ cụm từ `approve 1` |
| 2026-10-28 | 1 | approved | `approve 1` |
| 2026-10-28 | 2 | auto-advance | covered by approve 1 |
| 2026-10-28 | 2 | plan written | `PLAN.md` (F1 đến F14, D1 đến D11) và `TEST.md` (T1 đến T20, U1 đến U8). Không có câu hỏi mới; D1 thêm biến `FARE_MEDIUM_QR_PUBLIC_KEY` (JDK không suy được khóa công khai từ khóa riêng) |
| 2026-10-28 | 3 | auto-advance | covered by approve 1 |
| 2026-10-28 | 3 | implemented | F1 đến F12 (32 file mới/sửa), review tĩnh xong, `SPECS.md` mục 6 điền. Chưa biên dịch, chưa chạy test. Không có CRITICAL mới ngoài D1 đến D11. Đã kiểm khóa Ed25519 sinh bằng Node dùng được trong JDK (tập lệnh tạm trong scratchpad, đã xóa khóa) |
| 2026-10-28 | 4 | auto-advance | covered by approve 1 |
| 2026-10-28 | 4 | verified | 54 test mới đạt ngay lần chạy đầu; cả bộ 344/344 (bốn biến `FARE_MEDIUM_*` đặt tạm trong tiến trình, không đụng `.env`); `docs/api` `check=ok`. Viết 3 trang overview và mục lục. Chờ `approve 4` |
| 2026-10-28 | 4 | fix | `scripts/init-env.mjs` chưa được sửa (lệnh sửa bị chặn bởi quy tắc `.env`); đã sửa lại và kiểm trong thư mục tạm: sinh khóa lần đầu, giữ nguyên lần hai. Không đổi mã server hay test |
| 2026-10-28 | 4 | approved | `approve 4`; D1 đến D11 xác nhận |
| 2026-10-28 | 5 | opened | Viết `DELIVERY.md`, stage file của task |
| 2026-10-28 | 5 | staged | `DELIVERY.md` viết; file của task đã stage (không gồm `.mcp.json`). Chờ người dùng chạy `init-env`, commit và `approve 5` |
| 2026-10-28 | 5 | done | `approve 5`. Task đóng |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu thẻ | `docs/specs/tuan-anh/srs-05-vi.md` UP-WAL-02, 03, 04, §3.1, §3.2 | Một thẻ `APP_QR` hoặc `NFC_CARD` đang dùng; đổi loại = khóa cũ rồi kích hoạt mới; CCCD không tính; QR đổi mỗi 30 giây. "Lịch sử gắn thẻ" là bảng "Giấy" (không code) |
| Thiết kế thẻ | `docs/database/05-account-wallet.md` §4.3, §4.4 | Cột `tblFareMedium`; chỉ mục duy nhất một thẻ đang dùng; QR chứa `(FareMediumId, thời điểm, chữ ký)`, làm mới mỗi 30 giây, thiết bị xác minh chữ ký offline bằng khóa công khai; `TokenHash` là HMAC của UID/token |
| Phạm vi P0 | `docs/database/00-danh-gia-va-pham-vi.md` | Một tài khoản định danh, tại một thời điểm chỉ một thẻ ảo hoặc vật lý; QR đổi mỗi 30 giây |
| Giao diện module | `docs/specs/architecture/03-giao-dien-module.md` dòng `FareMedium` | Tuấn Anh cung cấp, Bảo dùng: "Từ mã QR đang hiện tìm ra tài khoản và thẻ đang dùng" |
| Màn hình | `docs/specs/tuan-anh/00-module-thu.md` mục 6 | "Thẻ của tôi, QR đổi mỗi 30 giây" cho hành khách trên điện thoại |
| Cơ sở dữ liệu | `V07__wallet.sql` | `tblFareMedium`, `UX_tblFareMedium_Token (MediumType, TokenHash)`, `UX_tblFareMedium_One_Active_Card` |
| Mã hiện có | `ErrorCode`, `AccountOwnership`, `PassengerAccountOwnership`, `LedgerService` | Đã có `ACTIVE_CARD_ALREADY_EXISTS` (409); chưa có entity hay service cho `FareMedium`; chưa có khóa ký QR hay pepper trong cấu hình |
| Câu A2 | `grep` toàn `docs/`, `.vibe/`, `CLAUDE.md` | Không có mục nào tên A2 liên quan tới thẻ (kết quả `A2` duy nhất là chuỗi `IdNumberHash` trong tài liệu 03) |
| Quyền | `V17__iam_seed.sql` | Không có quyền riêng cho thẻ; chỉ có `WALLET:TOPUP`, `TICKET:*`, `RIDE:READ_OWN` |
| Overview của chức năng | `docs/overview/` | Chưa có trang cho thẻ |
| Thư viện / công cụ ngoài | Không cần | Chữ ký và HMAC dùng JDK (`java.security`, `javax.crypto`); không có mục nào chờ duyệt |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| (không có) | | | | |
