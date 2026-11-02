# Tests: UNI-29

Status: `APPROVED` (auto-advance từ approve 1, 29/10/2026); kết quả bước 4: tất cả đạt (T1 đến T12, U1 đến U7), 29/10/2026

Cases below are generated from the spec. Leave Result empty until step 4.

Quy ước chung:
- Ca T chạy toàn ứng dụng trên PostgreSQL thật đã qua Flyway (V01 đến V18), database `unipass_wallet_test` (dùng lại `WalletScenarioSupport`). Mỗi ca dùng ví, người dùng và khóa client riêng (UUID ngẫu nhiên), nên không dọn giữa các ca.
- "Lệnh thanh toán" là `PayCommand` trong thư mục test: gọi `IdempotencyService.execute` với loại `PAYMENT`; `action` tạo một dòng `tblPayment` và một dòng sổ `TICKET_PURCHASE` `DR` bằng số tiền (Q1 a). Kết quả: `paymentId`, `ledgerEntryId`, `balanceVnd`.
- "Ví A" = ví `ACTIVE` mới, nạp sẵn 600.000 đồng. "Vé tháng" = 500.000 đồng (`docs/specs/architecture/02-cong-nghe-va-demo.md` §3). Số tiền là đầu vào, không có công thức nào được tính lại trong test. Đồng hồ là `MutableClock` của test.
- Khóa lưu của người dùng U, loại `PAYMENT`, khóa client `K` là `PAYMENT:<U>:<K>`.

## Generated cases

