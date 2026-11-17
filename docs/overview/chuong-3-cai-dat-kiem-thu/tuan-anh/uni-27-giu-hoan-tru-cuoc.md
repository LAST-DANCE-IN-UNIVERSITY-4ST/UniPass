Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-27
Nguồn tham chiếu: bản đặc tả, kế hoạch triển khai và bản ghi kiểm thử của nhiệm vụ giữ, hoàn, trừ cước (`.vibe/UNI-27/SPECS.md`, `.vibe/UNI-27/PLAN.md`, `.vibe/UNI-27/TEST.md`)

# Chương 3 — Cài đặt và thử nghiệm giữ cước, hoàn phần thừa, trừ một lần

Phần này mô tả cách cài đặt ba thao tác giữ, hoàn, trừ cước, kết quả kiểm thử đơn vị và kiểm thử kịch bản, và đối chiếu với đặc tả.

## 3.1. Cách triển khai

Giao diện. Chức năng không có giao diện web [1].

Máy chủ. Chương trình dùng Spring Boot 3.4 và Java 21. Lớp dịch vụ giữ, hoàn, trừ gọi chức năng tính cước, giao diện tra cự ly của module Đo và nơi ghi sổ duy nhất. Quy tắc thuần của hoàn phần thừa và kiểm số dư nằm ở một lớp tính toán không phụ thuộc Spring [2].

Cơ sở dữ liệu. PostgreSQL 16. Chức năng không thêm bản cập nhật cơ sở dữ liệu và ghi vào sổ cái ba loại dòng, cùng bảng số dư và bảng tài khoản đi lại đã có [2]. Mỗi lời gọi khóa dòng số dư của tài khoản rồi mới kiểm trùng và kiểm số dư, nên hai yêu cầu đồng thời cho cùng một chuyến chỉ ghi một dòng [2]. Khi module Đo chưa nối giao diện tra cự ly, bản mặc định từ chối thay vì trả cự ly đoán [2].

## 3.2. Giao diện và giao tiếp

Chức năng không có màn hình và không có lời gọi qua HTTP, nên tài liệu API không đổi (đã kiểm sau khi sinh lại, không có khác biệt) [2][3]. Module Đo gọi ba thao tác ngay trong chương trình máy chủ. Hàm này không có bảng lời gọi giao diện và máy chủ.

## 3.3. Kiểm thử

Kiểm thử chạy ngày 28/10/2026 trên Linux, JDK 21, PostgreSQL 16 bằng Docker, với cơ sở dữ liệu riêng tạo mới mỗi lần chạy và một bản giả của giao diện tra cự ly [3]. Cả bộ test của dự án cho 290 test đạt, 0 lỗi, 0 bỏ qua; trong đó 27 test thuộc chức năng này, đạt ngay lần chạy đầu [3].

Cự ly của bản giả, do người phụ trách chốt [4]: tuyến buýt A có ga 1, 2, 3 ở 0, 6.000 và 15.000 m (cuối tuyến); tuyến buýt B có ga 1, 2 ở 0 và 6.000 m (cuối tuyến); tuyến metro có ga 1, 2, 12 ở 0, 700 và 12.500 m.

Bảng 3.1. Kết quả kiểm thử đơn vị

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Khoản giữ 9.750 đ, cước thực 5.700 đ | Hoàn 4.050 đ | [5] | Đúng như mong đợi | Đạt |
| Cước thực bằng khoản giữ | Hoàn 0 | [5] | Đúng như mong đợi | Đạt |
| Cước thực lớn hơn khoản giữ | Báo lỗi, không hoàn số âm | [4] | Đúng như mong đợi | Đạt |
| Số dư bằng số tiền cần giữ | Đủ | [5] | Đúng như mong đợi | Đạt |
| Số dư thiếu 1 đ | Từ chối | [5] | Đúng như mong đợi | Đạt |
| Số dư 5.000 đ, cần giữ 9.750 đ | Từ chối, hạn mức âm không giúp được | [4] | Đúng như mong đợi | Đạt |
| Gọi lại cùng số tiền; gọi lại số tiền khác (kể cả 0) | Không lỗi; xung đột | [4] | Đúng như mong đợi | Đạt |
| Bản mặc định của giao diện tra cự ly | Từ chối | [4] | Đúng như mong đợi | Đạt |

