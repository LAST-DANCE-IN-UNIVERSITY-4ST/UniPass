Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-26
Nguồn tham chiếu: bản đặc tả, kế hoạch triển khai và bản ghi kiểm thử của nhiệm vụ sổ cái và nạp ví (`.vibe/UNI-26/SPECS.md`, `.vibe/UNI-26/PLAN.md`, `.vibe/UNI-26/TEST.md`)

# Chương 3 — Cài đặt và thử nghiệm sổ cái và nạp ví

Phần này mô tả cách cài đặt sổ cái và nạp ví, hai lời gọi của ví, kết quả kiểm thử đơn vị và kiểm thử kịch bản, và đối chiếu với đặc tả.

## 3.1. Cách triển khai

Giao diện. Trang ví của website chưa gọi các lời gọi của ví [1].

Máy chủ. Chương trình dùng Spring Boot 3.4 và Java 21. Một lớp dịch vụ sổ cái là nơi duy nhất ghi sổ, và lớp dịch vụ ví gọi nó. Sổ và số dư được ghi bằng JDBC thay cho JPA, vì khóa chính ghép của sổ không dùng được với bộ sinh khóa của JPA và cần câu lệnh cập nhật có trả về số dư mới [2]. Kiểm quyền sở hữu đi qua một giao diện nhỏ; bản chạy thật tra hồ sơ hành khách của tài khoản đăng nhập rồi so với chủ của tài khoản đi lại [2].

Cơ sở dữ liệu. PostgreSQL 16. Chức năng không thêm bản cập nhật cơ sở dữ liệu, dùng các bảng số dư, thanh toán và sổ đã có cùng quyền đã cấp cho vai trò ứng dụng [1][2]. Điều kiện của câu lệnh cập nhật số dư chặn tràn số và âm quá hạn mức ngay trong cơ sở dữ liệu. Sổ bất biến ở hai tầng: mã chương trình không có câu lệnh sửa hay xóa, và cơ sở dữ liệu có bộ kích hoạt chặn cùng việc thu hồi quyền [1][2].

## 3.2. Giao diện và giao tiếp

Chức năng không có màn hình riêng. Bảng 3.1 liệt kê hai lời gọi của ví [2][3].

Bảng 3.1. Lời gọi của ví

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Xem số dư của một tài khoản đi lại | GET /api/v1/wallets/{id}/balance | Chủ tài khoản đã đăng nhập |
| Nạp tiền vào ví, có thể kèm khóa chống nạp lặp | POST /api/v1/wallets/{id}/top-up | Người có quyền nạp ví và là chủ tài khoản |

Phản hồi của lời gọi nạp có thêm mã dòng sổ vừa ghi. Các lỗi: 401 khi chưa đăng nhập, 403 khi không phải chủ hoặc thiếu quyền nạp, 404 khi ví không có, 422 khi ví không hoạt động. Tài liệu API đã được sinh lại và kiểm tra khớp [1][3].

Dòng đảo và hàm kiểm tra số dư là hàm trong chương trình máy chủ, chưa có lời gọi qua HTTP [1].

## 3.3. Kiểm thử

Kiểm thử chạy ngày 28/10/2026 trên Linux, JDK 21, PostgreSQL 16 bằng Docker, với cơ sở dữ liệu riêng tạo mới mỗi lần chạy [3]. Cả bộ test của dự án cho 263 test đạt, 0 lỗi, 0 bỏ qua; trong đó 61 test thuộc chức năng này [3].

Bảng 3.2. Kết quả kiểm thử đơn vị

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Hướng cộng và hướng trừ của dòng sổ | Cộng ra +1, trừ ra −1, hướng ngược lại đúng | [4] | Đúng như mong đợi | Đạt |
| Mọi loại dòng sổ trừ dòng đảo | Dòng đảo không đảo được, tám loại còn lại đảo được | [1] | Đúng như mong đợi | Đạt |
| Dòng sổ có hai nguồn cùng lúc hoặc nguồn chuyến đi không có ngày | Bị từ chối | [1] | Đúng như mong đợi | Đạt |
| Số dư và tổng sổ: 100.000 / 100.000; 100.007 / 100.000; 0 / 0; 0 / 100.000 | Khớp; lệch 7; khớp; lệch −100.000 | [1] | Đúng như mong đợi | Đạt |
| Ngày nghiệp vụ lúc 16:59:59.999 và 17:00:00 giờ UTC ngày 27/10/2026 | 27/10/2026; 28/10/2026 | [1] | Đúng như mong đợi | Đạt |
| Số dư lớn nhất của số nguyên và tổng sổ −1 | Báo lỗi tràn số | [1] | Đúng như mong đợi | Đạt |