| Id | Spec section | Kind (function / screen) | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | 1.1, 1.2, 1.3, 1.7, Q6, Q8 | function | Ví A, người dùng U. Lệnh thanh toán 500.000 đồng, khóa client `K1`, một lần | Thành công, `replayed = false`. Đúng một dòng `tblIdempotencyKey` có `IdempotencyKey = PAYMENT:<U>:K1`, `Status = COMPLETED`, `ResponseCode = 200`, `UserAccountId = U`, `RequestHash` dài 64 ký tự hex, `ExpiresAt` = `CreatedAt` + 7 ngày; `ResponseBody` chứa `paymentId` và `ledgerEntryId` của kết quả. Một dòng sổ `TICKET_PURCHASE` `DR` 500.000, số dư 100.000 | Đạt |
| T2 | 1.2, 1.5, UP-SALE-05, ticket "Xong khi" | function | Như T1, rồi gọi lệnh thanh toán lần hai: cùng người dùng, cùng 500.000 đồng, cùng khóa `K1` | Lần hai: thành công, `replayed = true`, `paymentId`, `ledgerEntryId` và `balanceVnd` **bằng** lần một, `ResponseCode` bằng lần một. Vẫn đúng một dòng sổ `DR` và một dòng `tblPayment` của ví A; số dư vẫn 100.000. Vẫn một dòng khóa | Đạt |
| T3 | 1.4, Q3 | function | Như T1, rồi cùng khóa `K1` nhưng số tiền 400.000 đồng | `IDEMPOTENCY_CONFLICT` (409). Không thêm dòng sổ hay dòng thanh toán; số dư vẫn 100.000; dòng khóa của `K1` vẫn là lần đầu (`COMPLETED`, cùng `RequestHash`). Sau đó gọi lại đúng 500.000 vẫn nhận bản lặp của T1 | Đạt |
| T4 | 1.8, Q4 b, Q5 | function | Ví B nạp 300.000 đồng. Lệnh thanh toán 500.000 đồng, khóa `K2`: bị từ chối vì thiếu số dư. Nạp thêm 300.000 đồng. Gọi lại cùng khóa `K2`, cùng 500.000 đồng. Rồi gọi lần ba | Lần một: `INSUFFICIENT_BALANCE` (422); không còn dòng khóa `PAYMENT:<U>:K2`, không dòng `tblPayment`, không dòng sổ `DR` của ví B, số dư 300.000. Lần hai: thành công, `replayed = false`, một dòng sổ `DR` 500.000, số dư 100.000. Lần ba: `replayed = true`, không thêm dòng, số dư 100.000 | Đạt |
| T5 | 1.3, 1.5, Q3, Q5 | function | Ví A (600.000 đồng). Bốn luồng cùng lúc gọi lệnh thanh toán 500.000 đồng, cùng người dùng, cùng khóa `K3`. Sau khi cả bốn xong, gọi thêm một lần | Mỗi luồng hoặc thành công hoặc nhận `IDEMPOTENCY_CONFLICT`; ít nhất một thành công; mọi luồng thành công trả cùng `paymentId`. Đúng một dòng sổ `DR` 500.000 và một dòng `tblPayment`; số dư 100.000. Lần gọi thêm: `replayed = true`, cùng `paymentId` | Đạt |
| T6 | 1.6, Q2, Q9 | function | Hai người dùng U và V, mỗi người một ví nạp 600.000 đồng. Cả hai gọi lệnh thanh toán 500.000 đồng với **cùng** khóa client `K4` | Cả hai thành công, `replayed = false`, `paymentId` khác nhau; mỗi ví một dòng sổ `DR` 500.000 và số dư 100.000. Hai dòng khóa riêng: `PAYMENT:<U>:K4` và `PAYMENT:<V>:K4`. V không nhận phản hồi đã lưu của U | Đạt |
| T7 | 1.1, 1.6, Q2 | function | Một người dùng gọi `execute` với loại `TICKET_ORDER` rồi loại `PAYMENT`, cùng khóa client `K5` và cùng dấu vân tay, mỗi lần một `action` đếm số lần chạy | Cả hai `action` chạy đúng một lần mỗi loại, `replayed = false` cả hai. Hai dòng khóa: `TICKET_ORDER:<U>:K5` và `PAYMENT:<U>:K5` | Đạt |
| T8 | 1.7, Q6 | function | Như T1 với khóa `K6` lúc giờ `t`. Rồi đặt đồng hồ ở `t` + 7 ngày − 1 giây và gọi lại cùng khóa, cùng 500.000 đồng. Rồi đặt đồng hồ ở `t` + 7 ngày + 1 giây và gọi lại. (Ví A nạp đủ 1.200.000 đồng) | Ở `t` + 7 ngày − 1 giây: `replayed = true`, một dòng sổ `DR`. Ở `t` + 7 ngày + 1 giây: coi như chưa có khóa: `replayed = false`, `paymentId` mới, **hai** dòng sổ `DR` tổng cộng. Vẫn đúng một dòng khóa cho `K6` (dòng cũ bị thay), `ExpiresAt` mới = giờ lúc đó + 7 ngày | Đạt |
| T9 | 1.3, Q2 (3), Q10 a | function | Gọi `execute` với khóa client: (a) chuỗi rỗng, (b) toàn khoảng trắng, (c) 71 ký tự, (d) đúng 70 ký tự với loại `TICKET_ORDER` và người dùng có UUID 36 ký tự | (a), (b), (c): `IDEMPOTENCY_KEY_INVALID` (400); `action` không chạy; không dòng khóa nào được thêm. (d): thành công, khóa lưu dài đúng 120 ký tự | Đạt |
| T10 | 1.1, Q9 | function | Người gọi là hệ thống (không có người dùng): `execute` loại `PAYMENT`, khóa client `K7`, hai lần cùng dấu vân tay | Lần một `replayed = false`, lần hai `replayed = true`, `action` chạy một lần. Dòng khóa: `IdempotencyKey = PAYMENT:SYSTEM:K7`, `UserAccountId` rỗng | Đạt |
| T11 | 1.3, Q3 | function | `action` của lần đầu đang chạy (chờ trên một cổng do test điều khiển) thì lần gửi thứ hai, cùng khóa và cùng dấu vân tay, đến từ luồng khác | Lần gửi thứ hai nhận `IDEMPOTENCY_CONFLICT` (409) **ngay**, không chờ lần đầu xong (đã trả trước khi cổng mở). Khi cổng mở, lần đầu thành công; gọi lại lần ba nhận bản lặp | Đạt |
| T12 | UP-PLT-02, 1.6, Q1 | function | Review tĩnh: `ls` thư mục migration; `grep` mã nguồn | Không có migration mới (không có file sau `V18`); không có bảng mới nào ngoài `tblIdempotencyKey` đã có ở V12; `tblIdempotencyKey` chỉ được truy cập trong `IdempotencyKeyJdbcRepository`; `src/main` không chứa `PayCommand` hay mã thanh toán thử; không controller nào bị đổi. Result ghi kết quả lệnh | Đạt: `ls db/migration` cuối cùng là V18, không có V19; `tblIdempotencyKey` chỉ được truy cập qua `IdempotencyKeyJdbcRepository` (hai file khác chỉ nhắc tên bảng trong chú thích); `grep PayCommand src/main` không có; không controller nào đổi |