Bảng 3.2. Kết quả kiểm thử kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Nạp 100.000 đ, lên buýt A ga 1 | Giữ 9.750 đ, số dư 90.250 đ, không cần người đăng nhập | [4] | Đúng như mong đợi | Đạt |
| Số dư 9.749 đ và 9.750 đ, lên buýt A ga 1 | 9.749 đ bị từ chối; 9.750 đ thành công, số dư về 0 | [5] | Đúng như mong đợi | Đạt |
| Số dư 5.000 đ, hạn mức âm 5.000 đ | Từ chối, số dư giữ 5.000 đ | [4] | Đúng như mong đợi | Đạt |
| Giữ 9.750 đ rồi xuống ga 2 (6.000 m) | Hoàn 4.050 đ, số dư 94.300 đ, khớp tổng sổ | [5] | Đúng như mong đợi | Đạt |
| Giữ rồi không gọi hoàn | Không có dòng hoàn, số dư 90.250 đ, khớp tổng sổ | [5] | Đúng như mong đợi | Đạt |
| Buýt B, giữ 5.700 đ, xuống đúng cuối tuyến | Hoàn 0, không ghi dòng, số dư 94.300 đ | [4] | Đúng như mong đợi | Đạt |
| Hoàn khi chưa có khoản giữ hoặc khoản giữ đã bị đảo | Lỗi 404, không ghi | [4] | Đúng như mong đợi | Đạt |
| Giữ ở ga 2 (7.050 đ) rồi đi ga 1 đến ga 3 (cước thực 9.750 đ) | Lỗi 422, không hoàn | [4] | Đúng như mong đợi | Đạt |
| Giá đổi giữa lúc lên và xuống | Hoàn 4.050 đ theo dòng giá cũ; chuyến mới giữ 11.000 đ theo dòng giá mới (giá giả định của kiểm thử) | [4] | Đúng như mong đợi | Đạt |
| Giữ hai lần; đổi ga; đổi ví | Lần hai trả lại dòng cũ, số dư 90.250 đ; hai trường hợp sau lỗi 409 | [4] | Đúng như mong đợi | Đạt |
| Bốn luồng cùng giữ một chuyến | Một dòng, số dư 90.250 đ, khớp tổng sổ | [4] | Đúng như mong đợi | Đạt |
| Hoàn hai lần; lần ba ra kết quả khác | Lần hai trả lại dòng cũ; lần ba lỗi 409 | [4] | Đúng như mong đợi | Đạt |
| Metro ga 1 đến ga 2; ga 1 đến ga 12 | Trừ 8.595 đ, số dư 91.405 đ; trừ 18.625 đ, số dư 81.375 đ | [5] | Đúng như mong đợi | Đạt |
| Metro, số dư 8.594 đ và 8.595 đ | 8.594 đ bị từ chối; 8.595 đ thành công, số dư về 0 | [5] | Đúng như mong đợi | Đạt |
| Metro trừ hai lần; đổi cặp ga | Lần hai trả lại dòng cũ; đổi cặp ga lỗi 409 | [4] | Đúng như mong đợi | Đạt |
| Tài khoản không có; ví bị khóa; ví chưa có dòng số dư; hoàn sau khi ví bị khóa | 404; 422; số dư không đủ; hoàn thành công 4.050 đ | [4] | Đúng như mong đợi | Đạt |
| Chu kỳ đủ: nạp 100.000 đ, giữ 9.750 đ, hoàn 4.050 đ, trừ metro 8.595 đ | Số dư 100.000, 90.250, 94.300, 85.705 đ, khớp tổng sổ | [4] | Đúng như mong đợi | Đạt |
| Đọc mã nguồn tìm số tiền hoặc công thức cước trong mã mới | Không có | [4] | Kiểm bằng đọc mã, không có | Đạt |