Bảng 3.3. Kết quả kiểm thử kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Nạp 100.000 đ vào ví chưa có dòng số dư | Một dòng sổ nạp tiền, cộng 100.000 đ, số dư 100.000 đ, có dòng thanh toán liên kết | [1] | Đúng như mong đợi | Đạt |
| Nạp lần lượt 50.000, 30.000, 20.000 đ | Số dư sau mỗi lần: 50.000, 80.000, 100.000 đ; số dư khớp tổng sổ | [1] | Đúng như mong đợi | Đạt |
| Nạp 4 lần đồng thời, mỗi lần 1.000 đ | Số dư 4.000 đ, không mất lần nạp nào | [1] | Đúng như mong đợi | Đạt |
| Nạp số tiền 0, âm, thiếu, số thực, chuỗi chữ | Cả sáu bị từ chối bằng lỗi 400, không ghi gì | [1] | Đúng như mong đợi | Đạt |
| Nạp 100 đ khi số dư cách giới hạn của số nguyên 50 đ | Lỗi 400, số dư giữ nguyên | [1] | Đúng như mong đợi | Đạt |
| Dòng sổ ghi lỗi giữa chừng | Không có dòng thanh toán, số dư không đổi, không dòng sổ | [1] | Đúng như mong đợi | Đạt |
| Thử sửa và xóa sổ bằng vai trò ứng dụng và bằng chủ sở hữu cơ sở dữ liệu | Cả hai đều bị từ chối, dòng sổ giữ nguyên | [1] | Đúng như mong đợi | Đạt |
| Người lạ nạp vào ví người khác; chủ xem số dư; người chưa đăng nhập; chủ ví thiếu quyền nạp | 403; 200 với 100.000 đ; 401; nạp 403 nhưng xem số dư 200 | [1] | Đúng như mong đợi | Đạt |
| Ví không có; ví bị khóa hoặc đóng | 404; 422, không ghi gì | [1] | Đúng như mong đợi | Đạt |
| Nạp lần đầu cho ví chưa có dòng số dư | Tạo dòng số dư với số dư 100.000 đ, hạn mức 0 đ | [1] | Đúng như mong đợi | Đạt |
| Nạp hai lần cùng khóa chống nạp lặp; khóa 81 và 80 ký tự | Cả hai lần nạp được, số dư 20.000 đ; 81 ký tự bị lỗi 400, 80 ký tự được | [1] | Đúng như mong đợi | Đạt |
| Ngày nghiệp vụ lúc 17:30 và 16:59 giờ UTC ngày 27/10/2026 | 28/10/2026; 27/10/2026 | [1] | Đúng như mong đợi | Đạt |
| Nạp 1 đ rồi 5.000.000.000 đ | Cả hai được, số dư 5.000.000.001 đ, không giới hạn tối thiểu hay tối đa | [1] | Đúng như mong đợi | Đạt |
| Ghi sổ: nạp 100.000 đ, giữ 12.000 đ, hoàn 4.200 đ | Số dư 100.000, 88.000, 92.200 đ, khớp tổng sổ | [1] | Đúng như mong đợi | Đạt |
| Hạn mức 5.000 đ, số dư 3.000 đ, trừ 8.000 đ rồi trừ thêm 1 đ | Lần một ra −5.000 đ đúng sàn; lần hai bị từ chối | [1] | Đúng như mong đợi | Đạt |
| Đảo dòng nạp và dòng giữ cước | Dòng đảo ngược hướng, cùng số tiền, cùng nguồn; số dư về giá trị trước; dòng gốc không đổi | [1] | Đúng như mong đợi | Đạt |
| Đảo hai lần; đảo dòng đảo; đảo khi khách đã tiêu hết; mã không có | Lỗi đã đảo (409); không đảo được (422); số dư không đủ (422); không tìm thấy (404) | [1] | Đúng như mong đợi | Đạt |
| Hai luồng cùng đảo một dòng | Một luồng thắng, một dòng đảo, số dư 0 đ, lý do được ghi vào nhật ký | [1] | Đúng như mong đợi | Đạt |
| Kiểm tra số dư: ví trống; số dư 50.000 đ không có sổ; số dư sửa lên 100.007 đ | Khớp; lệch 50.000; lệch 7 | [1] | Đúng như mong đợi | Đạt |
| Ghi sổ với số tiền 0, âm hoặc kiểu dòng đảo | Bị từ chối, không ghi dòng nào | [1] | Đúng như mong đợi | Đạt |
| Dữ liệu thử của ba hành khách, chạy lại; đăng nhập và quyền | Đúng trạng thái và số dư; không tạo trùng; hành khách thứ nhất nạp vào ví hành khách thứ hai bị 403, ví bị khóa bị 422 | [1] | Đúng như mong đợi | Đạt |
| Đọc mã nguồn tìm câu lệnh sửa hoặc xóa sổ | Không có | [1] | Kiểm bằng đọc mã, không có | Đạt |