## Unit behaviors

Hàng U1 đến U7 nằm trong `IdempotencyKeysTest` (13 test: U3 tách thành U3a và U3b, U3b và U7 chạy theo bảng giá trị). Ca T9 chạy thành T9a (ba khóa sai) và T9b (khóa 70 ký tự). Tất cả là hàm thuần, không Spring, không cơ sở dữ liệu.

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | 1.6, Q2, Q9 | Loại `PAYMENT`, UUID `00000000-0000-7000-8000-000000000001`, khóa client `abc` | Ghép khóa lưu | `PAYMENT:00000000-0000-7000-8000-000000000001:abc` | Q2, Q9 (ví dụ `TICKET_ORDER:user:client-key` ở 11 §4.3) | Đảo thứ tự các đoạn hoặc thiếu đoạn người dùng |
| U2 | Q9 | Người gọi rỗng, loại `TICKET_ORDER`, khóa `abc` | Ghép khóa lưu | `TICKET_ORDER:SYSTEM:abc` | Q9 | Ghép chuỗi `null` thay vì `SYSTEM` |
| U3 | Q2 (3), Q10 a | Độ dài khóa client 1 và 70; rỗng; toàn khoảng trắng; 71; loại `TICKET_ORDER` với UUID 36 ký tự và khóa 70 | Ghép | 1 và 70 đạt; rỗng, toàn khoảng trắng, 71: `IDEMPOTENCY_KEY_INVALID`; khóa lưu của trường hợp 70 dài đúng 120 | Q2 (3), Q10 a, V12 (`varchar(120)`) | Sai ranh giới 70/71; khóa lưu vượt cột |
| U4 | 1.4, Q7 a | Chuỗi dấu vân tay `abc`; `abc` lần nữa; `abd` | Băm | `abc` → `ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad` (SHA-256 hex, 64 ký tự); lần hai bằng lần một; `abd` khác | Q7 a; vectơ thử chuẩn SHA-256 của "abc" (FIPS 180-2) | Dùng thuật toán hoặc kiểu mã hóa khác; kết quả không ổn định |
| U5 | 1.7, Q6 | `createdAt` = 2026-10-29T00:00:00Z | Tính `expiresAt` | 2026-11-05T00:00:00Z | Q6 (7 ngày) | Dùng 7 giờ, 24 giờ hoặc 30 ngày |
| U6 | 1.7, Q6, D4 | `expiresAt` = 2026-11-05T00:00:00Z; giờ hiện tại 1 giây trước, đúng bằng, 1 giây sau | Hỏi `isExpired` | Trước: không; bằng: không; sau: có | Q6 ("quá `ExpiresAt`"), D4 | Dùng `>=` thay vì `>` |
| U7 | 1.4, Q7 a | Dấu vân tay rỗng hoặc toàn khoảng trắng | Băm | `IllegalArgumentException` (lỗi lập trình, không phải `AppException`) | Q7 a | Hai lệnh khác nhau cùng ra một hash vì dấu vân tay rỗng |

## Unit-test run

| Lệnh | Ngày | Kết quả |
|---|---|---|
| `scripts/unipass.sh test IdempotencyScenarioTest,IdempotencyKeysTest` | 29/10/2026 | 27 test, 0 lỗi, 0 bỏ qua: `BUILD SUCCESS` (14 kịch bản, 13 đơn vị). Lần chạy đầu 7 ca lỗi vì fixture của tôi ghi `Direction = OUT` vào cột `char(2)`; mua vé là `IN`, sửa fixture, không đổi Expected |
| `scripts/unipass.sh test` (cả bộ) | 29/10/2026 | 371 test, 0 lỗi, 0 bỏ qua: `BUILD SUCCESS` |
| `scripts/unipass.sh docs` | 29/10/2026 | `export=ok`, `check=ok`; `docs/api/` không đổi (task không có endpoint) |
