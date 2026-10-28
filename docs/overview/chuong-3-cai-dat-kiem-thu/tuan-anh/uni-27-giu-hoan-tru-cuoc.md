Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-27
Nguồn tham chiếu: `.vibe/UNI-27/SPECS.md` §6, `.vibe/UNI-27/PLAN.md`, `.vibe/UNI-27/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm giữ cước, hoàn phần thừa, trừ một lần

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. Chức năng không có giao diện web.

### 3.1.2. Backend
Spring Boot 3.4, Java 21. `RideWalletServiceImpl` gọi `FareService` (cước), `NetworkQuery` (cự ly, của Bảo) và `LedgerService.post` (ghi sổ, UNI-26). Quy tắc thuần nằm ở `service.calculator.RideFareCalculator`.

### 3.1.3. PostgreSQL
PostgreSQL 16. Không thêm migration; dùng `tblLedgerEntry` (loại `FARE_HOLD`, `FARE_RELEASE`, `FARE_CHARGE`, nguồn chuyến đi), `tblAccountBalance`, `tblTransitAccount`.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm giao diện `NetworkQuery` và bản mặc định `NotConnectedNetworkQuery`, giao diện `RideWalletService` cùng bản cài, ba bản ghi lệnh (`HoldFareCommand`, `ReleaseFareCommand`, `ChargeFareCommand`), ba bản ghi kết quả, `RideFareCalculator`, hàm `findActiveByRide` của repository sổ, và hai mã lỗi `FARE_HOLD_NOT_FOUND`, `FARE_EXCEEDS_HOLD`.

### 3.2.2. Các API
Chức năng không có endpoint HTTP, nên tài liệu `docs/api` không đổi (đã kiểm sau khi sinh lại: `check=ok`, không có diff).

### 3.2.3. Cơ sở dữ liệu và kết nối
Mỗi lời gọi khóa dòng số dư của tài khoản rồi mới kiểm trùng và kiểm số dư, nên hai yêu cầu đồng thời cho cùng một chuyến chỉ ghi một dòng. Khi Bảo chưa nối `NetworkQuery`, `NotConnectedNetworkQuery` từ chối thay vì trả cự ly đoán.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 chạy bằng Docker. Test kịch bản dùng database `unipass_wallet_test`, tạo mới mỗi lần chạy, với bản giả `NetworkQuery`. Lệnh: `scripts/unipass.sh test`. Kết quả ngày 28/10/2026: **290/290 test đạt**, trong đó 27 test của UNI-27.

**Cự ly của bản giả** (Q2): buýt A có ga 1, 2, 3 ở 0, 6.000 và 15.000 m (cuối tuyến); buýt B có ga 1, 2 ở 0 và 6.000 m (cuối tuyến); metro có ga 1, 2, 12 ở 0, 700 và 12.500 m.

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Giữ cước | T1 đến T3 | Lên buýt A ga 1 giữ 9.750; thiếu 1 đồng thì từ chối, đủ đúng thì giữ; hạn mức âm không giúp được | Đạt |
| Hoàn phần thừa | T4, T6 | Buýt 6 km hoàn 9.750 − 5.700 = 4.050, sổ khớp; xuống đúng cuối tuyến thì hoàn 0 và không ghi dòng | Đạt |
| Quên xuống | T5 | Không gọi hoàn thì không có dòng hoàn, số dư giữ nguyên, sổ khớp | Đạt |
| Lỗi hoàn | T7, T8 | Chưa có hoặc đã đảo khoản giữ thì 404; cước thực lớn hơn khoản giữ thì 422 | Đạt |
| Dòng giá | T9 | Hoàn dùng đúng dòng giá của lần giữ dù giá đổi giữa chừng | Đạt |
| Lặp lại | T10 đến T12 | Giữ, hoàn lặp lại chỉ ghi một dòng; số tiền khác hoặc ví khác là 409; bốn luồng đồng thời ghi một dòng | Đạt |
| Metro | T13 đến T15 | 700 m trừ 8.595, 12.500 m trừ 18.625; thiếu 1 đồng thì từ chối; trừ lặp lại chỉ một dòng | Đạt |
| Trạng thái ví | T16 | Ví không có 404; ví khóa 422; ví rỗng không đủ tiền; hoàn vẫn chạy sau khi ví bị khóa | Đạt |
| Chu kỳ đủ | T17 | Nạp, giữ, hoàn, trừ: số dư 100.000, 90.250, 94.300, 85.705 và khớp tổng sổ | Đạt |
| Không công thức trong ví | T18 | Không có số 3.000, 450, 8.000, 850 hay phép tính cước trong mã mới (kiểm bằng grep) | Đạt |

**Hàng kiểm thử đơn vị (`RideFareCalculatorTest` 8 test cho U1 đến U7, `NotConnectedNetworkQueryTest` 2 test cho U8):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1 | Hoàn = 9.750 − 5.700 = 4.050 | Đạt |
| U2 | Cước thực bằng khoản giữ thì hoàn 0 | Đạt |
| U3 | Cước thực lớn hơn khoản giữ thì báo lỗi, không hoàn số âm | Đạt |
| U4 | Số dư bằng số tiền thì đủ | Đạt |
| U5 | Thiếu 1 đồng thì từ chối | Đạt |
| U6 | Số dư 5.000 không đủ 9.750, không có hạn mức nào giúp | Đạt |
| U7 | Gọi lại cùng số tiền không lỗi; số tiền khác (kể cả 0) là xung đột | Đạt |
| U8 | Bản mặc định của `NetworkQuery` từ chối | Đạt |

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`; các quyết định thiết kế D1 đến D8 chờ người dùng xác nhận.

## 3.5. Các giao diện kết quả
Spec không nêu phần này.

Kết đoạn: 8 hàng đơn vị và 17 ca kịch bản của chức năng giữ cước, hoàn phần thừa, trừ một lần đều đạt trên PostgreSQL thật, cùng 290 test của cả dự án. Buýt 6 km hoàn đúng hold trừ (3.000 + 450×6), quên xuống thì không có dòng hoàn, và số dư luôn bằng tổng sổ.