Tổng cộng: 6 hàng đơn vị (22 test) và 33 ca kịch bản (gồm 1 ca kiểm bằng đọc mã). Đạt 39 trên 39, không đạt 0, chưa chạy 0 [3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, nạp ví ghi sổ và số dư trong một giao dịch: đạt, theo các ca nạp đầu tiên và ca ghi lỗi giữa chừng [3].

Mục tiêu 2, hai lần nạp đồng thời không mất tiền: đạt, theo ca nạp bốn lần đồng thời [3].

Mục tiêu 3, không sửa hoặc xóa sổ: đạt, theo ca thử sửa, xóa và ca đọc mã [3].

Mục tiêu 4, dòng đảo đúng quy tắc: đạt, theo các ca đảo [3].

Mục tiêu 5, hàm kiểm tra số dư: đạt, theo ca kiểm tra số dư [3].

Mục tiêu 6, chỉ chủ tài khoản được nạp và xem số dư: đạt, theo ca người lạ, người chưa đăng nhập và chủ ví thiếu quyền [3].

Kết luận đối chiếu của đặc tả ghi khớp. Chín quyết định thiết kế của kế hoạch triển khai chờ người duyệt xác nhận ở bước nghiệm thu [2][5].

## 3.5. Giới hạn

Gửi lại cùng khóa chống nạp lặp vẫn nạp hai lần, vì việc chặn thuộc một chức năng riêng [5]. Xem số dư của ví chưa nạp lần nào trả lỗi 404, vì dòng số dư chỉ tạo ở lần nạp đầu [5]. Chức năng chưa có cổng thanh toán thật, công việc đêm đối soát và phân vùng sổ [5].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Nơi ghi sổ duy nhất, dòng đảo, kiểm tra số dư | `LedgerService`, `LedgerServiceImpl` | `server/src/main/java/vn/unipass/service/`, `service/impl/` |
| Dịch vụ nạp ví | `WalletService`, `WalletServiceImpl` | `server/src/main/java/vn/unipass/service/`, `service/impl/` |
| Lời gọi xem số dư và nạp ví | `WalletController` | `server/src/main/java/vn/unipass/controller/` |
| Ghi sổ và số dư bằng JDBC | `LedgerEntryJdbcRepository`, `AccountBalanceJdbcRepository` | `server/src/main/java/vn/unipass/repository/` |
| Dòng thanh toán | `Payment`, `PaymentRepository` | `server/src/main/java/vn/unipass/entity/`, `repository/` |
| Kiểm quyền sở hữu | `AccountOwnership`, `PassengerAccountOwnership` | `server/src/main/java/vn/unipass/service/`, `service/impl/` |
| Kiểu giá trị của sổ, kết quả kiểm tra | `LedgerSource`, `LedgerEntryRecord`, `LedgerBusinessDate`, `BalanceCheckResult` | `server/src/main/java/vn/unipass/domain/ledger/` |
| Quyền nạp ví | `WALLET:TOPUP` | bản cập nhật cơ sở dữ liệu V17 |
| Lỗi của dòng đảo | `LEDGER_ENTRY_NOT_FOUND`, `LEDGER_ENTRY_ALREADY_REVERSED`, `LEDGER_ENTRY_NOT_REVERSIBLE` | `server/src/main/java/vn/unipass/exception/ErrorCode.java` |
| Dữ liệu thử | `WalletDemoSeeder` | `server/src/main/java/vn/unipass/database/` |
| Kiểm thử đơn vị | `LedgerDomainTest` | `server/src/test/java/vn/unipass/domain/ledger/` |
| Kiểm thử kịch bản | `WalletTopUpScenarioTest`, `LedgerScenarioTest`, `LedgerAppendOnlyScenarioTest`, `WalletDemoSeedScenarioTest` | `server/src/test/java/vn/unipass/wallet/` |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt sổ cái và nạp ví, hai lời gọi của ví, kết quả 6 hàng đơn vị và 33 ca kịch bản đều đạt, đối chiếu sáu mục tiêu, giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Bản đặc tả nhiệm vụ sổ cái và nạp ví đã được duyệt ngày 28/10/2026, mục 1 đến 3 và các câu trả lời ở mục 4 (`.vibe/UNI-26/SPECS.md`).
[2] Kế hoạch triển khai nhiệm vụ sổ cái và nạp ví, danh sách tệp và mục 4, các quyết định thiết kế (`.vibe/UNI-26/PLAN.md`).
[3] Bản ghi kiểm thử của nhiệm vụ sổ cái và nạp ví, các lần chạy ngày 28/10/2026, lần chạy cuối cho 263 test và 61 test của chức năng (`.vibe/UNI-26/TEST.md`).
[4] Thiết kế cơ sở dữ liệu, tài khoản và ví, mục 4.5, hướng cộng và hướng trừ của dòng sổ (`docs/database/05-account-wallet.md`).
[5] Bản đặc tả nhiệm vụ sổ cái và nạp ví, mục 6, đối chiếu và đề xuất bổ sung (`.vibe/UNI-26/SPECS.md`).
