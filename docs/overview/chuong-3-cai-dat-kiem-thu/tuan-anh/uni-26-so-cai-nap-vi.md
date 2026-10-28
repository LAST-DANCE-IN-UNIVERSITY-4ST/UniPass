Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-26
Nguồn tham chiếu: `.vibe/UNI-26/SPECS.md` §6, `.vibe/UNI-26/PLAN.md`, `.vibe/UNI-26/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm sổ cái và nạp ví

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. Trang ví của website chưa gọi API ví.

### 3.1.2. Backend
Spring Boot 3.4, Java 21. `LedgerServiceImpl` là nơi duy nhất ghi sổ; `WalletServiceImpl` gọi nó. Sổ và số dư ghi bằng JDBC (`LedgerEntryJdbcRepository`, `AccountBalanceJdbcRepository`) vì khóa chính ghép của sổ không dùng được với bộ sinh khóa JPA và cần `UPDATE ... RETURNING`.

### 3.1.3. PostgreSQL
PostgreSQL 16. Không thêm migration; dùng `tblLedgerEntry` (V09), `tblPayment` (V08), `tblAccountBalance` (V07) và quyền của V13.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm enum sổ và thanh toán, entity `Payment`, `PaymentRepository`, hai repository JDBC, `LedgerService` cùng bản cài, `AccountOwnership` cùng bản cài, các kiểu giá trị `LedgerSource`, `LedgerEntryRecord`, `LedgerBusinessDate`, `BalanceCheckResult`, bốn mã lỗi mới và `WalletDemoSeeder`.

### 3.2.2. Các API
`GET /api/v1/wallets/{id}/balance` và `POST /api/v1/wallets/{id}/top-up`: cần quyền `WALLET:TOPUP` và là chủ tài khoản; phản hồi nạp thêm `ledgerEntryId`; thêm lỗi 403, 404, 422. Tài liệu: [docs/api/thu.md](../../../api/thu.md), sinh lại bằng `scripts/unipass.sh docs` (`check=ok`).

### 3.2.3. Cơ sở dữ liệu và kết nối
Điều kiện của câu `UPDATE` số dư chặn tràn số và âm quá hạn mức ngay trong cơ sở dữ liệu. Bất biến của sổ ở hai tầng: mã không có câu sửa hay xóa, cơ sở dữ liệu có trigger và thu hồi quyền.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 chạy bằng Docker. Test kịch bản dùng database `unipass_wallet_test`, tạo mới mỗi lần chạy. Lệnh: `scripts/unipass.sh test`. Kết quả ngày 28/10/2026: **263/263 test đạt**, trong đó 61 test của UNI-26.

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Nạp ví | T1 đến T4 | Một dòng `TOPUP` `CR`, số dư và con trỏ; dòng thanh toán liên kết; ba lần nạp có số dư chạy đúng; 4 lần nạp đồng thời không mất tiền | Đạt |
| Số tiền | T5, T6, T18 | 0, âm, thiếu, số thực, chuỗi bị từ chối 400; tràn số bị từ chối; không giới hạn tối thiểu hay tối đa | Đạt |
| Một giao dịch | T7 | Dòng sổ ghi lỗi thì dòng thanh toán và số dư cũng bị hủy | Đạt |
| Bất biến | T8 | Vai trò ứng dụng và cả chủ sở hữu đều không `UPDATE`, `DELETE` được sổ | Đạt |
| Quyền và sở hữu | T9, T10, T14, T33 | Người lạ 403, chủ xem được số dư, chưa đăng nhập 401, thiếu quyền `WALLET:TOPUP` thì không nạp được | Đạt |
| Trạng thái ví | T11 đến T13 | Ví không có 404; ví khóa hoặc đóng 422; nạp đầu tạo dòng số dư | Đạt |
| Khóa idempotency | T15, T16 | Ghi lại nhưng chưa chặn; tối đa 80 ký tự | Đạt |
| Thời gian | T17 | Ngày nghiệp vụ theo giờ Việt Nam | Đạt |
| Ghi sổ chung | T19, T20, T29 | Nạp, giữ, hoàn khớp tổng sổ; sàn `-OverdraftLimitVnd` chính xác; từ chối số tiền 0, âm, kiểu `REVERSAL` | Đạt |
| Dòng đảo | T21 đến T27 | Đảo nạp và đảo trừ; chỉ một lần; không đảo dòng đảo; không đảo khi khách đã tiêu hết; id không có; hai luồng đồng thời chỉ một thắng | Đạt |
| Kiểm tra số dư | T28 | Khớp, lệch do không có sổ, lệch do sửa số dư; lệch ghi `ERROR` | Đạt |
| Dữ liệu thử | T30, T31 | Ba hành khách đúng trạng thái và số dư; chạy lại không tạo trùng; đăng nhập và quyền | Đạt |
| Không sửa sổ trong mã | T32 | Không có `update`, `delete`, `truncate` trên sổ (kiểm bằng grep) | Đạt |

**Hàng kiểm thử đơn vị (`LedgerDomainTest`, 22 test cho 6 hàng):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1 | `CR` cộng, `DR` trừ, hướng ngược lại | Đạt |
| U2 | Mọi loại trừ `REVERSAL` đảo được | Đạt |
| U3 | Dòng sổ phải có đúng một nguồn | Đạt |
| U4 | Khớp chỉ khi bằng nhau; chênh lệch là số dư trừ tổng sổ | Đạt |
| U5 | Ngày nghiệp vụ theo Việt Nam, nửa đêm là 17:00 UTC | Đạt |
| U6 | Chênh lệch tràn số thì báo lỗi | Đạt |

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: xem file spec; các quyết định thiết kế D1 đến D9 chờ người dùng xác nhận.

## 3.5. Các giao diện kết quả
Spec không nêu phần này.

Kết đoạn: 6 hàng đơn vị và 32 ca kịch bản của chức năng sổ cái và nạp ví đều đạt trên PostgreSQL thật, cùng 263 test của cả dự án. Sau nhiều lần nạp, giữ và hoàn, số dư luôn bằng tổng sổ, và không có câu lệnh nào sửa hay xóa sổ.