Tổng cộng: 8 hàng đơn vị và 18 ca kịch bản, trong đó 17 ca chạy tự động và 1 ca kiểm bằng đọc mã. Đạt 26, không đạt 0, chưa chạy 0 [3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, giữ đúng cước và từ chối khi thiếu: đạt, theo các ca giữ cước [3].

Mục tiêu 2, hoàn đúng phần thừa: đạt, theo các ca hoàn và xuống đúng cuối tuyến [3].

Mục tiêu 3, quên xuống không có dòng hoàn: đạt [3].

Mục tiêu 4, metro trừ một lần đúng cước: đạt [3].

Mục tiêu 5, gọi lặp lại không ghi hai lần: đạt, kể cả khi bốn luồng gọi đồng thời [3].

Mục tiêu 6, số dư khớp tổng sổ: đạt, ở ca chu kỳ đủ và các ca giữ, hoàn [3]. Kết luận đối chiếu của đặc tả ghi khớp; tám quyết định thiết kế của kế hoạch triển khai chờ người duyệt xác nhận [4][6].

## 3.5. Giới hạn

Chức năng cần module Đo nối bản thật của giao diện tra cự ly; đến lúc đó bản mặc định từ chối mọi lời gọi [4]. Việc ghi số tiền giữ và hoàn lên bản ghi chuyến đi và công việc suy luận quên xuống thuộc module Đo [4]. Tra dòng theo mã chuyến quét bảng, nên cần thêm chỉ mục khi sổ lớn [6].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Giao diện ví cho module Đo | `RideWalletService`, `RideWalletServiceImpl` | `server/src/main/java/vn/unipass/service/`, `service/impl/` |
| Giao diện tra cự ly của module Đo và bản mặc định từ chối | `NetworkQuery`, `NotConnectedNetworkQuery` | `server/src/main/java/vn/unipass/service/`, `service/impl/` |
| Ba bản ghi lệnh giữ, hoàn, trừ | `HoldFareCommand`, `ReleaseFareCommand`, `ChargeFareCommand` | `server/src/main/java/vn/unipass/dto/request/wallet/` |
| Quy tắc thuần của hoàn phần thừa | `RideFareCalculator` | `server/src/main/java/vn/unipass/service/calculator/` |
| Loại dòng sổ giữ, hoàn, trừ | `FARE_HOLD`, `FARE_RELEASE`, `FARE_CHARGE` | bảng sổ cái (`tblLedgerEntry`) |
| Lỗi chưa có khoản giữ, cước thực lớn hơn khoản giữ | `FARE_HOLD_NOT_FOUND`, `FARE_EXCEEDS_HOLD` | `server/src/main/java/vn/unipass/exception/ErrorCode.java` |
| Kiểm thử kịch bản | `RideWalletScenarioTest` | `server/src/test/java/vn/unipass/wallet/` |
| Kiểm thử đơn vị | `RideFareCalculatorTest`, `NotConnectedNetworkQueryTest` | `server/src/test/java/vn/unipass/service/calculator/`, `service/impl/` |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt ba thao tác giữ, hoàn, trừ cước, kết quả 8 hàng đơn vị và 18 ca kịch bản đều đạt, đối chiếu sáu mục tiêu, giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Quy tắc kiến trúc của dự án: giao diện web chỉ hiển thị số do máy chủ trả (`CLAUDE.md`, mục Architecture), và bản đặc tả nhiệm vụ giữ, hoàn, trừ cước, mục 1.8 (`.vibe/UNI-27/SPECS.md`).
[2] Kế hoạch triển khai nhiệm vụ giữ, hoàn, trừ cước, danh sách tệp và thiết kế (`.vibe/UNI-27/PLAN.md`).
[3] Bản ghi kiểm thử của nhiệm vụ giữ, hoàn, trừ cước, các lần chạy ngày 28/10/2026, lần chạy cuối cho 290 test và 27 test của chức năng (`.vibe/UNI-27/TEST.md`).
[4] Bản đặc tả nhiệm vụ giữ, hoàn, trừ cước đã được duyệt ngày 28/10/2026, mục 1, 2 và các câu trả lời ở mục 4 của người phụ trách (`.vibe/UNI-27/SPECS.md`).
[5] Đặc tả yêu cầu phần Ví và thẻ, mã UP-SRS-05, yêu cầu UP-WAL-05 đến UP-WAL-07 và mục 4; số cố định của dự án: metro 8.595 đ và 18.625 đ, buýt 6 km (`docs/specs/tuan-anh/srs-05-vi.md`, `CLAUDE.md`).
[6] Bản đặc tả nhiệm vụ giữ, hoàn, trừ cước, mục 6, đối chiếu và đề xuất bổ sung (`.vibe/UNI-27/SPECS.md`).
